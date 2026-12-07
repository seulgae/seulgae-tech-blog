import { useEffect, useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { postApi } from "../api/client";
import Bookshelf from "../library/Bookshelf";
import { listInProgress } from "../reader/progress";

const PAGE_SIZE = 50;

/** 조건에 맞는 글을 50개씩 끝까지 가져옵니다. */
async function fetchAll(opts) {
  const all = [];
  for (let page = 0; ; page += 1) {
    const res = await postApi.list({ ...opts, page, size: PAGE_SIZE });
    all.push(...(res?.items ?? []));
    if (!res || all.length >= res.total || !res.items?.length) return all;
  }
}

/** 서재(홈): 이어 읽기 선반, 카테고리 그룹별 선반, 검색·카테고리 필터. */
export default function LibraryPage() {
  const [params, setParams] = useSearchParams();
  const q = params.get("q") ?? "";
  const category = params.get("category") ?? "";
  const [draft, setDraft] = useState(q);
  const [groups, setGroups] = useState([]);
  const [books, setBooks] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => { setDraft(q); }, [q]);

  useEffect(() => {
    postApi.categories().then((g) => setGroups(g ?? [])).catch(() => setGroups([]));
  }, []);

  useEffect(() => {
    let alive = true;
    setBooks(null);
    setError(null);
    fetchAll({ q, category })
      .then((list) => alive && setBooks(list))
      .catch((e) => alive && setError(e.message));
    return () => { alive = false; };
  }, [q, category]);

  const labels = useMemo(() => Object.fromEntries(groups.flatMap((g) => g.subs.map((s) => [s.id, s.label]))), [groups]);
  const inProgress = useMemo(() => listInProgress(), []);
  const progressMap = useMemo(() => Object.fromEntries(inProgress.map((p) => [p.slug, p.ratio])), [inProgress]);

  const filtering = Boolean(q || category);
  const update = (next) => {
    const p = new URLSearchParams(params);
    Object.entries(next).forEach(([k, v]) => (v ? p.set(k, v) : p.delete(k)));
    setParams(p);
  };

  const shelves = useMemo(() => {
    if (!books) return [];
    const placed = new Set();
    const result = groups.map((g) => {
      const ids = new Set(g.subs.map((s) => s.id));
      const list = books.filter((b) => ids.has(b.categoryId));
      list.forEach((b) => placed.add(b.slug));
      return { key: g.groupId, title: g.groupLabel, books: list };
    });
    const rest = books.filter((b) => !placed.has(b.slug));
    if (rest.length) result.push({ key: "_etc", title: "기타", books: rest });
    return result;
  }, [books, groups]);

  const continuing = books && !filtering
    ? inProgress.map((p) => books.find((b) => b.slug === p.slug)).filter(Boolean)
    : [];

  return (
    <div className="library">
      <section className="library-hero">
        <p className="library-eyebrow">SEULGAE LIBRARY</p>
        <h1 className="library-title">서재</h1>
        <form className="library-search" role="search"
          onSubmit={(e) => { e.preventDefault(); update({ q: draft.trim() }); }}>
          <input type="search" aria-label="책 검색" placeholder="제목, 내용으로 찾기"
            value={draft} onChange={(e) => setDraft(e.target.value)} />
          <button type="submit">검색</button>
        </form>
        <nav className="library-chips" aria-label="카테고리">
          <button type="button" className={!category ? "chip on" : "chip"} onClick={() => update({ category: "" })}>전체</button>
          {groups.flatMap((g) => g.subs).filter((s) => s.count > 0).map((s) => (
            <button type="button" key={s.id} className={category === s.id ? "chip on" : "chip"}
              onClick={() => update({ category: category === s.id ? "" : s.id })}>{s.label}</button>
          ))}
        </nav>
      </section>

      {error && <p className="library-empty" role="alert">{error}</p>}
      {!books && !error && <p className="library-empty">책장을 정리하는 중…</p>}

      {books && (
        <>
          <Bookshelf title="이어 읽기" books={continuing} labels={labels} progress={progressMap} />
          {filtering ? (
            books.length
              ? <Bookshelf title="검색 결과" books={books} labels={labels} layout="grid" />
              : <p className="library-empty">찾는 책이 없습니다.</p>
          ) : (
            shelves.map((s) => <Bookshelf key={s.key} title={s.title} books={s.books} labels={labels} />)
          )}
        </>
      )}
    </div>
  );
}
