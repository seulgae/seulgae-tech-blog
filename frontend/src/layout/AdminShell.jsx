import { Link, NavLink, Outlet } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";

/** 관리자 전용 틀: 블로그와 같은 블루 톤의 대시보드. */
export default function AdminShell() {
  const { me } = useAuth();
  return (
    <div className="admin-shell">
      <header className="shell-header">
        <Link to="/admin" className="brand">관리자</Link>
        <span style={{ flex: 1 }} />
        <div className="shell-user">
          <span>{me?.name}</span>
          <Link to="/">블로그로</Link>
        </div>
      </header>
      <div className="admin-body">
        <aside className="admin-side">
          <NavLink to="/admin" end>대시보드</NavLink>
          <NavLink to="/admin/members">회원</NavLink>
          <NavLink to="/admin/posts">글</NavLink>
          <NavLink to="/admin/comments">댓글</NavLink>
        </aside>
        <section className="admin-content"><Outlet /></section>
      </div>
    </div>
  );
}
