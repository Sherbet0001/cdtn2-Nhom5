import React, { useEffect, useRef, useState } from 'react';
import jobService from '../services/jobService';

export default function ApplicationCvDialog({ applicationId, fileName, onClose }) {
  const dialogRef = useRef(null);
  const [attempt, setAttempt] = useState(0);
  const [url, setUrl] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    const dialog = dialogRef.current;
    dialog.showModal();
    return () => dialog.close();
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    let objectUrl;
    jobService.getApplicationCv(applicationId, controller.signal)
      .then((pdf) => {
        if (controller.signal.aborted) return;
        if (pdf.type !== 'application/pdf') throw new Error('Máy chủ không trả về tệp PDF.');
        objectUrl = URL.createObjectURL(pdf);
        setUrl(objectUrl);
      })
      .catch((failure) => {
        if (!controller.signal.aborted) setError(failure);
      });

    return () => {
      controller.abort();
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [applicationId, attempt]);

  return (
    <dialog
      ref={dialogRef}
      aria-labelledby="application-cv-title"
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
      className="m-auto w-[min(92vw,60rem)] rounded-2xl border border-slate-200 p-5 shadow-xl backdrop:bg-slate-900/50"
    >
      <div className="mb-4 flex items-center justify-between gap-4">
        <h2 id="application-cv-title" className="break-all font-bold text-slate-900">{fileName}</h2>
        <button type="button" onClick={onClose} className="rounded-lg border border-slate-300 px-3 py-1 text-sm">
          Đóng
        </button>
      </div>
      {error && (
        <div role="alert" className="space-y-2 text-sm text-red-700">
          <p>{error.message || 'Không thể tải tệp CV.'}</p>
          {error.requestId && error.requestId !== 'N/A' && <p>Mã yêu cầu {error.requestId}</p>}
          <button
            type="button"
            className="font-semibold underline"
            onClick={() => {
              setError(null);
              setAttempt((previous) => previous + 1);
            }}
          >
            Thử lại
          </button>
        </div>
      )}
      {!error && !url && <p role="status" className="text-sm text-slate-600">Đang tải CV…</p>}
      {url && (
        <>
          <a href={url} download={fileName} className="mb-3 inline-block text-sm font-semibold text-red-700 underline">
            Tải CV xuống
          </a>
          <iframe src={url} title={fileName} className="h-[65vh] w-full rounded-lg border border-slate-200" />
        </>
      )}
    </dialog>
  );
}
