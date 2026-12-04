import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";

/** 관리자 로그인. 성공하면 ?next 주소(사이트 안 경로만)로 돌아갑니다. */
export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");

  const next = params.get("next");
  const target = next && next.startsWith("/") && !next.startsWith("//") ? next : "/";

  const submit = async (event) => {
    event.preventDefault();
    setError("");
    try {
      await login(username, password);
      navigate(target, { replace: true });
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <form className="login" onSubmit={submit}>
      <h1>로그인</h1>
      <label>계정<input value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" required /></label>
      <label>비밀번호<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" required /></label>
      {error && <p className="write-error" role="alert">{error}</p>}
      <button type="submit" className="pill-button">로그인</button>
    </form>
  );
}
