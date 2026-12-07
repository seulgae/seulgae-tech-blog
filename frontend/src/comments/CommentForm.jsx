import { useState } from "react";

export const MAX_COMMENT_LENGTH = 2000;

/**
 * 댓글 입력 폼. 새 댓글·답글·수정에 함께 씁니다.
 * onSubmit(body) 가 실패하면 던진 오류 메시지를 폼 아래에 보여 줍니다.
 */
export default function CommentForm({ label, initial = "", submitLabel = "등록", onSubmit, onCancel }) {
  const [body, setBody] = useState(initial);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const length = body.trim().length;
  const over = length > MAX_COMMENT_LENGTH;
  const empty = length === 0;

  const submit = async (e) => {
    e.preventDefault();
    if (over || empty || busy) return;
    setBusy(true);
    setError(null);
    try {
      await onSubmit(body.trim());
      setBody("");
    } catch (err) {
      setError(err.message || "댓글을 저장하지 못했습니다.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="comment-form" onSubmit={submit}>
      <textarea aria-label={label} value={body} rows={3} onChange={(e) => setBody(e.target.value)}
        placeholder="댓글을 입력하세요" />
      <div className="comment-form-row">
        <span className="comment-count" data-over={over} aria-live="polite">
          {length} / {MAX_COMMENT_LENGTH}
        </span>
        {onCancel && <button type="button" className="comment-btn" onClick={onCancel}>취소</button>}
        <button type="submit" className="comment-btn comment-btn-primary" disabled={over || empty || busy}>
          {submitLabel}
        </button>
      </div>
      {error && <p className="comment-error" role="alert">{error}</p>}
    </form>
  );
}
