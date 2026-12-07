import { useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";
import { pageCount, pageForRatio, ratioForPage } from "./pagination";

const SPREAD_MIN = 1024;
const INTERACTIVE = "a, button, input, textarea, select, summary, pre, table, [data-slot]";

/**
 * 페이지 넘김 보기. CSS multi-column 으로 화면 너비 단위로 나누고 translateX 로 넘깁니다.
 * 1024px 이상이면 두 쪽 펼침. 좌/우 30% 탭·스와이프·←/→ 키로 넘기고, 가운데 탭은 메뉴를 토글합니다.
 */
export default function PagedView({ children, afterContent, initialRatio = 0, layoutKey, jump, onPosition, onToggleChrome }) {
  const viewportRef = useRef(null);
  const columnsRef = useRef(null);
  const [box, setBox] = useState({ w: 0, h: 0 });
  const [count, setCount] = useState(1);
  const [page, setPage] = useState(1);
  const ratioRef = useRef(initialRatio);
  const pageRef = useRef(1);
  const pointer = useRef(null);
  const userMove = useRef(false);

  const measureBox = useCallback(() => {
    const el = viewportRef.current;
    if (el) setBox((b) => (b.w === el.clientWidth && b.h === el.clientHeight ? b : { w: el.clientWidth, h: el.clientHeight }));
  }, []);

  useLayoutEffect(() => {
    measureBox();
    window.addEventListener("resize", measureBox);
    return () => window.removeEventListener("resize", measureBox);
  }, [measureBox]);

  // 크기·글꼴이 바뀌면 쪽 수를 다시 세고, 읽던 ratio 위치로 돌아갑니다.
  const recount = useCallback(() => {
    const el = columnsRef.current;
    if (!el || !box.w) return;
    const n = pageCount(el.scrollWidth, box.w);
    setCount(n);
    setPage(pageForRatio(ratioRef.current, n));
  }, [box.w]);

  useLayoutEffect(() => { recount(); }, [recount, box.h, layoutKey]);
  useEffect(() => { pageRef.current = page; }, [page]);

  // 본문 뒤(댓글 등)가 늦게 늘거나 줄면 쪽 수만 다시 세고, 보던 쪽은 그대로 둡니다.
  const recountKeepPage = useCallback(() => {
    const el = columnsRef.current;
    if (!el || !box.w) return;
    const n = pageCount(el.scrollWidth, box.w);
    const kept = Math.min(pageRef.current, n);
    setCount(n);
    setPage(kept);
    ratioRef.current = ratioForPage(kept, n);
  }, [box.w]);

  useEffect(() => {
    const el = columnsRef.current;
    if (!el) return undefined;
    const observers = [];
    if (typeof MutationObserver !== "undefined") {
      const mo = new MutationObserver(recountKeepPage);
      mo.observe(el, { childList: true, subtree: true, characterData: true });
      observers.push(mo);
    }
    if (typeof ResizeObserver !== "undefined") {
      const ro = new ResizeObserver(recountKeepPage);
      const end = el.querySelector(".paged-end");
      if (end) ro.observe(end);
      observers.push(ro);
    }
    return () => observers.forEach((o) => o.disconnect());
  }, [recountKeepPage]);

  useEffect(() => {
    const el = columnsRef.current;
    if (!el) return undefined;
    // 이미지가 늦게 불러와지면 쪽 수가 달라집니다.
    const onLoad = () => recount();
    el.addEventListener("load", onLoad, true);
    document.fonts?.ready?.then(onLoad).catch(() => {});
    return () => el.removeEventListener("load", onLoad, true);
  }, [recount]);

  const go = useCallback((target) => {
    const next = Math.min(count, Math.max(1, target));
    userMove.current = true;
    setPage(next);
    ratioRef.current = ratioForPage(next, count);
  }, [count]);

  useEffect(() => {
    if (!box.w) return;
    onPosition?.({ page, count, ratio: ratioForPage(page, count), user: userMove.current });
    userMove.current = false;
  }, [page, count, box.w]); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    const onKey = (e) => {
      if (e.target.closest?.("input, textarea, select, [contenteditable]")) return;
      if (e.target.closest?.("button, a, summary") && [" ", "Home", "End"].includes(e.key)) return;
      if (["ArrowRight", "PageDown"].includes(e.key) || (e.key === " " && !e.shiftKey)) { e.preventDefault(); go(page + 1); }
      else if (["ArrowLeft", "PageUp"].includes(e.key) || (e.key === " " && e.shiftKey)) { e.preventDefault(); go(page - 1); }
      else if (e.key === "Home") go(1);
      else if (e.key === "End") go(count);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [go, page, count]);

  // 목차에서 제목을 고르면 그 제목이 있는 쪽으로.
  useEffect(() => {
    if (!jump?.id || !box.w) return;
    const target = document.getElementById(jump.id);
    const cols = columnsRef.current;
    if (!target || !cols) return;
    const left = target.getBoundingClientRect().left - cols.getBoundingClientRect().left;
    go(Math.floor(left / box.w) + 1);
  }, [jump]); // eslint-disable-line react-hooks/exhaustive-deps

  const onPointerDown = (e) => {
    // 마우스 끌기, 코드·표·댓글 안에서 시작한 끌기는 넘김이 아닙니다.
    pointer.current = e.pointerType === "mouse" || e.target.closest?.(INTERACTIVE) ? null : { x: e.clientX, y: e.clientY };
  };
  const onPointerUp = (e) => {
    const start = pointer.current;
    pointer.current = null;
    if (!start || window.getSelection?.()?.toString()) return;
    const dx = e.clientX - start.x;
    if (Math.abs(dx) > 50 && Math.abs(dx) > Math.abs(e.clientY - start.y)) go(page + (dx < 0 ? 1 : -1));
  };
  const onClick = (e) => {
    if (e.target.closest(INTERACTIVE) || window.getSelection?.()?.toString()) return;
    const rect = viewportRef.current.getBoundingClientRect();
    if (!rect.width) return;
    const x = (e.clientX - rect.left) / rect.width;
    if (x < 0.3) go(page - 1);
    else if (x > 0.7) go(page + 1);
    else onToggleChrome?.();
  };

  const spread = box.w >= SPREAD_MIN;
  const margin = box.w < 600 ? 24 : 56;
  const colWidth = spread ? (box.w - 4 * margin) / 2 : box.w - 2 * margin;
  const padY = box.w < 600 ? 56 : 72;
  const pageHeight = Math.max(0, box.h - 2 * padY);

  return (
    <div className="paged-viewport" ref={viewportRef} data-spread={spread || undefined}
      onClick={onClick} onPointerDown={onPointerDown} onPointerUp={onPointerUp}>
      <div className="paged-columns reader-content" ref={columnsRef} data-testid="paged-columns"
        style={{
          "--page-height": `${pageHeight}px`,
          width: box.w ? `${box.w - 2 * margin}px` : undefined,
          height: pageHeight ? `${pageHeight}px` : undefined,
          margin: `${padY}px ${margin}px`,
          columnWidth: box.w ? `${colWidth}px` : undefined,
          columnGap: `${2 * margin}px`,
          transform: `translateX(-${(page - 1) * box.w}px)`,
        }}>
        {children}
        <div className="paged-end">{afterContent}</div>
      </div>
      {spread && <div className="paged-gutter" aria-hidden="true" />}
    </div>
  );
}
