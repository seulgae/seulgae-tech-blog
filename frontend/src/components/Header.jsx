import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { useTheme } from "./useTheme";

/** 상단 바: 로고, 테마 전환, 관리자 메뉴. */
export default function Header() {
  const { user, logout } = useAuth();
  const [theme, toggleTheme] = useTheme();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate("/");
  };

  return (
    <header className="site-header">
      <div className="site-header-inner">
        <Link to="/" className="logo">seulgae<span>.log</span></Link>
        <nav className="header-actions">
          <button type="button" className="icon-button" onClick={toggleTheme}
            aria-label={theme === "dark" ? "밝은 테마로 바꾸기" : "어두운 테마로 바꾸기"}>
            {theme === "dark" ? "☀" : "☾"}
          </button>
          {user ? (
            <>
              <Link to="/write" className="pill-button">새 글 작성</Link>
              <button type="button" className="text-button" onClick={handleLogout}>로그아웃</button>
            </>
          ) : user === null ? (
            <Link to="/login" className="text-button">로그인</Link>
          ) : null}
        </nav>
      </div>
    </header>
  );
}
