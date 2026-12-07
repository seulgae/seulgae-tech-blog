import { useEffect, useLayoutEffect, useRef } from "react";

const INTERACTIVE = "a, button, input, textarea, select, summary, pre, table, [data-slot]";

const scrollRatio = () => {
  const max = document.documentElement.scrollHeight - window.innerHeight;
  return max > 0 ? Math.min(1, Math.max(0, window.scrollY / max)) : 0;
};

/** 스크롤 보기. 한 줄 단으로 길게 읽고, 위치를 ratio 로 알립니다. 본문 가운데 탭은 메뉴를 토글합니다. */
export default function ScrollView({ children, afterContent, initialRatio = 0, jump, onPosition, onToggleChrome }) {
  const ref = useRef(null);

  useLayoutEffect(() => {
    const max = document.documentElement.scrollHeight - window.innerHeight;
    if (initialRatio > 0 && max > 0) window.scrollTo(0, initialRatio * max);
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    let frame = 0;
    const onScroll = () => {
      cancelAnimationFrame(frame);
      frame = requestAnimationFrame(() => onPosition?.({ ratio: scrollRatio(), user: true }));
    };
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => { cancelAnimationFrame(frame); window.removeEventListener("scroll", onScroll); };
  }, [onPosition]);

  useEffect(() => {
    if (jump?.id) document.getElementById(jump.id)?.scrollIntoView?.({ block: "start" });
  }, [jump]);

  const onClick = (e) => {
    if (e.target.closest(INTERACTIVE) || window.getSelection?.()?.toString()) return;
    const x = e.clientX / window.innerWidth;
    if (x >= 0.3 && x <= 0.7) onToggleChrome?.();
  };

  return (
    <div className="scroll-view" onClick={onClick}>
      <div className="scroll-page reader-content" ref={ref}>{children}</div>
      <div className="scroll-end">{afterContent}</div>
    </div>
  );
}
