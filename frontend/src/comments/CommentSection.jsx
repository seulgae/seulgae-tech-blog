import { useCallback, useEffect, useRef, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { commentApi } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import CommentForm from "./CommentForm";
import CommentItem from "./CommentItem";

/** 책 끝에 붙는 댓글 영역. data-slot="comments" 는 뷰어의 스와이프 방지·인쇄 CSS 가 찾습니다. */
export default function CommentSection({ slug }) {
  const { me } = useAuth();
  const location = useLocation();
  const [comments, setComments] = useState(null);
  const [failed, setFailed] = useState(false);
  const [notice, setNotice] = useState(null);

  const latest = useRef(0);
  const load = useCallback(async () => {
    const mine = ++latest.current; // 늦게 도착한 옛 응답은 버립니다.
    try {
      const list = await commentApi.list(slug);
      if (mine === latest.current) { setComments(list); setFailed(false); }
    } catch {
      if (mine === latest.current) setFailed(true);
    }
  }, [slug]);
  useEffect(() => { load(); return () => { latest.current++; }; }, [load]);

  const create = async (body, parentId) => {
    await commentApi.create(slug, { body, parentId });
    await load();
  };
  const edit = async (id, body) => {
    await commentApi.update(slug, id, { body });
    await load();
  };
  const remove = async (id) => {
    if (!window.confirm("댓글을 삭제할까요?")) return;
    setNotice(null);
    try {
      await commentApi.remove(slug, id);
      await load();
    } catch (e) {
      setNotice(e.message);
    }
  };

  const next = encodeURIComponent(location.pathname + location.search);

  return (
    <section className="reader-comments" data-slot="comments" aria-label="댓글">
      <h2 className="comments-title">댓글{comments ? ` ${countAll(comments)}` : ""}</h2>
      {me ? (
        <CommentForm label="댓글 입력" onSubmit={(b) => create(b, null)} />
      ) : (
        <p className="comments-login"><Link to={`/login?next=${next}`}>로그인하고 댓글 쓰기</Link></p>
      )}
      {notice && <p className="comment-error" role="alert">{notice}</p>}
      {failed && <p className="comment-error" role="alert">댓글을 불러오지 못했습니다.</p>}
      {comments && comments.length === 0 && <p className="comments-empty">첫 댓글을 남겨 보세요.</p>}
      {comments && comments.length > 0 && (
        <ul className="comment-list">
          {comments.map((c) => (
            <CommentItem key={c.id} comment={c} me={me} onReply={(id, b) => create(b, id)} onEdit={edit} onRemove={remove} />
          ))}
        </ul>
      )}
    </section>
  );
}

const countAll = (list) => list.reduce((n, c) => n + (c.deleted ? 0 : 1) + countAll(c.replies ?? []), 0);
