import { Link } from "react-router-dom";
import { formatDotDate } from "./format";

/** 홈 목록의 한 줄: 번호, 제목(줄바꿈 허용), 요약, 카테고리·날짜·태그. */
export default function PostRow({ post, index, categoryLabel }) {
  return (
    <li className="post-row">
      <Link to={`/posts/${encodeURIComponent(post.slug)}`} className="post-row-link">
        <span className="post-row-no" aria-hidden="true">{String(index).padStart(2, "0")}</span>
        <span className="post-row-main">
          <strong className="post-row-title">{post.title}</strong>
          {post.summary && <span className="post-row-summary">{post.summary}</span>}
          <span className="post-row-meta">
            {categoryLabel && <span>{categoryLabel}</span>}
            <time dateTime={post.createdAt}>{formatDotDate(post.createdAt)}</time>
            {post.tags?.length > 0 && <span className="post-row-tags">{post.tags.map((t) => `#${t}`).join(" ")}</span>}
          </span>
        </span>
      </Link>
    </li>
  );
}
