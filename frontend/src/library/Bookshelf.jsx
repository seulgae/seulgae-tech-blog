import { useId } from "react";
import BookCover from "./BookCover";

/** 제목이 붙은 선반 한 칸. layout 이 scroll 이면 가로 스크롤, grid 면 여러 줄 그리드(모바일 3열). */
export default function Bookshelf({ title, books, labels = {}, progress, layout = "scroll" }) {
  const id = useId();
  if (!books.length) return null;
  return (
    <section className="shelf" aria-labelledby={id}>
      <header className="shelf-head">
        <h2 id={id}>{title}</h2>
        <span className="shelf-count">{books.length}권</span>
      </header>
      <div className={`shelf-row shelf-${layout}`}>
        {books.map((book) => (
          <BookCover key={book.slug} book={book} categoryLabel={labels[book.categoryId]}
            ratio={progress ? progress[book.slug] : undefined} />
        ))}
      </div>
      <div className="shelf-plank" aria-hidden="true" />
    </section>
  );
}
