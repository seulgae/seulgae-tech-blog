/** 뷰어 설정(모드·글자 크기·줄 간격·배경)을 localStorage 에 둡니다. */
const KEY = "reader.settings";
export const FONT_MIN = 14;
export const FONT_MAX = 24;
export const LINE_MIN = 1.5;
export const LINE_MAX = 2.2;
export const THEMES = ["white", "sepia", "dark"];
const DEFAULTS = { mode: null, fontSize: 17, lineHeight: 1.8, theme: "white" };

const clamp = (v, lo, hi, fallback) => (typeof v === "number" && !Number.isNaN(v) ? Math.min(hi, Math.max(lo, v)) : fallback);

function normalize(raw = {}) {
  return {
    mode: raw.mode === "paged" || raw.mode === "scroll" ? raw.mode : null,
    fontSize: Math.round(clamp(raw.fontSize, FONT_MIN, FONT_MAX, DEFAULTS.fontSize)),
    lineHeight: Math.round(clamp(raw.lineHeight, LINE_MIN, LINE_MAX, DEFAULTS.lineHeight) * 10) / 10,
    theme: THEMES.includes(raw.theme) ? raw.theme : DEFAULTS.theme,
  };
}

export function loadSettings() {
  try {
    return normalize(JSON.parse(localStorage.getItem(KEY) ?? "{}") ?? {});
  } catch {
    return { ...DEFAULTS };
  }
}

export function saveSettings(partial) {
  const next = normalize({ ...loadSettings(), ...partial });
  try {
    localStorage.setItem(KEY, JSON.stringify(next));
  } catch {
    /* 저장 못 해도 이번 화면에서는 적용됩니다. */
  }
  return next;
}

/** 코드 블록이 3개 이상이면 스크롤, 아니면 모바일=페이지, PC=스크롤. */
export function defaultMode({ isMobile, codeBlockCount }) {
  if (codeBlockCount >= 3) return "scroll";
  return isMobile ? "paged" : "scroll";
}

/** 펜스(``` 또는 ~~~) 코드 블록 수. */
export function countCodeBlocks(markdown = "") {
  return Math.floor((markdown.match(/^\s*(```|~~~)/gm) ?? []).length / 2);
}
