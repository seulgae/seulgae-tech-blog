import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { api, postsPath } from "../api/client";
import CategoryFilter from "../components/CategoryFilter";
import PostCard from "../components/PostCard";

const PAGE_SIZE = 20;

/** 홈: 카테고리·태그·검색으로 거르는 카드 목록. 주소 쿼리(?category=, ?tag=, ?q=)와 연결됩니다. */
export default function HomePage() {
  const [params, setParams] = useSearchParams();
  const category = params.get("category");
  const tag = params.get("tag");
  const q = params.get("q");

  const [groups, setGroups] = useState([]);
  const [posts, setPosts] = useState([]);
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const [status, setStatus] = useState("loading");
  const [query, setQuery] = useState(q ?? "");

  useEffect(() => {
    api.get("/api/categories").then(setGroups).catch(() => setGroups([]));
  }, []);

  useEffect(() => {
    let cancelled = false;
    setStatus("loading");
    api.get(postsPath({ category, tag, q, page: 0, size: PAGE_SIZE }))
      .then((data) => {
        if (cancelled) return;
        setPosts(data.items);
        setTotal(data.total);
        setPage(0);
        setStatus("ready");
      })
      .catch(() => !cancelled && setStatus("error"));
    return () => { cancelled = true; };
  }, [category, tag, q]);

  const loadMore = async () => {
    const next = page + 1;
    const data = await api.get(postsPath({ category, tag, q, page: next, size: PAGE_SIZE }));
    setPosts((current) => [...current, ...data.items]);
    setPage(next);
  };

  const update = (changes) => {
    const nextParams = new URLSearchParams(params);
    Object.entries(changes).forEach(([key, value]) => (value ? nextParams.set(key, value) : nextParams.delete(key)));
    setParams(nextParams);
  };

  return (
    <div className="home">
      <div className="home-toolbar">
        <CategoryFilter groups={groups} selected={category} onSelect={(id) => update({ category: id })} />
        <form className="search-form" role="search" onSubmit={(e) => { e.preventDefault(); update({ q: query.trim() }); }}>
          <input type="search" value={query} onChange={(e) => setQuery(e.target.value)}
            placeholder="검색어를 입력하세요" aria-label="글 검색" />
        </form>
      </div>
      {tag && (
        <p className="active-filter">
          태그 <strong>#{tag}</strong>
          <button type="button" className="text-button" onClick={() => update({ tag: null })}>해제</button>
        </p>
      )}
      {status === "error" && <p className="empty">글을 불러오지 못했습니다.</p>}
      {status === "ready" && posts.length === 0 && <p className="empty">조건에 맞는 글이 없습니다.</p>}
      <div className="post-grid">
        {posts.map((post) => <PostCard key={post.slug} post={post} />)}
      </div>
      {status === "ready" && posts.length < total && (
        <button type="button" className="load-more" onClick={loadMore}>더 보기</button>
      )}
    </div>
  );
}
