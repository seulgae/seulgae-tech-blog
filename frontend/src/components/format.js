/** 2026-12-05T10:00:00+09:00 → 2026년 12월 5일 */
export function formatDate(value) {
  const date = new Date(value);
  return `${date.getFullYear()}년 ${date.getMonth() + 1}월 ${date.getDate()}일`;
}

/** 2026-12-05T10:00:00+09:00 → 2026.12.05 */
export function formatDotDate(value) {
  const date = new Date(value);
  const pad = (n) => String(n).padStart(2, "0");
  return `${date.getFullYear()}.${pad(date.getMonth() + 1)}.${pad(date.getDate())}`;
}
