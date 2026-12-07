import { useEffect, useMemo, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import { postApi } from "../api/client";
import CommentSection from "../comments/CommentSection";
import MarkdownView from "../components/MarkdownView";
import Toc from "../components/Toc";
import { extractHeadings } from "../components/headings";
import { formatDotDate } from "../components/format";
import usePageTitle from "../components/usePageTitle";
import ReviewPromptButton from "../components/ReviewPromptButton";
import NotFoundPage from "./NotFoundPage";
import "../styles/print.css";

/** 위쪽 얇은 읽기 진행 막대(스크롤 위치만 보여 주고 저장하지 않습니다). */
function ReadingProgress() {
  const [ratio, setRatio] = useState(0);
  useEffect(() => {
    const onScroll = () => {
      const max = document.documentElement.scrollHeight - window.innerHeight;
      setRatio(max > 0 ? Math.min(1, window.scrollY / max) : 0);
    };
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);
  return <div className="reading-progress" aria-hidden="true" style={{ transform: `scaleX(${ratio})` }} />;
}

/** 글 상세: 위에서 아래로 스크롤하며 읽는 본문, 오른쪽 목차, 이전·다음 글, 댓글. */
export default function PostPage() {
  const { slug } = useParams();
  const { hash } = useLocation();
  const navigate = useNavigate();
  const [post, setPost] = useState(null);
  const [label, setLabel] = useState(null);
  const [status, setStatus] = useState("loading");

  usePageTitle(post?.title ?? null);

  useEffect(() => {
    let alive = true;
    setStatus("loading");
    postApi.get(slug)
      .then((data) => { if (alive) { setPost(data); setStatus("ready"); } })
      .catch((e) => alive && setStatus(e.status === 404 ? "missing" : "error"));
    return () => { alive = false; };
  }, [slug]);

  useEffect(() => {
    if (!post) return;
    postApi.categories()
      .then((g) => setLabel((g ?? []).flatMap((x) => x.subs).find((s) => s.id === post.categoryId)?.label ?? null))
      .catch(() => {});
  }, [post]);

  // 본문이 그려진 뒤 주소의 #앵커로, 없으면 맨 위로 이동합니다.
  useEffect(() => {
    if (status !== "ready") return;
    if (hash) document.getElementById(decodeURIComponent(hash.slice(1)))?.scrollIntoView?.();
    else window.scrollTo?.(0, 0);
  }, [status, hash, slug]);

  const headings = useMemo(() => (post ? extractHeadings(post.bodyMd ?? "") : []), [post]);

  const remove = async () => {
    if (!window.confirm("이 글을 삭제할까요? 목록과 상세에서 사라집니다.")) return;
    await postApi.remove(slug);
    navigate("/");
  };

  if (status === "missing") return <NotFoundPage />;
  if (status === "error") return <p className="state-box" role="alert">글을 불러오지 못했습니다.</p>;
  if (status === "loading" || !post) return <p className="state-box" role="status">불러오는 중…</p>;

  return (
    <>
      <ReadingProgress />
      <div className="post-layout">
        <article className="post">
          <header className="post-head">
            <p className="post-cat">
              <Link to={`/?category=${encodeURIComponent(post.categoryId)}`}>{label ?? post.categoryId}</Link>
            </p>
            <h1>{post.title}</h1>
            <div className="post-meta">
              {post.authorName && <span>{post.authorName}</span>}
              <time dateTime={post.createdAt}>{formatDotDate(post.createdAt)}</time>
              <span className="post-tools">
                <button type="button" className="btn btn-ghost btn-sm" onClick={() => window.print()}>인쇄</button>
                {post.canEdit && <ReviewPromptButton post={post} />}
                {post.canEdit && <Link className="btn btn-ghost btn-sm" to={`/write/${encodeURIComponent(post.slug)}`}>수정</Link>}
                {post.canEdit && <button type="button" className="btn btn-ghost btn-sm danger" onClick={remove}>삭제</button>}
              </span>
            </div>
            {post.tags?.length > 0 && (
              <ul className="tag-list" aria-label="태그">
                {post.tags.map((t) => <li key={t}><Link className="tag-link" to={`/?tag=${encodeURIComponent(t)}`}>#{t}</Link></li>)}
              </ul>
            )}
          </header>

          {headings.length > 0 && (
            <details className="toc-mobile">
              <summary>목차</summary>
              <Toc headings={headings} />
            </details>
          )}

          <MarkdownView source={post.bodyMd ?? ""} />

          <nav className="post-nav" aria-label="이전·다음 글">
            {post.prev ? (
              <Link to={`/posts/${encodeURIComponent(post.prev.slug)}`} className="post-nav-item prev">
                <span>Prev</span><strong>{post.prev.title}</strong>
              </Link>
            ) : <span />}
            {post.next ? (
              <Link to={`/posts/${encodeURIComponent(post.next.slug)}`} className="post-nav-item next">
                <span>Next</span><strong>{post.next.title}</strong>
              </Link>
            ) : <span />}
          </nav>

          <CommentSection slug={slug} />
        </article>
        <aside className="post-aside"><Toc headings={headings} /></aside>
      </div>
    </>
  );
}
