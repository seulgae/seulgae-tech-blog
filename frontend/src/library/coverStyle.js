/** 책 표지 색. 같은 (categoryId, slug) 는 늘 같은 색입니다. */
const PALETTES = [
  ["#2f4858", "#e8c07d"], ["#7a2e2e", "#f2d0a4"], ["#33553f", "#e9dcb5"], ["#3b3561", "#e6c9a8"],
  ["#8c5a2b", "#f6e7c8"], ["#1f3b4d", "#c9a96e"], ["#5b3a4a", "#efd9c3"], ["#41523a", "#e3c27a"],
  ["#2b2620", "#d9a86c"], ["#6a4c93", "#f0e2c0"],
];

function hash(text) {
  let h = 2166136261;
  for (let i = 0; i < text.length; i += 1) {
    h ^= text.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

export function coverStyle(categoryId, slug) {
  const [base, accent] = PALETTES[hash(String(categoryId ?? "")) % PALETTES.length];
  const angle = 120 + (hash(String(slug ?? "")) % 60);
  return {
    background: `linear-gradient(${angle}deg, ${base} 0%, ${base} 55%, color-mix(in srgb, ${base} 75%, #000) 100%)`,
    accent,
  };
}
