import { FormEvent, useRef, useState } from 'react';
import { FileText, Upload } from 'lucide-react';
import { vietnameseValidation } from '../../lib/vietnameseValidation';
import { KnowledgeDocumentDto } from '../../types/api';
import { knowledgeApi } from '../../services/knowledgeApi';
import { formatSize, MAX_TITLE_LENGTH, useKnowledgeAction } from './knowledgeView';

const MAX_FILE_BYTES = 10_485_760;

/** K05 validates selection locally; the server still checks real MIME, content and size. */
export function KnowledgeUpload({ onCancel, onUploaded }: {
  onCancel: () => void; onUploaded: (document: KnowledgeDocumentDto) => void;
}) {
  const input = useRef<HTMLInputElement>(null);
  const [title, setTitle] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [fileError, setFileError] = useState('');
  const action = useKnowledgeAction();

  /** Rejects an invalid replacement rather than silently submitting the previous file. */
  const selectFile = (files: FileList | null) => {
    if (action.busy) return;
    action.clearError();
    setFile(null);
    const selected = files?.[0];
    if (!selected) return;
    if (files.length !== 1) setFileError('Vui lòng chọn một tệp mỗi lần tải lên.');
    else if (!/\.(pdf|txt|md)$/i.test(selected.name)) setFileError('Tệp không được hỗ trợ. Chỉ nhận PDF, TXT hoặc MD.');
    else if (selected.size > MAX_FILE_BYTES) setFileError('Tệp vượt quá dung lượng cho phép. Vui lòng chọn tệp tối đa 10 MB.');
    else if (selected.size === 0) setFileError('Tệp rỗng. Vui lòng chọn tệp có nội dung.');
    else { setFile(selected); setFileError(''); }
    if (input.current) input.current.value = '';
  };
  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (file && title.trim()) void action.run(signal => knowledgeApi.uploadDocument(title.trim(), file, signal), onUploaded);
  };
  return <>
    <header className="kb-heading"><h1>Tải tài liệu lên</h1>
      <p>Hệ thống xử lý tài liệu sau khi tải lên. Trợ lý AI chỉ dùng tài liệu đã công bố.</p></header>
    <p className="sr-only" role="status">{action.busy ? 'Đang tải lên…' : ''}</p>
    <div className="kb-upload-layout">
      <form {...vietnameseValidation} className="kb-upload-paper" onSubmit={submit} aria-busy={action.busy}>
        <p className="kb-label kb-form-heading">PHIẾU NHẬN TÀI LIỆU</p>
        <fieldset disabled={action.busy}>
          <label htmlFor="kb-upload-title">Tiêu đề tài liệu</label>
          <input id="kb-upload-title" value={title} maxLength={MAX_TITLE_LENGTH} required onChange={event => setTitle(event.target.value)}
            placeholder="Ví dụ: Chính sách bảo hành tivi" />
          <label htmlFor="kb-file">Tệp tài liệu</label>
          <input ref={input} id="kb-file" type="file" accept=".pdf,.txt,.md" hidden onChange={event => selectFile(event.target.files)} />
          <div className="kb-drop-zone" onDragOver={event => event.preventDefault()} onDrop={event => {
            event.preventDefault(); selectFile(event.dataTransfer.files);
          }}>
            <Upload size={24} /><p>Kéo tệp vào đây hoặc</p>
            <button type="button" onClick={() => input.current?.click()}>Chọn tệp</button>
            <p className="kb-caption">PDF (có lớp chữ hoặc bản quét OCR), TXT hoặc MD · Tối đa 10 MB</p>
          </div>
          {file && <div className="kb-selected-file"><FileText size={20} /><div><strong>{file.name}</strong><p>{formatSize(file.size)}</p></div>
            <button className="kb-link" type="button" onClick={() => { setFile(null); setFileError(''); action.clearError(); }}>Bỏ chọn</button></div>}
          {(fileError || action.error) && <p className="kb-alert" role="alert">{fileError || action.error}</p>}
          {!file && !fileError && <p className="kb-caption">Chọn tệp và nhập tiêu đề trước khi tải lên.</p>}
          <footer className="kb-actions"><button type="button" onClick={onCancel}>Hủy</button>
            <button className="kb-primary" type="submit" disabled={!title.trim() || !file || action.busy}>
              {action.busy ? 'Đang tải lên…' : 'Tải lên'}</button></footer>
        </fieldset>
      </form>
      <aside className="kb-side-panel kb-upload-steps"><h2 className="kb-label">SAU KHI TẢI LÊN</h2>
        <ol><li><strong>Đã tải lên</strong><p>Tệp được lưu và xếp lượt xử lý.</p></li>
          <li><strong>Đang xử lý</strong><p>Trích văn bản và chia đoạn. Lỗi tạm thời được tự thử lại, tối đa 3 lần tính cả lần đầu.</p></li>
          <li><strong>Sẵn sàng</strong><p>Xử lý xong, tài liệu chờ bạn công bố.</p></li>
          <li><strong>Công bố</strong><p>Nhân viên tìm thấy tài liệu; trợ lý AI có thể trích dẫn.</p></li></ol>
        <p>Hệ thống tự nhận diện chữ trên các trang scan trong PDF (tối đa 20 trang cần OCR). Sau khi xử lý xong, bạn có thể công bố tài liệu.</p>
      </aside>
    </div>
  </>;
}
