import { useEffect, useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { postApi } from "../api/client";
import Pagination from "../components/Pagination";
import PostRow from "../components/PostRow";
import usePageTitle from "../components/usePageTitle";

export const PAGE_SIZE = 10;

/** 홈: 글 목록(한 쪽 10개, 넘으면 아래 쪽 번호), 검색, 오른쪽 카테고리, 태그 필터. 상태는 주소(?q, category, tag, page)에 둡니다. */
export default function HomePage() {
  const [params, setParams] = useSearchParams();
  const q = params.get("q") ?? "";
  const category = params.get("category") ?? "";
  const tag = params.get("tag") ?? "";
  const page = Math.max(0, Number.parseInt(params.get("page") ?? "1", 10) - 1 || 0);
  const [groups, setGroups] = useState([]);
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);

  usePageTitle(tag ? `#${tag}` : q ? `"${q}" 검색` : null);

  useEffect(() => {
    postApi.categories().then((g) => setGroups(g ?? [])).catch(() => setGroups([]));
  }, []);

  useEffect(() => {
    let alive = true;
    setError(null);
    postApi.list({ q, category, tag, page, size: PAGE_SIZE })
      .then((res) => alive && setResult({ items: res?.items ?? [], total: res?.total ?? 0 }))
      .catch((e) => alive && setError(e.message));
    return () => { alive = false; };
  }, [q, category, tag, page]);

  const subs = useMemo(() => groups.flatMap((g) => g.subs).filter((s) => s.count > 0), [groups]);
  const labels = useMemo(() => Object.fromEntries(subs.map((s) => [s.id, s.label])), [subs]);
  const allCount = useMemo(() => subs.reduce((n, s) => n + s.count, 0), [subs]);

  const update = (next, { keepPage = false } = {}) => {
    const p = new URLSearchParams(params);
    Object.entries(next).forEach(([k, v]) => (v ? p.set(k, v) : p.delete(k)));
    if (!keepPage) p.delete("page");
    setParams(p);
  };
  const goPage = (n) => {
    update({ page: n > 0 ? String(n + 1) : "" }, { keepPage: true });
    window.scrollTo?.(0, 0);
  };

  const totalPages = result ? Math.ceil(result.total / PAGE_SIZE) : 0;

  return (
    <div className="home">
      <div className="home-body">
        <section className="home-list" aria-label="글 목록">
          <div className="list-head">
            <h1 className="list-title">
              {category ? labels[category] ?? category : "전체 글"}{tag && <> · #{tag}</>}{q && <> · “{q}”</>}
              {result && <em className="list-count">{result.total}</em>}
            </h1>
            {(tag || q) && <button type="button" className="link-btn" onClick={() => update({ tag: "", q: "" })}>필터 해제</button>}
          </div>

          {error && <p className="state-box" role="alert">{error}</p>}
          {!result && !error && <p className="state-box" role="status">불러오는 중…</p>}
          {result && result.items.length === 0 && <p className="state-box">조건에 맞는 글이 없습니다.</p>}

          {result && result.items.length > 0 && (
            <ol className="post-list">
              {result.items.map((p) => (
                <PostRow key={p.slug} post={p} categoryLabel={labels[p.categoryId]} />
              ))}
            </ol>
          )}

          <Pagination page={page} totalPages={totalPages} onChange={goPage} />
        </section>

        <aside className="home-side">
          <nav className="category-nav" aria-label="카테고리">
            <p className="side-title">Category</p>
            <button type="button" aria-pressed={!category} onClick={() => update({ category: "" })}>
              <span>전체</span><span className="mono">{allCount}</span>
            </button>
            {subs.map((s) => (
              <button type="button" key={s.id} aria-pressed={category === s.id}
                onClick={() => update({ category: category === s.id ? "" : s.id })}>
                <span>{s.label}</span><span className="mono">{s.count}</span>
              </button>
            ))}
          </nav>
        </aside>
      </div>
    </div>
  );
}
