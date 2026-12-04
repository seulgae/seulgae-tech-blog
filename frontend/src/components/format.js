/** 2026-12-05T10:00:00+09:00 → 2026년 12월 5일 */
export function formatDate(value) {
  const date = new Date(value);
  return `${date.getFullYear()}년 ${date.getMonth() + 1}월 ${date.getDate()}일`;
}
