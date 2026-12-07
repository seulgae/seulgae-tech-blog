import { useCallback, useState } from "react";

/** 라이트·다크 테마. <html data-theme> 와 localStorage("theme") 에 저장합니다. */
export default function useTheme() {
  const [theme, setTheme] = useState(() => document.documentElement.dataset.theme === "dark" ? "dark" : "light");
  const toggle = useCallback(() => {
    setTheme((prev) => {
      const next = prev === "dark" ? "light" : "dark";
      if (next === "dark") document.documentElement.dataset.theme = "dark";
      else delete document.documentElement.dataset.theme;
      try { localStorage.setItem("theme", next); } catch { /* 저장 못 해도 화면은 바뀐다 */ }
      return next;
    });
  }, []);
  return { theme, toggle };
}
