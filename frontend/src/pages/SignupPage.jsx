import { useState } from "react";
import { Link } from "react-router-dom";
import { authApi } from "../api/client";
import "../styles/auth.css";
import usePageTitle from "../components/usePageTitle";

const SOURCES = ["지인 추천", "검색", "GitHub", "기타"];

/** 회원 가입 신청 화면. 관리자 승인 전까지는 로그인할 수 없습니다. */
export default function SignupPage() {
  usePageTitle("회원가입");
  const [form, setForm] = useState({ username: "", password: "", passwordConfirm: "", email: "", name: "" });
  const [source, setSource] = useState("");
  const [sourceEtc, setSourceEtc] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [done, setDone] = useState(false);

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));
  const mismatch = form.passwordConfirm !== "" && form.password !== form.passwordConfirm;

  const submit = async (e) => {
    e.preventDefault();
    if (busy) return;
    if (form.password !== form.passwordConfirm) {
      setError("비밀번호가 서로 다릅니다.");
      return;
    }
    setBusy(true);
    setError("");
    const signupSource = source === "기타" ? sourceEtc.trim() || "기타" : source;
    try {
      await authApi.signup({
        username: form.username.trim(), password: form.password,
        email: form.email.trim(), name: form.name.trim(), signupSource,
      });
      setDone(true);
    } catch (err) {
      setError(err?.message || "가입 신청에 실패했습니다. 잠시 후 다시 시도해 주세요.");
    } finally {
      setBusy(false);
    }
  };

  if (done) {
    return (
      <main className="auth">
        <h1 className="auth-title">가입 신청</h1>
        <p className="auth-notice" role="status">가입 신청이 접수되었습니다. 관리자 승인 후 로그인할 수 있습니다.</p>
        <p className="auth-alt"><Link to="/">홈으로</Link></p>
      </main>
    );
  }

  return (
    <main className="auth">
      <h1 className="auth-title">가입</h1>
      <form className="auth-form" onSubmit={submit}>
        <label>아이디
          <input value={form.username} onChange={set("username")} autoComplete="username" autoCapitalize="none"
            aria-describedby="hint-username" minLength={4} maxLength={50} pattern="[a-z0-9_]+" required />
        </label>
        <span className="auth-hint" id="hint-username">영문 소문자, 숫자, _ 4~50자</span>
        <label>비밀번호
          <input type="password" value={form.password} onChange={set("password")} autoComplete="new-password"
            aria-describedby="hint-password" minLength={8} maxLength={72} required />
        </label>
        <span className="auth-hint" id="hint-password">8~72자</span>
        <label>비밀번호 확인
          <input type="password" value={form.passwordConfirm} onChange={set("passwordConfirm")} autoComplete="new-password"
            aria-invalid={mismatch} required />
        </label>
        {mismatch && <span className="auth-hint" style={{ color: "var(--danger)" }}>비밀번호가 서로 다릅니다.</span>}
        <label>이메일
          <input type="email" value={form.email} onChange={set("email")} autoComplete="email" maxLength={254} required />
        </label>
        <label>이름
          <input value={form.name} onChange={set("name")} autoComplete="name" maxLength={50} required />
        </label>
        <label>가입 경로 (선택)
          <select value={source} onChange={(e) => setSource(e.target.value)}>
            <option value="">선택 안 함</option>
            {SOURCES.map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
        </label>
        {source === "기타" && (
          <label>기타 가입 경로
            <input value={sourceEtc} onChange={(e) => setSourceEtc(e.target.value)} maxLength={100} />
          </label>
        )}
        {error && <p className="auth-error" role="alert">{error}</p>}
        <button type="submit" className="auth-submit" disabled={busy}>가입 신청</button>
      </form>
      <p className="auth-alt">이미 계정이 있으신가요? <Link to="/login">로그인</Link></p>
    </main>
  );
}
