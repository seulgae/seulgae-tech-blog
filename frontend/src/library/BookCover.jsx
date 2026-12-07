import { Link } from "react-router-dom";
import { coverStyle } from "./coverStyle";
import { percent } from "../reader/progress";
import "./library.css";

/** 책 표지 한 권. 왼쪽 책등 그림자와 진행률 띠를 그립니다. */
export default function BookCover({ book, categoryLabel, ratio, size = "md" }) {
  const { background, accent } = coverStyle(book.categoryId, book.slug);
  return (
    <Link to={`/posts/${encodeURIComponent(book.slug)}`} className={`book book-${size}`} aria-label={book.title}>
      <div className="book-cover" aria-hidden="true" style={{ background, "--cover-accent": accent }}>
        <span className="book-cover-cat">{categoryLabel ?? book.categoryId}</span>
        <span className="book-cover-title">{book.title}</span>
        <span className="book-cover-rule" />
      </div>
      <div className="book-meta">
        <span className="book-title">{book.title}</span>
        {ratio !== undefined && (
          <span className="book-progress">
            <span className="book-progress-bar"><span style={{ width: `${percent(ratio)}%` }} /></span>
            <span>{percent(ratio)}%</span>
          </span>
        )}
      </div>
    </Link>
  );
}
