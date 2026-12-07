import { useId } from "react";
import BookCover from "./BookCover";

/** 제목이 붙은 선반 한 칸. 데스크톱은 가로 스크롤, 모바일은 그리드. */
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
