import { useCallback, useEffect, useRef, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { adminApi } from "../../api/client";
import "../../styles/admin.css";
import usePageTitle from "../../components/usePageTitle";

const TABS = [
  ["PENDING", "승인 대기"], ["ACTIVE", "활동 중"], ["SUSPENDED", "정지"], ["REJECTED", "거절"],
];
const GRADES = [[1, "일반"], [2, "운영자"], [3, "관리자"]];
const fmt = (iso) => (iso ? iso.slice(0, 10) : "-");

/** 회원 관리: 상태 탭, 승인/거절/정지/해제, 등급 변경. */
export default function MembersPage() {
  usePageTitle("회원 관리");
  const [params, setParams] = useSearchParams();
  const requested = params.get("status");
  const status = TABS.some(([k]) => k === requested) ? requested : "PENDING";
  const [members, setMembers] = useState(null);
  const [error, setError] = useState("");

  const latest = useRef(0);
  // 가장 나중에 보낸 요청의 응답만 화면에 반영합니다(탭을 빨리 바꿀 때 이전 응답이 덮어쓰는 것을 막습니다).
  const load = useCallback(() => {
    const ticket = ++latest.current;
    return adminApi.members(status)
      .then((m) => { if (ticket === latest.current) { setMembers(m); setError(""); } })
      .catch((e) => { if (ticket === latest.current) setError(e.message); });
  }, [status]);
  useEffect(() => {
    setMembers(null);
    setError("");
    load();
    return () => { latest.current += 1; };
  }, [load]);

  const run = async (action) => {
    setError("");
    try { await action(); await load(); } catch (e) { setError(e.message); }
  };

  const actions = (m) => {
    const set = (label, next) => (
      <button key={next} type="button" onClick={() => run(() => adminApi.setMemberStatus(m.id, next))}>{label}</button>
    );
    switch (m.status) {
      case "PENDING": return [set("승인", "ACTIVE"), set("거절", "REJECTED")];
      case "ACTIVE": return [set("정지", "SUSPENDED")];
      case "SUSPENDED": return [set("해제", "ACTIVE")];
      default: return [set("승인", "ACTIVE")];
    }
  };

  return (
    <div className="admin-page">
      <h1>회원 관리</h1>
      <div className="admin-tabs" role="tablist">
        {TABS.map(([key, label]) => (
          <button key={key} role="tab" type="button" aria-selected={key === status}
            className={key === status ? "on" : ""} onClick={() => setParams({ status: key })}>{label}</button>
        ))}
      </div>
      {error && <p role="alert" className="admin-error">{error}</p>}
      {!members ? <p className="admin-empty">불러오는 중…</p> : members.length === 0 ? <p className="admin-empty">해당 회원이 없습니다.</p> : (
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead><tr><th>이름</th><th>아이디</th><th>이메일</th><th>가입 경로</th><th>신청일</th><th>등급</th><th>관리</th></tr></thead>
            <tbody>
              {members.map((m) => (
                <tr key={m.id}>
                  <td>{m.name}</td><td>{m.username}</td><td>{m.email}</td><td>{m.signupSource ?? "-"}</td><td>{fmt(m.createdAt)}</td>
                  <td>
                    <select aria-label={`${m.name} 등급`} value={m.grade}
                      onChange={(e) => run(() => adminApi.setMemberGrade(m.id, Number(e.target.value)))}>
                      {GRADES.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
                    </select>
                  </td>
                  <td className="admin-actions">{actions(m)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
