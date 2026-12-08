import { Link } from "react-router-dom";
import { formatDotDate } from "./format";

/** 홈 목록의 한 줄: 제목, 요약(두 줄), 카테고리 · 날짜. */
export default function PostRow({ post, categoryLabel }) {
  return (
    <li className="post-row">
      <Link to={`/posts/${encodeURIComponent(post.slug)}`} className="post-row-link">
        <strong className="post-row-title">{post.title}</strong>
        {post.summary && <span className="post-row-summary">{post.summary}</span>}
        <span className="post-row-meta">
          {categoryLabel && <span className="post-row-cat">{categoryLabel}</span>}
          <time dateTime={post.createdAt}>{formatDotDate(post.createdAt)}</time>
        </span>
      </Link>
    </li>
  );
}
