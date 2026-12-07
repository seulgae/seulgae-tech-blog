import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "./AuthContext";

/** 비로그인은 로그인 화면으로, 등급이 모자라면 권한 없음 화면을 보여 줍니다. */
export default function RequireGrade({ min, children }) {
  const { me, loading } = useAuth();
  const { pathname, search } = useLocation();
  if (loading) return <div className="state-box">확인 중…</div>;
  if (!me) return <Navigate to={`/login?next=${encodeURIComponent(pathname + search)}`} replace />;
  if (me.grade < min) {
    return (
      <div className="state-box" role="alert">
        <h1>권한이 없습니다</h1>
        <p>이 화면을 볼 수 있는 등급이 아닙니다.</p>
      </div>
    );
  }
  return children;
}
