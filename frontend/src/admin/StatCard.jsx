import { Link } from "react-router-dom";

/** 대시보드 상단 지표 카드. to 가 있으면 눌러서 이동합니다. */
export default function StatCard({ label, value, to, hint }) {
  const body = (
    <>
      <span className="stat-label">{label}</span>
      <strong className="stat-value">{value}</strong>
      {hint && <span className="stat-hint">{hint}</span>}
    </>
  );
  return to
    ? <Link to={to} className="stat-card stat-link">{body}</Link>
    : <div className="stat-card">{body}</div>;
}
