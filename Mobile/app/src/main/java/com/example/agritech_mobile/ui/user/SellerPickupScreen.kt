package com.example.agritech_mobile.ui.user

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agritech_mobile.ui.theme.AgritechTheme
import java.util.UUID

@Composable
fun SellerPickupScreen(
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit,
    onPickMapClick: (String, String) -> Unit,
    pickedAddress: String? = null,
    pickedProvince: String? = null,
    pickedWard: String? = null,
    pickedDetail: String? = null,
    pickedLatitude: Double? = null,
    pickedLongitude: Double? = null,
    pickedSelectionId: String? = null,
    viewModel: SellerPickupViewModel = hiltViewModel(),
    addressViewModel: UserViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val provinces by addressViewModel.provinces
        .collectAsStateWithLifecycle()
    val wards by addressViewModel.wards
        .collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        addressViewModel.getProvinces()
    }

    SellerPickupContent(
        state = state,
        provinces = provinces.map { it.name },
        wards = wards.map { it.name },
        onBackClick = onBackClick,
        onSaveSuccess = {
            viewModel.clearSaved()
            onSaveSuccess()
        },
        onPickMapClick = onPickMapClick,
        onRetryLoad = viewModel::load,
        onProvinceSelected = { provinceName ->
            val provinceCode = provinces
                .find { it.name == provinceName }
                ?.code

            if (provinceCode != null) {
                addressViewModel.getWards(provinceCode)
            }
        },
        onSaveAddress = { address, latitude, longitude ->
            viewModel.changeAddress(address)

            viewModel.applyPickedLocation(
                selectionId = UUID.randomUUID().toString(),
                address = address,
                latitude = latitude,
                longitude = longitude
            )

            viewModel.save()
        },
        pickedAddress = pickedAddress,
        pickedProvince = pickedProvince,
        pickedWard = pickedWard,
        pickedDetail = pickedDetail,
        pickedLatitude = pickedLatitude,
        pickedLongitude = pickedLongitude,
        pickedSelectionId = pickedSelectionId
    )
}

@Composable
internal fun SellerPickupContent(
    state: SellerPickupUiState,
    provinces: List<String>,
    wards: List<String>,
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit,
    onPickMapClick: (String, String) -> Unit,
    onRetryLoad: () -> Unit,
    onProvinceSelected: (String) -> Unit,
    onSaveAddress: (String, Double, Double) -> Unit,
    pickedAddress: String? = null,
    pickedProvince: String? = null,
    pickedWard: String? = null,
    pickedDetail: String? = null,
    pickedLatitude: Double? = null,
    pickedLongitude: Double? = null,
    pickedSelectionId: String? = null
) {
    if (state.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    if (state.loadFailed) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                state.error ?: "Không tải được địa điểm lấy hàng",
                color = MaterialTheme.colorScheme.error
            )

            Spacer(Modifier.height(16.dp))

            Button(onClick = onRetryLoad) {
                Text("Tải lại")
            }

            TextButton(onClick = onBackClick) {
                Text("Quay lại")
            }
        }
        return
    }

    val storedParts = remember(state.address) {
        state.address
            .replace(
                Regex(
                    """,\s*(Việt Nam|Vietnam)\s*$""",
                    RegexOption.IGNORE_CASE
                ),
                ""
            )
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    val storedProvince = if (storedParts.size >= 3) {
        storedParts.last()
    } else {
        ""
    }

    val storedWard = if (storedParts.size >= 3) {
        storedParts[storedParts.lastIndex - 1]
    } else {
        ""
    }

    val storedDetail = if (storedParts.size >= 3) {
        storedParts.dropLast(2).joinToString(", ")
    } else {
        state.address
    }

    val hasMapResult = pickedSelectionId != null

    val formState: AddressState = when {
        state.isSaving -> AddressState.Loading
        state.saved -> AddressState.Success(emptyList())
        state.error != null -> AddressState.Error(
            state.error ?: "Không lưu được địa điểm lấy hàng"
        )
        else -> AddressState.Idle
    }

    AddAddressContent(
        onBackClick = {
            if (!state.isSaving) onBackClick()
        },
        onSaveSuccess = onSaveSuccess,
        addressState = formState,
        provinces = provinces,
        wards = wards,
        isPickupLocation = true,
        pickedProvince = if (hasMapResult) {
            pickedProvince
        } else {
            storedProvince
        },
        pickedWard = if (hasMapResult) {
            pickedWard
        } else {
            storedWard
        },
        pickedDetail = if (hasMapResult) {
            pickedDetail ?: pickedAddress
        } else {
            storedDetail
        },
        pickedLatitude = if (hasMapResult) {
            pickedLatitude
        } else {
            state.latitude
        },
        pickedLongitude = if (hasMapResult) {
            pickedLongitude
        } else {
            state.longitude
        },
        pickedSelectionId = if (hasMapResult) {
            pickedSelectionId
        } else if (
            state.latitude != null &&
            state.longitude != null
        ) {
            "stored-pickup"
        } else {
            null
        },
        onPickMapClick = { addressQuery, areaQuery ->
            if (!state.isSaving) {
                onPickMapClick(addressQuery, areaQuery)
            }
        },
        onProvinceSelected = onProvinceSelected,
        onAddNewAddress = {
                _, _, address, _, latitude, longitude ->
            onSaveAddress(address, requireNotNull(latitude), requireNotNull(longitude))
        }
    )
}

@Preview(name = "Địa điểm lấy hàng", showBackground = true, showSystemUi = true)
@Composable
private fun SellerPickupScreenPreview() {
    AgritechTheme {
        SellerPickupContent(
            state = SellerPickupUiState(
                address = "Nông trại xanh, Xã Vân Hòa, Hà Nội",
                latitude = 21.0891,
                longitude = 105.4123
            ),
            provinces = listOf("Hà Nội", "TP. Hồ Chí Minh", "Đà Nẵng"),
            wards = listOf("Xã Vân Hòa", "Phường Cầu Giấy"),
            onBackClick = {},
            onSaveSuccess = {},
            onPickMapClick = { _, _ -> },
            onRetryLoad = {},
            onProvinceSelected = {},
            onSaveAddress = { _, _, _ -> }
        )
    }
}

@Preview(name = "Địa điểm lấy hàng • Lỗi", showBackground = true, showSystemUi = true)
@Composable
private fun SellerPickupScreenErrorPreview() {
    AgritechTheme {
        SellerPickupContent(
            state = SellerPickupUiState(
                loadFailed = true,
                error = "Không tải được địa điểm lấy hàng. Vui lòng thử lại."
            ),
            provinces = emptyList(),
            wards = emptyList(),
            onBackClick = {},
            onSaveSuccess = {},
            onPickMapClick = { _, _ -> },
            onRetryLoad = {},
            onProvinceSelected = {},
            onSaveAddress = { _, _, _ -> }
        )
    }
}