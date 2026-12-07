import { useEffect, useRef, useState } from 'react';
import aiService from '../services/aiService';

const MAX_FILE_SIZE = 5 * 1024 * 1024;
const PROFILE_FIELDS = [
  ['fullName', 'Họ và tên'],
  ['school', 'Trường học'],
  ['major', 'Chuyên ngành'],
];
const ERROR_MESSAGES = {
  400: 'Yêu cầu trích xuất không hợp lệ. Hãy kiểm tra tệp và xác nhận đồng ý.',
  413: 'Tệp PDF không được vượt quá 5 MiB.',
  415: 'Chỉ hỗ trợ tệp PDF.',
  422: 'Không đọc được văn bản từ PDF. Hãy chọn một PDF có văn bản.',
  502: 'Gemini chưa xử lý được CV. Bạn có thể thử lại hoặc chỉnh sửa hồ sơ thủ công.',
  503: 'Dịch vụ AI đang bận hoặc hết quota. Vui lòng thử lại sau.',
  504: 'Gemini phản hồi quá thời gian chờ. Vui lòng thử lại.',
};

function validateFile(file) {
  if (!file) return '';
  if (!/\.pdf$/i.test(file.name) || (file.type && file.type !== 'application/pdf')) {
    return ERROR_MESSAGES[415];
  }
  if (!file.size) return 'Tệp PDF đang trống.';
  return file.size > MAX_FILE_SIZE ? ERROR_MESSAGES[413] : '';
}

function extractionError(error) {
  const message = error.errorCode === 'AI_UNAVAILABLE'
    ? 'Chức năng AI chưa được cấu hình. Bạn vẫn có thể chỉnh sửa hồ sơ thủ công.'
    : error.errorCode === 'AI_INVALID_RESPONSE'
      ? 'Gemini trả kết quả không hợp lệ. Bạn có thể thử lại hoặc chỉnh sửa hồ sơ thủ công.'
      : ERROR_MESSAGES[error.status] || error.message || 'Không thể trích xuất CV.';
  return error.requestId && error.requestId !== 'N/A'
    ? `${message} Mã yêu cầu: ${error.requestId}`
    : message;
}

function toDraft({ fullName, school, major, skills }) {
  return {
    fullName: fullName ?? '',
    school: school ?? '',
    major: major ?? '',
    skills: skills.join('\n'),
  };
}

