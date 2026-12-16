package com.example.agritech_mobile.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.agritech_mobile.ui.theme.AgritechTheme

@Composable
fun ProductSearchContent(
    state: ProductSearchUiState,
    onExecuteSearch: (String) -> Unit,
    onProductClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    currentUserId: String? = null
) {
    if (state.isSearching || state.isSuggesting) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    key(state.query, state.farmerId, state.hasSearched) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = 16.dp,
                vertical = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.hasSearched) {
                item {
                    Text(
                        text = "Tìm thấy ${state.totalElements} sản phẩm",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                if (state.products.isEmpty()) {
                    item {
                        Text("Không tìm thấy sản phẩm phù hợp.")
                    }
                } else {
                    items(state.products.chunked(2)) { rowProducts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowProducts.forEach { product ->
                                SuggestedProductCard(
                                    product = product.toProductCard(currentUserId),
                                    modifier = Modifier.weight(1f),
                                    onClick = { onProductClick(product.id) }
                                )
                            }

                            if (rowProducts.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                if (state.suggestions.isNotEmpty()) {
                    items(state.suggestions) { suggestion ->
                        TextSuggestionItem(
                            text = suggestion,
                            onClick = { onExecuteSearch(suggestion) }
                        )
                    }
                } else if (state.error == null) {
                    item {
                        Text(
                            text = if (state.query.isBlank()) {
                                "Nhập tên sản phẩm để tìm kiếm."
                            } else {
                                "Chưa có gợi ý. Bấm tìm kiếm để xem kết quả."
                            }
                        )
                    }
                }
            }

            state.error?.let { error ->
                item {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (!state.hasSearched && state.query.isNotBlank()) {
                    item {
                        OutlinedButton(
                            onClick = { onExecuteSearch(state.query) }
                        ) {
                            Text("Tìm kiếm lại")
                        }
                    }
                }
            }

            if (state.hasSearched && state.hasMore) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isLoadingMore) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            OutlinedButton(onClick = onLoadMore) {
                                Text(
                                    if (state.error != null) {
                                        "Thử tải lại"
                                    } else {
                                        "Tải thêm"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Tìm kiếm • Gợi ý", showBackground = true)
@Composable
private fun ProductSearchSuggestionsPreview() {
    AgritechTheme {
        ProductSearchContent(
            state = ProductSearchUiState(
                query = "cà chua",
                suggestions = listOf("Cà chua hữu cơ", "Cà chua bi Đà Lạt", "Cà chua chín cây")
            ),
            onExecuteSearch = {},
            onProductClick = {},
            onLoadMore = {}
        )
    }
}
