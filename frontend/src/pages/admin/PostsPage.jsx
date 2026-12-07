import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { adminApi } from "../../api/client";
import "../../styles/admin.css";
import usePageTitle from "../../components/usePageTitle";

const fmt = (iso) => (iso ? iso.slice(0, 10) : "-");

/** 글 관리: 삭제 포함 토글, 복구·삭제·수정. */
export default function PostsPage() {
  usePageTitle("글 관리");
  const [includeDeleted, setIncludeDeleted] = useState(false);
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [tick, setTick] = useState(0);
  const size = 20;

  useEffect(() => {
    let alive = true;
    adminApi.posts({ includeDeleted, page, size }).then((d) => { if (alive) { setData(d); setError(""); } }).catch((e) => alive && setError(e.message));
    return () => { alive = false; };
  }, [includeDeleted, page, tick]);

  const run = async (action) => {
    setError("");
    try { await action(); setTick((t) => t + 1); } catch (e) { setError(e.message); }
  };
  const remove = (p) => { if (window.confirm(`"${p.title}" 글을 삭제할까요?`)) run(() => adminApi.removePost(p.slug)); };
  const pages = data ? Math.max(1, Math.ceil(data.total / data.size)) : 1;

  return (
    <div className="admin-page">
      <h1>글 관리</h1>
      <label className="admin-check">
        <input type="checkbox" checked={includeDeleted} onChange={(e) => { setIncludeDeleted(e.target.checked); setPage(0); }} /> 삭제된 글 포함
      </label>
      {error && <p role="alert" className="admin-error">{error}</p>}
      {!data ? <p className="admin-empty">불러오는 중…</p> : data.items.length === 0 ? <p className="admin-empty">글이 없습니다.</p> : (
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead><tr><th>제목</th><th>분류</th><th>작성자</th><th>작성일</th><th>관리</th></tr></thead>
            <tbody>
              {data.items.map((p) => (
                <tr key={p.slug} className={p.deleted ? "is-deleted" : ""}>
                  <td>{p.deleted ? <span>{p.title} <em>(삭제됨)</em></span> : <Link to={`/posts/${p.slug}`}>{p.title}</Link>}</td>
                  <td>{p.categoryId}</td><td>{p.authorName}</td><td>{fmt(p.createdAt)}</td>
                  <td className="admin-actions">
                    {p.deleted
                      ? <button type="button" onClick={() => run(() => adminApi.restorePost(p.slug))}>복구</button>
                      : <>
                          <Link to={`/write/${p.slug}`}>수정</Link>
                          <button type="button" className="danger" onClick={() => remove(p)}>삭제</button>
                        </>}
                  </td>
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
