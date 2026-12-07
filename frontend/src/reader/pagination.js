/** 페이지 넘김 계산. 쪽 번호는 1부터, ratio 는 "이 쪽까지 읽음"(page / count). */
export function pageCount(scrollWidth, pageWidth) {
  if (!(scrollWidth > 0) || !(pageWidth > 0)) return 1;
  return Math.max(1, Math.round(scrollWidth / pageWidth));
}

export function pageForRatio(ratio, count) {
  const r = Math.min(1, Math.max(0, Number(ratio) || 0));
  return Math.min(count, Math.max(1, Math.round(r * count)));
}

export function ratioForPage(page, count) {
  return count > 0 ? Math.min(1, Math.max(0, page / count)) : 0;
}
