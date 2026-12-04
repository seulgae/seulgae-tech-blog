import { useEffect, useMemo, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import { api } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import MarkdownView from "../components/MarkdownView";
import Toc from "../components/Toc";
import { extractHeadings } from "../components/headings";
import { formatDate } from "../components/format";
import NotFoundPage from "./NotFoundPage";

/** 글 상세: 본문, 오른쪽 목차, 이전·다음 글. 관리자에게는 수정·삭제 버튼을 보여 줍니다. */
export default function PostPage() {
  const { slug } = useParams();
  const { hash } = useLocation();
  const { user } = useAuth();
  const navigate = useNavigate();
  const [post, setPost] = useState(null);
  const [status, setStatus] = useState("loading");

  useEffect(() => {
    let cancelled = false;
    setStatus("loading");
    api.get(`/api/posts/${encodeURIComponent(slug)}`)
      .then((data) => {
        if (cancelled) return;
        setPost(data);
        setStatus("ready");
        document.title = `${data.title} | seulgae.log`;
      })
      .catch((error) => !cancelled && setStatus(error.status === 404 ? "missing" : "error"));
    return () => { cancelled = true; };
  }, [slug]);

  // 본문이 그려진 뒤 주소의 #앵커로 이동합니다.
  useEffect(() => {
    if (status !== "ready") return;
    if (hash) document.getElementById(decodeURIComponent(hash.slice(1)))?.scrollIntoView?.();
    else window.scrollTo?.(0, 0);
  }, [status, hash, slug]);

  const headings = useMemo(() => (post ? extractHeadings(post.bodyMd) : []), [post]);

  const handleDelete = async () => {
    if (!window.confirm("이 글을 삭제할까요? 목록과 상세에서 사라집니다.")) return;
    await api.delete(`/api/posts/${encodeURIComponent(slug)}`);
    navigate("/");
  };

  if (status === "missing") return <NotFoundPage />;
  if (status === "error") return <p className="empty">글을 불러오지 못했습니다.</p>;
  if (status === "loading" || !post) return <p className="empty" role="status">불러오는 중…</p>;

  return (
    <div className="post-layout">
      <article className="post">
        <header className="post-head">
          <h1>{post.title}</h1>
          <div className="post-meta">
            <span>seulgae</span>
            <span aria-hidden="true">·</span>
            <time dateTime={post.createdAt}>{formatDate(post.createdAt)}</time>
            {user && (
              <span className="post-admin">
                <Link to={`/write/${post.slug}`}>수정</Link>
                <button type="button" onClick={handleDelete}>삭제</button>
              </span>
            )}
          </div>
          <ul className="tag-list large">
            {post.tags.map((tag) => <li key={tag}><Link to={`/?tag=${encodeURIComponent(tag)}`}>{tag}</Link></li>)}
          </ul>
        </header>
        <MarkdownView source={post.bodyMd} />
        <nav className="post-nav" aria-label="이전·다음 글">
          {post.prev ? (
            <Link to={`/posts/${post.prev.slug}`} className="post-nav-item prev">
              <span>이전 포스트</span><strong>{post.prev.title}</strong>
            </Link>
          ) : <span />}
          {post.next && (
            <Link to={`/posts/${post.next.slug}`} className="post-nav-item next">
              <span>다음 포스트</span><strong>{post.next.title}</strong>
            </Link>
          )}
        </nav>
      </article>
      <aside className="post-aside"><Toc headings={headings} /></aside>
    </div>
  );
}
