import { useEffect, useRef, useState } from 'react';
import { MessageCircle, X } from 'lucide-react';
import aiService from '../services/aiService';

const MAX_MESSAGE_LENGTH = 1000;

function getErrorMessage(error) {
  if (error.status === 503) {
    return error.errorCode === 'AI_UNAVAILABLE'
      ? 'Chức năng AI chưa được cấu hình.'
      : 'Dịch vụ AI đang bận hoặc hết quota. Vui lòng thử lại sau.';
  }
  if (error.status === 502) return 'Gemini chưa trả lời được. Bạn có thể thử lại.';
  if (error.status === 504) return 'Gemini phản hồi quá thời gian chờ. Vui lòng thử lại.';
  return error.message || 'Không thể gửi câu hỏi. Vui lòng thử lại.';
}

export default function AiChat() {
  const [isOpen, setIsOpen] = useState(false);
  const [isDemo, setIsDemo] = useState(false);
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');
  const pendingRequest = useRef(null);
  const messageList = useRef(null);
  const question = input.trim();
  const isTooLong = question.length > MAX_MESSAGE_LENGTH;

  useEffect(() => () => pendingRequest.current?.abort(), []);

  useEffect(() => {
    if (messageList.current) {
      messageList.current.scrollTop = messageList.current.scrollHeight;
    }
  }, [isOpen, messages, isLoading, error]);

  async function sendMessage(event) {
    event.preventDefault();
    if (!question || isTooLong || pendingRequest.current) return;

    setError('');
    setInput('');
    setMessages((current) => [...current, { role: 'student', text: question }]);

    if (import.meta.env.DEV && isDemo) {
      setMessages((current) => [...current, {
        role: 'ai',
        text: 'Hãy dùng dự án học tập hoặc hoạt động tình nguyện để minh họa kỹ năng của bạn trong CV.',
        demo: true,
      }]);
      return;
    }

    const request = new AbortController();
    pendingRequest.current = request;
    setIsLoading(true);
    try {
      const { reply } = await aiService.chat(question, request.signal);
      if (!request.signal.aborted) {
        setMessages((current) => [...current, { role: 'ai', text: reply }]);
      }
    } catch (failure) {
      if (!request.signal.aborted) {
        setError(getErrorMessage(failure));
        setInput(question);
      }
    } finally {
      if (!request.signal.aborted) {
        pendingRequest.current = null;
        setIsLoading(false);
      }
    }
  }

  return (
    <div className="fixed bottom-4 right-4 z-40 flex flex-col items-end gap-3">
      {isOpen && (
        <section id="job-ai-chat" aria-labelledby="job-ai-chat-title"
          className="flex max-h-[calc(100dvh-6rem)] w-[min(24rem,calc(100vw-2rem))] flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xl">
          <header className="flex items-center justify-between gap-3 border-b border-slate-200 px-4 py-3">
            <h2 id="job-ai-chat-title" className="font-semibold text-slate-900">Tư vấn tìm việc</h2>
            <button type="button" onClick={() => setIsOpen(false)} aria-label="Đóng tư vấn tìm việc"
              className="rounded-md p-1 text-slate-600 hover:bg-slate-100">
              <X className="h-5 w-5" aria-hidden="true" />
            </button>
          </header>
          {import.meta.env.DEV && (
            <label className="flex items-center gap-2 px-4 pt-3 text-xs font-semibold text-slate-700">
              <input type="checkbox" checked={isDemo} disabled={isLoading}
                onChange={(event) => setIsDemo(event.target.checked)} />
              DEMO – Dữ liệu giả lập
            </label>
          )}
          <div ref={messageList} role="log" aria-label="Tin nhắn tư vấn"
            className="h-64 min-h-0 space-y-3 overflow-y-auto px-4 py-3 text-sm">
            {messages.length === 0 && (
              <p className="text-slate-600">Bạn muốn hỏi gì về CV, phỏng vấn, kỹ năng hoặc tìm việc part-time?</p>
            )}
            {messages.map(({ role, text, demo }, index) => (
              <div key={index} className={role === 'student'
                ? 'ml-6 rounded-xl bg-red-50 p-3 text-slate-900'
                : 'mr-6 rounded-xl bg-slate-100 p-3 text-slate-900'}>
                <p className="mb-1 text-xs font-semibold">{role === 'student' ? 'Bạn' : 'AI'}</p>
                {import.meta.env.DEV && demo && (
                  <p className="mb-1 text-xs font-semibold">DEMO – Dữ liệu giả lập</p>
                )}
                <p className="whitespace-pre-wrap break-words">{text}</p>
              </div>
            ))}
            {isLoading && <p role="status" className="text-slate-600">Đang chờ AI trả lời…</p>}
          </div>
          <form onSubmit={sendMessage} className="space-y-2 border-t border-slate-200 p-3">
            {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
            {isTooLong && <p role="alert" className="text-sm text-red-700">Câu hỏi không được vượt quá 1.000 ký tự.</p>}
            <div className="flex items-end gap-2">
              <textarea aria-label="Câu hỏi tư vấn" placeholder="Nhập câu hỏi" rows={2}
                value={input} disabled={isLoading} onChange={(event) => setInput(event.target.value)}
                className="min-w-0 flex-1 resize-none rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-red-600 focus:outline-none" />
              <button type="submit" disabled={!question || isTooLong || isLoading}
                className="rounded-lg bg-red-700 px-4 py-2 text-sm font-semibold text-white hover:bg-red-800 disabled:opacity-50">
                Gửi
              </button>
            </div>
          </form>
        </section>
      )}
      <button type="button" onClick={() => setIsOpen((open) => !open)}
        aria-expanded={isOpen} aria-controls={isOpen ? 'job-ai-chat' : undefined}
        className="inline-flex items-center gap-2 rounded-full bg-red-700 px-4 py-3 text-sm font-semibold text-white shadow-lg hover:bg-red-800">
        <MessageCircle className="h-5 w-5" aria-hidden="true" />
        {isOpen ? 'Đóng tư vấn' : 'Tư vấn tìm việc'}
      </button>
    </div>
  );
}
