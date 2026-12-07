import { Link } from "react-router-dom";
import ReaderSettings from "./ReaderSettings";

/** 뷰어 상단 메뉴(뒤로·제목·목차·설정·모드·인쇄·수정)와 하단 진행 바. */
export function ReaderTopBar({ visible, book, mode, panel, setPanel, onToggleMode, settings, onSettings, headings, onJump }) {
  const toggle = (name) => setPanel(panel === name ? null : name);
  const bookPath = `/posts/${encodeURIComponent(book.slug)}`;
  return (
    <header className="reader-toolbar reader-top" data-visible={visible} inert={!visible}>
      <div className="rt-row">
        <Link className="rt-icon" to={bookPath} aria-label="책 소개로">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 5l-7 7 7 7" /></svg>
        </Link>
        <p className="rt-title">{book.title}</p>
        <div className="rt-actions">
          {headings.length > 0 && (
            <button type="button" className="rt-icon" aria-label="목차" aria-expanded={panel === "toc"} onClick={() => toggle("toc")}>
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 6h16M4 12h16M4 18h10" /></svg>
            </button>
          )}
          <button type="button" className="rt-icon" aria-label="보기 설정" aria-expanded={panel === "settings"} onClick={() => toggle("settings")}>
            <span className="rt-aa" aria-hidden="true">가<small>가</small></span>
          </button>
          <button type="button" className="rt-icon" onClick={onToggleMode}
            aria-label={mode === "paged" ? "스크롤로 보기" : "페이지 넘김으로 보기"}>
            {mode === "paged"
              ? <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M7 3h10v18H7zM10 8h4M10 12h4M10 16h4" /></svg>
              : <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 5h8v14H3zM13 5h8v14h-8z" /></svg>}
          </button>
          <button type="button" className="rt-icon" aria-label="인쇄" onClick={() => window.print()}>
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M7 9V3h10v6M7 17H4v-7h16v7h-3M7 14h10v7H7z" /></svg>
          </button>
          {book.canEdit && <Link className="rt-text" to={`/write/${encodeURIComponent(book.slug)}`}>수정</Link>}
        </div>
      </div>
      {panel === "settings" && <ReaderSettings settings={settings} onChange={onSettings} />}
      {panel === "toc" && (
        <nav className="reader-panel reader-toc" aria-label="목차">
          <ol>
            {headings.map((h) => (
              <li key={h.id} className={`depth-${h.depth}`}>
                <a href={`#${h.id}`} onClick={(e) => { e.preventDefault(); onJump(h.id); }}>{h.text}</a>
              </li>
            ))}
          </ol>
        </nav>
      )}
    </header>
  );
}

export function ReaderBottomBar({ visible, mode, position }) {
  const pct = Math.round((position.ratio ?? 0) * 100);
  return (
    <footer className="reader-toolbar reader-bottom" data-visible={visible} inert={!visible}>
      <div className="rb-track" role="progressbar" aria-label="읽은 정도" aria-valuemin={0} aria-valuemax={100} aria-valuenow={pct}>
        <span style={{ width: `${pct}%` }} />
      </div>
      <p className="rb-count">{mode === "paged" ? `${position.page ?? 1} / ${position.count ?? 1}` : `${pct}%`}</p>
    </footer>
  );
}
