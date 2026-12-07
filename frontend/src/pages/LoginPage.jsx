import { useState } from "react";
import { Link, Navigate, useNavigate, useSearchParams } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import "../styles/auth.css";
import usePageTitle from "../components/usePageTitle";

/** 같은 사이트 안의 상대 경로("/..." 이며 "//" 나 "/\" 가 아닌 것)만 허용합니다. 그 밖은 "/" 입니다. */
export function safeNext(raw) {
  if (typeof raw !== "string" || !raw.startsWith("/") || raw.startsWith("//")) return "/";
  // 역슬래시·제어문자(탭·줄바꿈 포함)가 어디에 있든 브라우저가 다르게 해석할 수 있어 거절합니다.
  for (const ch of raw) {
    const code = ch.charCodeAt(0);
    if (ch === "\\" || code < 0x20 || code === 0x7f) return "/";
  }
  return raw;
}

/** 서버 문구가 일반 문구일 때만 상태 코드에 맞는 친절한 문구로 바꿉니다. */
export function loginErrorMessage(err) {
  const generic = !err?.message || /^요청에 실패했습니다/.test(err.message);
  if (err?.status === 401 && generic) return "아이디 또는 비밀번호가 맞지 않습니다.";
  if (err?.status === 429 && generic) return "시도가 너무 많습니다. 잠시 후 다시 시도해 주세요.";
  return err?.message || "로그인하지 못했습니다. 잠시 후 다시 시도해 주세요.";
}

/** 로그인 화면. 성공하면 next 경로(없으면 홈)로 이동합니다. */
export default function LoginPage() {
  usePageTitle("로그인");
  const { me, login } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const next = safeNext(params.get("next"));
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setError("");
    try {
      await login(username.trim(), password);
      navigate(next, { replace: true });
    } catch (err) {
      setError(loginErrorMessage(err));
      setBusy(false);
    }
  };

  if (me) return <Navigate to={next} replace />;

  return (
    <main className="auth">
      <h1 className="auth-title">로그인</h1>
      <form className="auth-form" onSubmit={submit}>
        <label>아이디
          <input value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" autoCapitalize="none" required />
        </label>
        <label>비밀번호
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" required />
        </label>
        {error && <p className="auth-error" role="alert">{error}</p>}
        <button type="submit" className="auth-submit" disabled={busy}>로그인</button>
      </form>
      <p className="auth-alt">계정이 없으신가요? <Link to="/signup">가입하기</Link></p>
    </main>
  );
}
