import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { adminApi } from "../../api/client";
import "../../styles/admin.css";
import usePageTitle from "../../components/usePageTitle";

const fmt = (iso) => (iso ? iso.slice(0, 16).replace("T", " ") : "-");

/** 댓글 관리: 최신순 목록과 삭제. */
export default function CommentsPage() {
  usePageTitle("댓글 관리");
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [tick, setTick] = useState(0);

  useEffect(() => {
    let alive = true;
    adminApi.comments({ page, size: 20 }).then((d) => { if (alive) { setData(d); setError(""); } }).catch((e) => alive && setError(e.message));
    return () => { alive = false; };
  }, [page, tick]);

  const remove = async (c) => {
    if (!window.confirm("이 댓글을 삭제할까요?")) return;
    setError("");
    try { await adminApi.removeComment(c.id); setTick((t) => t + 1); } catch (e) { setError(e.message); }
  };
  const pages = data ? Math.max(1, Math.ceil(data.total / data.size)) : 1;

  return (
    <div className="admin-page">
      <h1>댓글 관리</h1>
      {error && <p role="alert" className="admin-error">{error}</p>}
      {!data ? <p className="admin-empty">불러오는 중…</p> : data.items.length === 0 ? <p className="admin-empty">댓글이 없습니다.</p> : (
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead><tr><th>작성자</th><th>내용</th><th>글</th><th>작성일</th><th>관리</th></tr></thead>
            <tbody>
              {data.items.map((c) => (
                <tr key={c.id}>
                  <td>{c.authorName}</td><td className="cell-body">{c.body}</td>
                  <td><Link to={`/posts/${c.postSlug}`}>{c.postTitle}</Link></td><td>{fmt(c.createdAt)}</td>
                  <td className="admin-actions"><button type="button" className="danger" onClick={() => remove(c)}>삭제</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <div className="admin-pager">
        <button type="button" disabled={page <= 0} onClick={() => setPage(page - 1)}>이전</button>
        <span>{page + 1} / {pages}</span>
        <button type="button" disabled={page + 1 >= pages} onClick={() => setPage(page + 1)}>다음</button>
      </div>
    </div>
  );
}
