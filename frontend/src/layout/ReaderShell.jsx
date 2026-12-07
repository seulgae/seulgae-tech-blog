import { Link, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";

/** 서재(독자) 화면 공통 틀: 상단 메뉴 + 본문. 메뉴는 등급에 따라 달라집니다. */
export default function ReaderShell() {
  const { me, loading, logout } = useAuth();
  const navigate = useNavigate();
  return (
    <>
      <header className="shell-header">
        <Link to="/" className="brand">seulgae.log</Link>
        <nav aria-label="주 메뉴">
          <Link to="/">서재</Link>
          {me && me.grade >= 2 && <Link to="/write">글쓰기</Link>}
          {me && me.grade >= 3 && <Link to="/admin">관리자</Link>}
        </nav>
        <div className="shell-user">
          {!loading && me && (
            <>
              <span>{me.name}</span>
              <button type="button" className="pill-button" onClick={async () => { await logout(); navigate("/"); }}>로그아웃</button>
            </>
          )}
          {!loading && !me && (
            <>
              <Link to="/login">로그인</Link>
              <Link to="/signup" className="pill-button">가입</Link>
            </>
          )}
        </div>
      </header>
      <main className="shell-main"><Outlet /></main>
    </>
  );
}
