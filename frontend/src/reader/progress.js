/** 책별 읽기 진행률을 브라우저(localStorage)에 남깁니다. ratio 는 0~1. */
const PREFIX = "reader.progress.";

export function loadProgress(slug) {
  try {
    const raw = localStorage.getItem(PREFIX + slug);
    if (!raw) return null;
    const value = JSON.parse(raw);
    if (typeof value?.ratio !== "number" || Number.isNaN(value.ratio)) return null;
    return { ...value, ratio: Math.min(1, Math.max(0, value.ratio)) };
  } catch {
    return null;
  }
}

export function saveProgress(slug, ratio) {
  const clamped = Math.min(1, Math.max(0, Number(ratio) || 0));
  try {
    localStorage.setItem(PREFIX + slug, JSON.stringify({ ratio: clamped, updatedAt: new Date().toISOString() }));
  } catch {
    /* 저장 공간이 막혀 있으면 진행률 없이 읽습니다. */
  }
}

/** 다 읽지 않은(0<r<1) 책을 최근 읽은 순서로. */
export function listInProgress() {
  const list = [];
  try {
  for (let i = 0; i < localStorage.length; i += 1) {
    const key = localStorage.key(i);
    if (!key?.startsWith(PREFIX)) continue;
    const slug = key.slice(PREFIX.length);
    const p = loadProgress(slug);
    if (p && p.ratio > 0 && p.ratio < 1) list.push({ slug, ratio: p.ratio, updatedAt: p.updatedAt });
  }
  } catch {
    return [];
  }
  list.sort((a, b) => String(b.updatedAt).localeCompare(String(a.updatedAt)));
  return list.map(({ slug, ratio }) => ({ slug, ratio }));
}

/** 0.37 → 37 */
export const percent = (ratio) => Math.round(ratio * 100);
