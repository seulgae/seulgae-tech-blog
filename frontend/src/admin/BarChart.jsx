/** 라벨별 개수를 가로 막대로 그립니다. 한 색, 값은 글자로 표시하고 표 대체 텍스트를 함께 둡니다. */
export default function BarChart({ data, title }) {
  const rows = data.filter((d) => d.count >= 0);
  const max = Math.max(1, ...rows.map((d) => d.count));
  const rowH = 28, labelW = 120, barMax = 360, valueW = 40;
  const height = Math.max(rows.length, 1) * rowH;
  return (
    <figure className="bar-chart">
      {title && <figcaption>{title}</figcaption>}
      {rows.length === 0 ? <p className="admin-empty">데이터가 없습니다.</p> : (
        <svg role="img" aria-label={title} viewBox={`0 0 ${labelW + barMax + valueW} ${height}`} width="100%">
          {rows.map((d, i) => {
            const w = Math.max(d.count > 0 ? 2 : 0, (d.count / max) * barMax);
            const y = i * rowH;
            return (
              <g key={d.id ?? d.label}>
                <title>{`${d.label}: ${d.count}`}</title>
                <text x={labelW - 8} y={y + 18} textAnchor="end" className="bar-label">{d.label}</text>
                <path d={`M${labelW},${y + 5} h${Math.max(w - 4, 0)} a4,4 0 0 1 4,4 v6 a4,4 0 0 1 -4,4 h-${Math.max(w - 4, 0)} z`} className="bar-mark" />
                <text x={labelW + w + 6} y={y + 18} className="bar-value">{d.count}</text>
              </g>
            );
          })}
        </svg>
      )}
    </figure>
  );
}
