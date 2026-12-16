import { useEffect, useRef, useState } from "react";
import { Alert, Button, Segmented, Space, Table, Tag, Typography, Upload } from "antd";
import type { UploadFile, UploadProps } from "antd";
import { InboxOutlined, ReloadOutlined, UploadOutlined } from "@ant-design/icons";
import axios from "axios";
import { aiApi, getErrorMessage } from "../api";

type KnowledgeFile = { source: string; chunks: number };
type KnowledgeResponse = {
  status: string;
  total_chunks: number;
  files: KnowledgeFile[];
};
type UploadResponse = { status: string; message: string; chunks_added: number };
type ChatProvider = "ollama" | "gemini";
type ChatProviderStatus = {
  status: string;
  provider: ChatProvider;
  ollama_model: string;
  gemini_model: string;
  gemini_configured: boolean;
  last_fallback_reason: string | null;
  last_fallback_at: string | null;
};
type PricePriority = "local_first" | "gemini_first";
type PriceProviderStatus = {
  status: string;
  priority: PricePriority;
  local_ready: boolean;
  gemini_configured: boolean;
};
const supported = /\.(txt|md|pdf|docx)$/i;

export default function KnowledgePage() {
  const [fileList, setFileList] = useState<UploadFile[]>([]);
  const [catalog, setCatalog] = useState<KnowledgeResponse>();
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [listError, setListError] = useState<string>();
  const [uploadError, setUploadError] = useState<string>();
  const [success, setSuccess] = useState<string>();
  const [revision, setRevision] = useState(0);
  const [providerStatus, setProviderStatus] = useState<ChatProviderStatus>();
  const [providerLoading, setProviderLoading] = useState(true);
  const [providerSaving, setProviderSaving] = useState(false);
  const [providerError, setProviderError] = useState<string>();
  const [providerSuccess, setProviderSuccess] = useState<string>();
  const [providerRevision, setProviderRevision] = useState(0);
  const [priceStatus, setPriceStatus] = useState<PriceProviderStatus>();
  const [priceLoading, setPriceLoading] = useState(true);
  const [priceSaving, setPriceSaving] = useState(false);
  const [priceError, setPriceError] = useState<string>();
  const [priceSuccess, setPriceSuccess] = useState<string>();
  const [priceRevision, setPriceRevision] = useState(0);
  const uploadRequest = useRef<AbortController | null>(null);
  const uploadInProgress = useRef(false);

  useEffect(() => {
    const controller = new AbortController();
    aiApi.get<ChatProviderStatus>("/chat-provider", { signal: controller.signal })
      .then(({ data }) => { if (!controller.signal.aborted) setProviderStatus(data); })
      .catch((error: unknown) => { if (!controller.signal.aborted) setProviderError(getErrorMessage(error)); })
      .finally(() => { if (!controller.signal.aborted) setProviderLoading(false); });
    return () => controller.abort();
  }, [providerRevision]);

  function reloadProvider() {
    setProviderLoading(true);
    setProviderError(undefined);
    setProviderRevision(value => value + 1);
  }

  async function switchProvider(nextProvider: ChatProvider) {
    if (providerSaving || providerStatus?.provider === nextProvider) return;
    setProviderSaving(true);
    setProviderError(undefined);
    setProviderSuccess(undefined);
    try {
      const { data } = await aiApi.put<ChatProviderStatus>("/chat-provider", { provider: nextProvider });
      setProviderStatus(data);
      setProviderSuccess(
        data.provider === "gemini"
          ? `Đã chuyển trợ lý AI sang Gemini (${data.gemini_model}). Hệ thống sẽ tự quay về Ollama nếu hết lượt hoặc lỗi mạng.`
          : `Đã chuyển trợ lý AI về Ollama cục bộ (${data.ollama_model}).`,
      );
    } catch (error: unknown) {
      setProviderError(getErrorMessage(error));
    } finally {
      setProviderSaving(false);
    }
  }

  useEffect(() => {
    const controller = new AbortController();
    aiApi.get<PriceProviderStatus>("/price-provider", { signal: controller.signal })
      .then(({ data }) => { if (!controller.signal.aborted) setPriceStatus(data); })
      .catch((error: unknown) => { if (!controller.signal.aborted) setPriceError(getErrorMessage(error)); })
      .finally(() => { if (!controller.signal.aborted) setPriceLoading(false); });
    return () => controller.abort();
  }, [priceRevision]);

  function reloadPriceProvider() {
    setPriceLoading(true);
    setPriceError(undefined);
    setPriceRevision(value => value + 1);
  }

  async function switchPricePriority(nextPriority: PricePriority) {
    if (priceSaving || priceStatus?.priority === nextPriority) return;
    setPriceSaving(true);
    setPriceError(undefined);
    setPriceSuccess(undefined);
    try {
      const { data } = await aiApi.put<PriceProviderStatus>("/price-provider", { priority: nextPriority });
      setPriceStatus(data);
      setPriceSuccess(
        data.priority === "gemini_first"
          ? "Đã chuyển gợi ý giá sang ưu tiên Gemini Search trực tuyến trước (tự dự phòng về Random Forest cục bộ khi lỗi mạng/hết lượt)."
          : "Đã chuyển gợi ý giá về ưu tiên Random Forest cục bộ trước (mặc định).",
      );
    } catch (error: unknown) {
      setPriceError(getErrorMessage(error));
    } finally {
      setPriceSaving(false);
    }
  }

  useEffect(() => {
    const controller = new AbortController();
    aiApi.get<KnowledgeResponse>("/knowledge-files", { signal: controller.signal })
      .then(({ data }) => { if (!controller.signal.aborted) setCatalog(data); })
      .catch((error: unknown) => { if (!controller.signal.aborted) setListError(getErrorMessage(error)); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [revision]);

  function reloadFiles() {
    setLoading(true);
    setListError(undefined);
    setRevision(value => value + 1);
  }

  useEffect(() => {
    return () => {
      uploadRequest.current?.abort();
    };
  }, []);

  const beforeUpload: UploadProps["beforeUpload"] = (file) => {
    setSuccess(undefined);
    if (!supported.test(file.name)) {
      setUploadError("Chỉ hỗ trợ tài liệu .txt, .md, .pdf và .docx.");
      return Upload.LIST_IGNORE;
    }
    if (file.size === 0) {
      setUploadError("Tệp đang trống. Hãy chọn tài liệu có nội dung.");
      return Upload.LIST_IGNORE;
    }
    setUploadError(undefined);
    setFileList([file]);
    return false;
  };

  async function upload() {
    const file = fileList[0]?.originFileObj ?? fileList[0];
    if (!(file instanceof File) || uploadInProgress.current) return;
    uploadInProgress.current = true;
    const controller = new AbortController();
    uploadRequest.current = controller;
    setUploading(true);
    setUploadError(undefined);
    setSuccess(undefined);
    const form = new FormData();
    form.append("file", file);
    try {
      const { data } = await aiApi.post<UploadResponse>("/upload-knowledge", form, {
        signal: controller.signal,
      });
      if (controller.signal.aborted) return;
      setSuccess(`Đã nạp “${file.name}” thành công (${data.chunks_added.toLocaleString("vi-VN")} đoạn nội dung).`);
      setFileList([]);
      reloadFiles();
    } catch (error: unknown) {
      if (!controller.signal.aborted && !axios.isCancel(error)) {
        setUploadError(getErrorMessage(error));
      }
    } finally {
      uploadInProgress.current = false;
      if (!controller.signal.aborted) setUploading(false);
    }
  }

  return (
    <Space orientation="vertical" size="large" style={{ width: "100%" }}>
      <section className="panel">
        <div className="panel-heading">
          <h2>Mô hình trợ lý AI (AgriBot)</h2>
          <p>Mặc định dùng Ollama cục bộ. Có thể chuyển sang Gemini để phản hồi nhanh hơn và tự động quay về Ollama nếu hết lượt hoặc lỗi mạng.</p>
        </div>
        <Space orientation="vertical" size="middle" style={{ width: "100%" }}>
          <Space wrap align="center">
            <Segmented<ChatProvider>
              value={providerStatus?.provider ?? "ollama"}
              disabled={providerLoading || providerSaving}
              onChange={(value) => void switchProvider(value)}
              options={[
                {
                  label: `Ollama cục bộ (Chính${providerStatus ? ` · ${providerStatus.ollama_model}` : ""})`,
                  value: "ollama",
                },
                {
                  label: `Gemini Cloud (Phụ${providerStatus ? ` · ${providerStatus.gemini_model}` : ""})`,
                  value: "gemini",
                  disabled: providerStatus ? !providerStatus.gemini_configured : true,
                },
              ]}
            />
            {providerStatus && (
              <Tag color={providerStatus.provider === "gemini" ? "blue" : "green"}>
                Đang dùng: {providerStatus.provider === "gemini" ? providerStatus.gemini_model : providerStatus.ollama_model}
              </Tag>
            )}
            <Button icon={<ReloadOutlined />} loading={providerLoading} disabled={providerSaving}
              onClick={reloadProvider}>Kiểm tra trạng thái</Button>
          </Space>
          {providerStatus && !providerStatus.gemini_configured && (
            <Typography.Text type="secondary">
              Chưa phát hiện GEMINI_API_KEY trên máy chủ AI nên chỉ dùng được Ollama cục bộ.
            </Typography.Text>
          )}
          {providerStatus?.last_fallback_reason && (
            <Alert
              type="warning"
              showIcon
              title={`Đã tự động chuyển về Ollama (${providerStatus.ollama_model})${providerStatus.last_fallback_at ? ` lúc ${providerStatus.last_fallback_at}` : ""}: ${providerStatus.last_fallback_reason}`}
            />
          )}
          {providerError && <Alert type="error" showIcon title={providerError} />}
          {providerSuccess && <Alert type="success" showIcon title={providerSuccess} />}
        </Space>
      </section>
      <section className="panel">
        <div className="panel-heading">
          <h2>Ưu tiên gợi ý giá tham khảo</h2>
          <p>Chọn tầng ưu tiên chạy trước khi người bán tra cứu giá: Random Forest cục bộ (nhanh, mặc định) hoặc Gemini Search trực tuyến (sát giá thị trường hiện tại).</p>
        </div>
        <Space orientation="vertical" size="middle" style={{ width: "100%" }}>
          <Space wrap align="center">
            <Segmented<PricePriority>
              value={priceStatus?.priority ?? "local_first"}
              disabled={priceLoading || priceSaving}
              onChange={(value) => void switchPricePriority(value)}
              options={[
                {
                  label: "Random Forest cục bộ trước (Mặc định)",
                  value: "local_first",
                },
                {
                  label: "Gemini Search trực tuyến trước",
                  value: "gemini_first",
                  disabled: priceStatus ? !priceStatus.gemini_configured : true,
                },
              ]}
            />
            {priceStatus && (
              <Tag color={priceStatus.priority === "gemini_first" ? "blue" : "green"}>
                Đang ưu tiên: {priceStatus.priority === "gemini_first" ? "Gemini Search" : "Random Forest"}
              </Tag>
            )}
            <Button icon={<ReloadOutlined />} loading={priceLoading} disabled={priceSaving}
              onClick={reloadPriceProvider}>Kiểm tra trạng thái</Button>
          </Space>
          {priceStatus && !priceStatus.gemini_configured && (
            <Typography.Text type="secondary">
              Chưa phát hiện GEMINI_API_KEY trên máy chủ AI nên chỉ dùng được Random Forest cục bộ.
            </Typography.Text>
          )}
          {priceError && <Alert type="error" showIcon title={priceError} />}
          {priceSuccess && <Alert type="success" showIcon title={priceSuccess} />}
        </Space>
      </section>
      <section className="panel">
        <div className="panel-heading">
          <h2>Nạp tài liệu cho trợ lý AI</h2>
          <p>Bổ sung kiến thức để trợ lý tra cứu khi trả lời câu hỏi.</p>
        </div>
        <Space orientation="vertical" size="middle" style={{ width: "100%" }}>
          <Upload.Dragger
            accept=".txt,.md,.pdf,.docx"
            multiple={false}
            maxCount={1}
            fileList={fileList}
            beforeUpload={beforeUpload}
            disabled={uploading}
            onRemove={() => { setFileList([]); setUploadError(undefined); }}
          >
            <p className="ant-upload-drag-icon"><InboxOutlined /></p>
            <p className="ant-upload-text">Chọn hoặc kéo thả tài liệu vào đây</p>
            <p className="ant-upload-hint">Hỗ trợ TXT, Markdown, PDF có văn bản và Word (.docx). Mỗi lần nạp một tệp.</p>
          </Upload.Dragger>
          <Typography.Text type="secondary">
            Tài liệu sẽ được bổ sung vào kho kiến thức hiện có. PDF chỉ chứa ảnh cần được chuyển thành văn bản trước khi nạp.
          </Typography.Text>
          {uploadError && <Alert type="error" showIcon title={uploadError} />}
          {success && <Alert type="success" showIcon title={success} />}
          {uploading && <Alert type="info" showIcon title="Đang đọc và nạp tài liệu. Vui lòng giữ trang này mở đến khi có kết quả." />}
          <div>
            <Button type="primary" icon={<UploadOutlined />} loading={uploading}
              disabled={fileList.length === 0} onClick={() => void upload()}>
              {uploading ? "Đang nạp tài liệu" : "Nạp tài liệu"}
            </Button>
          </div>
        </Space>
      </section>
      <section className="panel">
        <div className="panel-heading">
          <h2>Tài liệu đã nạp</h2>
          <p>Các nguồn tài liệu đang có trong kho kiến thức của trợ lý.</p>
        </div>
        <Space wrap style={{ marginBottom: 16 }}>
          <Button icon={<ReloadOutlined />} loading={loading} disabled={uploading}
            onClick={reloadFiles}>Tải lại danh sách</Button>
          {catalog && <Tag color="green">{catalog.files.length.toLocaleString("vi-VN")} nguồn · {catalog.total_chunks.toLocaleString("vi-VN")} đoạn nội dung</Tag>}
        </Space>
        {listError && <Alert type="error" showIcon title={listError} style={{ marginBottom: 16 }} />}
        <Table<KnowledgeFile>
          rowKey="source"
          dataSource={catalog?.files ?? []}
          loading={loading}
          columns={[
            { title: "Nguồn tài liệu", dataIndex: "source", render: (value: string) => <span style={{ overflowWrap: "anywhere" }}>{value}</span> },
            { title: "Số đoạn nội dung", dataIndex: "chunks", width: 180, render: (value: number) => value.toLocaleString("vi-VN") },
          ]}
          locale={{ emptyText: listError ? "Chưa tải được danh sách tài liệu" : "Chưa có tài liệu nào được nạp" }}
          pagination={{ pageSize: 10, showSizeChanger: false, hideOnSinglePage: true }}
        />
      </section>
    </Space>
  );
}
