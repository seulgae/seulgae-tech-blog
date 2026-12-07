import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useLocation, useParams } from "react-router-dom";
import { postApi } from "../api/client";
import MarkdownView from "../reader/MarkdownView";
import PagedView from "../reader/PagedView";
import ScrollView from "../reader/ScrollView";
import { ReaderBottomBar, ReaderTopBar } from "../reader/ReaderToolbar";
import { extractHeadings } from "../reader/headings";
import { loadProgress, saveProgress } from "../reader/progress";
import { countCodeBlocks, defaultMode, loadSettings, saveSettings } from "../reader/settings";
import NotFoundPage from "./NotFoundPage";
import "../styles/reader.css";
import "../styles/print.css";

const isMobile = () => (window.matchMedia ? window.matchMedia("(max-width: 767px)").matches : window.innerWidth < 768);

/** 뷰어: 페이지 넘김 ↔ 스크롤, 보기 설정, 읽던 위치 저장, 인쇄. */
export default function ReaderPage() {
  const { slug } = useParams();
  const { hash } = useLocation();
  const [book, setBook] = useState(null);
  const [status, setStatus] = useState("loading");
  const [settings, setSettings] = useState(loadSettings);
  const [chrome, setChrome] = useState(true);
  const [panel, setPanel] = useState(null);
  const [position, setPosition] = useState({ ratio: 0 });
  const [jump, setJump] = useState(null);
  const startRatio = useRef(loadProgress(slug)?.ratio ?? 0);
  const mobile = useRef(isMobile()).current;

  useEffect(() => {
    let alive = true;
    setStatus("loading");
    postApi.get(slug)
      .then((b) => { if (alive) { setBook(b); setStatus("ok"); } })
      .catch((e) => alive && setStatus(e.status === 404 ? "missing" : "error"));
    return () => { alive = false; };
  }, [slug]);

  const headings = useMemo(() => (book ? extractHeadings(book.bodyMd ?? "") : []), [book]);
  const mode = settings.mode ?? (book ? defaultMode({ isMobile: mobile, codeBlockCount: countCodeBlocks(book.bodyMd) }) : "scroll");

  // 책 소개 목차에서 #제목 으로 들어오면 그 위치로.
  useEffect(() => {
    if (status === "ok" && hash) setJump({ id: decodeURIComponent(hash.slice(1)), n: Date.now() });
  }, [status, hash]);

  const updateSettings = (partial) => setSettings(saveSettings(partial));
  const toggleMode = () => {
    startRatio.current = position.ratio ?? 0;
    updateSettings({ mode: mode === "paged" ? "scroll" : "paged" });
  };

  const onPosition = useCallback((p) => {
    setPosition(p);
    if (!p.user) return;
    // 사용자가 넘기거나 스크롤했을 때만 저장합니다(책을 열기만 해서는 '이어 읽기' 에 오르지 않게).
    saveProgress(slug, p.ratio);
    startRatio.current = p.ratio;
    setChrome(false);
    setPanel(null);
  }, [slug]);

  const toggleChrome = useCallback(() => {
    setChrome((v) => !v);
    setPanel(null);
  }, []);
  const onJump = (id) => { setJump({ id, n: Date.now() }); setPanel(null); };

  if (status === "missing") return <NotFoundPage />;
  if (status !== "ok") {
    return (
      <div className="reader reader-status" data-reader-theme={settings.theme}>
        <p role={status === "error" ? "alert" : undefined}>{status === "error" ? "책을 펼치지 못했습니다." : "책을 펼치는 중…"}</p>
      </div>
    );
  }

  const content = (
    <>
      <header className="reader-chapter">
        <h1>{book.title}</h1>
        {book.authorName && <p>{book.authorName}</p>}
      </header>
      <MarkdownView source={book.bodyMd ?? ""} />
    </>
  );
  // Task 11 이 이 자리에 댓글(CommentSection)을 넣습니다.
  const afterContent = <section className="reader-comments" data-slot="comments" aria-label="댓글" />;
  const View = mode === "paged" ? PagedView : ScrollView;

  return (
    <div className="reader" data-testid="reader" data-mode={mode} data-reader-theme={settings.theme}
      data-chrome={chrome}
      style={{ "--reader-font-size": `${settings.fontSize}px`, "--reader-line-height": settings.lineHeight }}>
      <ReaderTopBar visible={chrome} book={book} mode={mode} panel={panel} setPanel={setPanel}
        onToggleMode={toggleMode} settings={settings} onSettings={updateSettings} headings={headings} onJump={onJump} />
      <View key={mode} initialRatio={startRatio.current} afterContent={afterContent} jump={jump}
        layoutKey={`${settings.fontSize}/${settings.lineHeight}`} onPosition={onPosition} onToggleChrome={toggleChrome}>
        {content}
      </View>
      <ReaderBottomBar visible={chrome} mode={mode} position={position} />
    </div>
  );
}
