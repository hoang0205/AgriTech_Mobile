import { useEffect, useRef, useState } from "react";
import { Alert, Button, Space, Table, Tag, Typography, Upload } from "antd";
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
  const uploadRequest = useRef<AbortController | null>(null);
  const uploadInProgress = useRef(false);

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
