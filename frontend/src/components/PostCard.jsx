import { Link } from "react-router-dom";
import { formatDate } from "./format";

/** 홈 카드: 카테고리 색 띠, 제목, 요약, 날짜·태그. */
export default function PostCard({ post, categoryLabel, hue }) {
  return (
    <article className="post-card" style={{ "--card-hue": hue }}>
      <Link to={`/posts/${encodeURIComponent(post.slug)}`} className="post-card-link">
        <div className="post-card-band" aria-hidden="true" />
        <div className="post-card-body">
          {categoryLabel && <p className="post-card-cat">{categoryLabel}</p>}
          <h2 className="post-card-title">{post.title}</h2>
          {post.summary && <p className="post-card-summary">{post.summary}</p>}
          <div className="post-card-meta">
            <time dateTime={post.createdAt}>{formatDate(post.createdAt)}</time>
            {post.tags?.slice(0, 3).map((t) => <span key={t} className="tag">#{t}</span>)}
          </div>
        </div>
      </Link>
    </article>
  );
}
