import { useEffect, useMemo, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { postApi } from "../api/client";
import BookCover from "../library/BookCover";
import { extractHeadings } from "../reader/headings";
import { formatDate } from "../reader/format";
import { loadProgress, percent } from "../reader/progress";
import NotFoundPage from "./NotFoundPage";

/** 책 소개: 표지, 정보, 목차, 읽기 버튼. */
export default function BookPage() {
  const { slug } = useParams();
  const [book, setBook] = useState(null);
  const [labels, setLabels] = useState({});
  const [status, setStatus] = useState("loading");
  const [error, setError] = useState(null);

  useEffect(() => {
    let alive = true;
    setStatus("loading");
    setError(null);
    postApi.get(slug)
      .then((b) => { if (alive) { setBook(b); setStatus("ok"); } })
      .catch((e) => {
        if (!alive) return;
        setError(e.message);
        setStatus(e.status === 404 ? "missing" : "error");
      });
    postApi.categories()
      .then((g) => alive && setLabels(Object.fromEntries((g ?? []).flatMap((x) => x.subs.map((s) => [s.id, s.label])))))
      .catch(() => {});
    return () => { alive = false; };
  }, [slug]);

  const headings = useMemo(() => (book ? extractHeadings(book.bodyMd ?? "") : []), [book]);
  const progress = useMemo(() => loadProgress(slug), [slug]);

  if (status === "missing") return <NotFoundPage />;
  if (status === "loading") return <p className="library-empty">책을 꺼내는 중…</p>;
  if (status === "error") return <p className="library-empty" role="alert">{error}</p>;

  const reading = progress && progress.ratio > 0 && progress.ratio < 1;
  const readPath = `/posts/${encodeURIComponent(book.slug)}/read`;

  return (
    <article className="bookpage">
      <div className="bookpage-top">
        <div className="bookpage-cover"><BookCover book={book} categoryLabel={labels[book.categoryId]} size="lg" /></div>
        <div className="bookpage-info">
          <p className="bookpage-cat">{labels[book.categoryId] ?? book.categoryId}</p>
          <h1 className="bookpage-title">{book.title}</h1>
          <p className="bookpage-byline">
            {book.authorName && <span>{book.authorName}</span>}
            <time dateTime={book.createdAt}>{formatDate(book.createdAt)}</time>
          </p>
          {book.tags?.length > 0 && (
            <ul className="bookpage-tags" aria-label="태그">
              {book.tags.map((t) => <li key={t}>{t}</li>)}
            </ul>
          )}
          <div className="bookpage-actions">
            <Link className="btn-primary" to={readPath}>
              {reading ? `이어 읽기 (${percent(progress.ratio)}%)` : "읽기 시작"}
            </Link>
            {book.canEdit && <Link className="btn-ghost" to={`/write/${encodeURIComponent(book.slug)}`}>수정</Link>}
          </div>
          {reading && (
            <div className="bookpage-progress" aria-hidden="true"><span style={{ width: `${percent(progress.ratio)}%` }} /></div>
          )}
        </div>
      </div>

      {book.summary && (
        <section className="bookpage-section">
          <h2>책 소개</h2>
          <p className="bookpage-summary">{book.summary}</p>
        </section>
      )}

      {headings.length > 0 && (
        <section className="bookpage-section">
          <h2>목차</h2>
          <nav aria-label="목차">
            <ol className="bookpage-toc">
              {headings.map((h) => (
                <li key={h.id} className={`depth-${h.depth}`}>
                  <Link to={`${readPath}#${h.id}`}>{h.text}</Link>
                </li>
              ))}
            </ol>
          </nav>
        </section>
      )}
    </article>
  );
}
