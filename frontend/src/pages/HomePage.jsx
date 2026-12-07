import { useEffect, useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { postApi } from "../api/client";
import PostCard from "../components/PostCard";
import usePageTitle from "../components/usePageTitle";

const PAGE_SIZE = 12;
/** 카테고리 그룹마다 다른 푸른 계열 색상(hue). */
const GROUP_HUES = [217, 199, 231, 188, 245, 207];

/** 홈: 카테고리 칩·검색·태그 필터와 글 카드 목록(더 보기). */
export default function HomePage() {
  const [params, setParams] = useSearchParams();
  const q = params.get("q") ?? "";
  const category = params.get("category") ?? "";
  const tag = params.get("tag") ?? "";
  const [draft, setDraft] = useState(q);
  const [groups, setGroups] = useState([]);
  const [posts, setPosts] = useState(null);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState(null);

  usePageTitle(tag ? `#${tag}` : q ? `"${q}" 검색` : null);

  useEffect(() => { setDraft(q); }, [q]);
  useEffect(() => {
    postApi.categories().then((g) => setGroups(g ?? [])).catch(() => setGroups([]));
  }, []);

  useEffect(() => {
    let alive = true;
    setPosts(null);
    setError(null);
    setPage(0);
    postApi.list({ q, category, tag, page: 0, size: PAGE_SIZE })
      .then((res) => { if (alive) { setPosts(res?.items ?? []); setTotal(res?.total ?? 0); } })
      .catch((e) => alive && setError(e.message));
    return () => { alive = false; };
  }, [q, category, tag]);

  const loadMore = async () => {
    setLoadingMore(true);
    try {
      const res = await postApi.list({ q, category, tag, page: page + 1, size: PAGE_SIZE });
      setPosts((prev) => [...prev, ...(res?.items ?? [])]);
      setPage(page + 1);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoadingMore(false);
    }
  };

  const { labels, hues } = useMemo(() => {
    const l = {}; const h = {};
    groups.forEach((g, i) => g.subs.forEach((s) => { l[s.id] = s.label; h[s.id] = GROUP_HUES[i % GROUP_HUES.length]; }));
    return { labels: l, hues: h };
  }, [groups]);

  const update = (next) => {
    const p = new URLSearchParams(params);
    Object.entries(next).forEach(([k, v]) => (v ? p.set(k, v) : p.delete(k)));
    setParams(p);
  };

  return (
    <div className="home">
      <section className="home-hero">
        <h1>개발하며 배운 것들을 기록합니다</h1>
        <p>백엔드 · 데이터베이스 · 인프라 운영 이야기</p>
        <form className="search-box" role="search" onSubmit={(e) => { e.preventDefault(); update({ q: draft.trim() }); }}>
          <input type="search" aria-label="글 검색" placeholder="제목, 내용으로 검색"
            value={draft} onChange={(e) => setDraft(e.target.value)} />
          <button type="submit" className="btn btn-primary">검색</button>
        </form>
      </section>

      <nav className="chips" aria-label="카테고리">
        <button type="button" className={!category ? "chip on" : "chip"} onClick={() => update({ category: "" })}>전체</button>
        {groups.flatMap((g) => g.subs).filter((s) => s.count > 0).map((s) => (
          <button type="button" key={s.id} className={category === s.id ? "chip on" : "chip"}
            onClick={() => update({ category: category === s.id ? "" : s.id })}>
            {s.label}<span className="chip-count">{s.count}</span>
          </button>
        ))}
      </nav>

      {tag && (
        <p className="filter-note">
          <span className="tag">#{tag}</span> 태그 글
          <button type="button" className="btn btn-ghost btn-sm" onClick={() => update({ tag: "" })}>태그 해제</button>
        </p>
      )}

      {error && <p className="state-box" role="alert">{error}</p>}
      {!posts && !error && <p className="state-box" role="status">불러오는 중…</p>}
      {posts && posts.length === 0 && <p className="state-box">조건에 맞는 글이 없습니다.</p>}

      {posts && posts.length > 0 && (
        <div className="post-grid">
          {posts.map((p) => <PostCard key={p.slug} post={p} categoryLabel={labels[p.categoryId]} hue={hues[p.categoryId] ?? 217} />)}
        </div>
      )}

      {posts && posts.length < total && (
        <div className="more">
          <button type="button" className="btn btn-ghost" onClick={loadMore} disabled={loadingMore}>
            {loadingMore ? "불러오는 중…" : "더 보기"}
          </button>
        </div>
      )}
    </div>
  );
}
