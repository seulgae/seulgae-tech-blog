import { useState } from "react";
import CommentForm from "./CommentForm";

const fmt = (iso) => (iso ? new Date(iso).toLocaleDateString("ko-KR", { year: "numeric", month: "long", day: "numeric" }) : "");

/**
 * 댓글 한 건과 그 답글. 답글은 최상위 댓글에만 달 수 있고(한 단계), 내 댓글만 수정·삭제할 수 있습니다.
 */
export default function CommentItem({ comment, me, topLevel = true, onReply, onEdit, onRemove }) {
  const [mode, setMode] = useState(null); // null | "reply" | "edit"
  const done = () => setMode(null);

  return (
    <li className="comment" data-deleted={comment.deleted || undefined}>
      <div className="comment-head">
        <strong>{comment.deleted ? "" : comment.authorName}</strong>
        <time dateTime={comment.createdAt}>{fmt(comment.createdAt)}</time>
      </div>
      {mode === "edit" ? (
        <CommentForm label="댓글 수정" initial={comment.body} submitLabel="저장" onCancel={done}
          onSubmit={async (b) => { await onEdit(comment.id, b); done(); }} />
      ) : (
        <p className="comment-body">{comment.body}</p>
      )}
      {!comment.deleted && mode !== "edit" && (
        <div className="comment-actions">
          {topLevel && me && <button type="button" className="comment-btn" onClick={() => setMode(mode === "reply" ? null : "reply")}>답글</button>}
          {comment.mine && <button type="button" className="comment-btn" onClick={() => setMode("edit")}>수정</button>}
          {comment.mine && <button type="button" className="comment-btn" onClick={() => onRemove(comment.id)}>삭제</button>}
        </div>
      )}
      {mode === "reply" && (
        <CommentForm label="답글 입력" submitLabel="답글 등록" onCancel={done}
          onSubmit={async (b) => { await onReply(comment.id, b); done(); }} />
      )}
      {comment.replies?.length > 0 && (
        <ul className="comment-replies">
          {comment.replies.map((r) => (
            <CommentItem key={r.id} comment={r} me={me} topLevel={false} onEdit={onEdit} onRemove={onRemove} />
          ))}
        </ul>
      )}
    </li>
  );
}
