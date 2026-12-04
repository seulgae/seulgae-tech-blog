import { Link } from "react-router-dom";

export default function NotFoundPage() {
  return (
    <div className="not-found">
      <h1>404</h1>
      <p>찾는 글이나 페이지가 없습니다.</p>
      <Link to="/" className="pill-button">홈으로</Link>
    </div>
  );
}
