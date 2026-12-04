import { useCallback, useState } from "react";

/** 라이트·다크 테마. html[data-theme] 와 localStorage 에 저장합니다. */
export function useTheme() {
  const [theme, setTheme] = useState(() => document.documentElement.dataset.theme || "light");
  const toggle = useCallback(() => {
    setTheme((current) => {
      const next = current === "dark" ? "light" : "dark";
      document.documentElement.dataset.theme = next;
      try { localStorage.setItem("theme", next); } catch { /* 저장 실패는 무시 */ }
      return next;
    });
  }, []);
  return [theme, toggle];
}
