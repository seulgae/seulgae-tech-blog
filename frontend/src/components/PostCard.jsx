import { Link } from "react-router-dom";
import { formatDate } from "./format";

/** 목록 카드 하나. */
export default function PostCard({ post }) {
  return (
    <article className="post-card">
      <Link to={`/posts/${post.slug}`} className="post-card-link">
        <h2>{post.title}</h2>
        <p>{post.summary}</p>
      </Link>
      <div className="post-card-footer">
        <time dateTime={post.createdAt}>{formatDate(post.createdAt)}</time>
        <ul className="tag-list">
          {post.tags.slice(0, 3).map((tag) => (
            <li key={tag}><Link to={`/?tag=${encodeURIComponent(tag)}`}>{tag}</Link></li>
          ))}
        </ul>
      </div>
    </article>
  );
}