export default function CvExtractionPanel({ onApply, disabled }) {
  const [file, setFile] = useState(null);
  const [consent, setConsent] = useState(false);
  const [draft, setDraft] = useState(null);
  const [isDemo, setIsDemo] = useState(false);
  const [includeSkills, setIncludeSkills] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');
  const [applied, setApplied] = useState(false);
  const pendingRequest = useRef(null);
  const fileError = validateFile(file);

  useEffect(() => () => pendingRequest.current?.abort(), []);

  function handleFileChange(event) {
    pendingRequest.current?.abort();
    pendingRequest.current = null;
    setFile(event.target.files[0] ?? null);
    setConsent(false);
    setDraft(null);
    setIsDemo(false);
    setIncludeSkills(false);
    setIsLoading(false);
    setError('');
    setApplied(false);
  }

  async function extract() {
    if (!file || fileError || !consent || pendingRequest.current || disabled) return;

    const request = new AbortController();
    pendingRequest.current = request;
    setIsLoading(true);
    setDraft(null);
    setIsDemo(false);
    setIncludeSkills(false);
    setApplied(false);
    setError('');
    try {
      const data = await aiService.extractCv(file, request.signal);
      if (!request.signal.aborted) setDraft(toDraft(data));
    } catch (failure) {
      if (!request.signal.aborted) setError(extractionError(failure));
    } finally {
      if (pendingRequest.current === request) {
        pendingRequest.current = null;
        setIsLoading(false);
      }
    }
  }

  function apply() {
    const applyError = onApply(draft, includeSkills);
    setError(applyError);
    setApplied(!applyError);
  }

  const fieldClass = 'w-full rounded-lg border border-slate-300 px-3 py-2 text-sm';
  const buttonClass = 'rounded-lg bg-slate-800 px-3 py-2 text-sm font-semibold text-white disabled:opacity-50';

  return (
    <section aria-labelledby="cv-ai-title" className="mb-5 space-y-3 rounded-xl border border-slate-200 p-4">
      <h3 id="cv-ai-title" className="font-semibold text-slate-900">Trích xuất thông tin từ CV bằng AI</h3>
      <label className="block text-sm text-slate-700">
        CV dạng PDF có văn bản, tối đa 5 MiB
        <input type="file" accept=".pdf,application/pdf" onChange={handleFileChange}
          disabled={disabled} className="mt-1 block w-full text-sm" />
      </label>
      <label className="flex items-start gap-2 text-sm text-slate-700">
        <input type="checkbox" checked={consent} disabled={disabled}
          onChange={(event) => setConsent(event.target.checked)} className="mt-1" />
        Tôi đồng ý gửi văn bản trích xuất từ CV đến Google Gemini.
      </label>
      <div className="flex flex-wrap items-center gap-3">
        <button type="button" onClick={extract} className={buttonClass}
          disabled={disabled || !file || Boolean(fileError) || !consent || isLoading}>
          {isLoading ? 'Đang trích xuất…' : 'Trích xuất bằng AI'}
        </button>
        {import.meta.env.DEV && (
          <button type="button" disabled={disabled || isLoading} className="text-sm font-semibold text-slate-700 underline"
            onClick={() => {
              setDraft(toDraft({ fullName: 'Nguyễn Văn Minh', school: null, major: null,
                skills: ['Java', 'Giao tiếp'] }));
              setIsDemo(true);
              setIncludeSkills(false);
              setError('');
              setApplied(false);
            }}>
            DEMO – Dữ liệu giả lập
          </button>
        )}
      </div>
      {fileError && <p role="alert" className="text-sm text-red-700">{fileError}</p>}
      {isLoading && <p role="status" className="text-sm text-slate-600">Đang đọc CV, vui lòng chờ.</p>}
      {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
      {draft && (
        <fieldset disabled={disabled} className="space-y-3 border-t border-slate-200 pt-3">
          <legend className="px-1 text-sm font-semibold text-slate-900">
            {import.meta.env.DEV && isDemo ? 'Bản nháp · DEMO – Dữ liệu giả lập' : 'Bản nháp từ CV'}
          </legend>
          {PROFILE_FIELDS.map(([name, label]) => (
            <label key={name} className="block text-sm text-slate-700">
              {label}
              <input type="text" maxLength={100} value={draft[name]} className={fieldClass}
                placeholder="Giữ giá trị hiện tại"
                onChange={(event) => {
                  setDraft({ ...draft, [name]: event.target.value });
                  setApplied(false);
                  setError('');
                }} />
            </label>
          ))}
          <label className="block text-sm text-slate-700">
            Kỹ năng (mỗi dòng một kỹ năng)
            <textarea rows={3} value={draft.skills} className={fieldClass}
              onChange={(event) => {
                setDraft({ ...draft, skills: event.target.value });
                setApplied(false);
                setError('');
              }} />
          </label>
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input type="checkbox" checked={includeSkills}
              onChange={(event) => {
                setIncludeSkills(event.target.checked);
                setApplied(false);
                setError('');
              }} />
            Chèn kỹ năng vào nội dung CV
          </label>
          <button type="button" className={buttonClass} onClick={apply}>Áp dụng vào biểu mẫu</button>
          {applied && <p role="status" className="text-sm text-green-700">Đã áp dụng. Nhấn Lưu hồ sơ để lưu thay đổi.</p>}
        </fieldset>
      )}
    </section>
  );
}
