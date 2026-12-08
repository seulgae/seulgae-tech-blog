import { useEffect, useState } from "react";
import { Link, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import useTheme from "../components/useTheme";
import HeaderSearch from "../components/HeaderSearch";

/** 블로그 공통 틀: 상단 고정 헤더 + 본문. 메뉴는 등급에 따라 달라집니다(글쓰기 2 이상, 관리자 3). */
export default function SiteShell() {
  const { me, loading, logout } = useAuth();
  const { theme, toggle } = useTheme();
  const navigate = useNavigate();
  const [scrolled, setScrolled] = useState(false);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 8);
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  return (
    <>
      <header className="site-header" data-scrolled={scrolled || undefined}>
        <div className="site-header-inner">
          <Link to="/" className="brand" aria-label="seulgae.log 홈">
            <span className="brand-sig" aria-hidden="true">seulgae<span className="brand-br">(</span><i>blog</i><span className="brand-br">);</span></span>
          </Link>
          <nav className="site-nav" aria-label="주 메뉴">
            {me && me.grade >= 2 && <Link to="/write">글쓰기</Link>}
            {me && me.grade >= 3 && <Link to="/admin">관리자</Link>}
          </nav>
          <HeaderSearch />
          <div className="site-actions">
            <button type="button" className="text-btn" onClick={toggle}
              aria-label={theme === "dark" ? "밝은 테마로" : "어두운 테마로"} title={theme === "dark" ? "밝은 테마" : "어두운 테마"}>
              {theme === "dark" ? "Light" : "Dark"}
            </button>
            {!loading && me && (
              <>
                <span className="site-user">{me.name}</span>
                <button type="button" className="btn btn-ghost btn-sm" onClick={async () => { await logout(); navigate("/"); }}>로그아웃</button>
              </>
            )}
            {!loading && !me && (
              <>
                <Link to="/login" className="btn btn-ghost btn-sm">로그인</Link>
                <Link to="/signup" className="btn btn-solid btn-sm">가입</Link>
              </>
            )}
          </div>
        </div>
      </header>
      <main className="site-main"><Outlet /></main>
      <footer className="site-footer">
        <p className="mono">© {new Date().getFullYear()} seulgae. All rights reserved.</p>
        <p>이 블로그의 모든 글, 이미지, 디자인의 저작권은 seulgae 에게 있으며 무단 복제·배포를 금합니다.</p>
      </footer>
    </>
  );
}
