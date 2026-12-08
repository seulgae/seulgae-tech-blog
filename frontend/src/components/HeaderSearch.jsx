import { useEffect, useState } from "react";
import { useLocation, useNavigate, useSearchParams } from "react-router-dom";

/** 헤더 오른쪽 검색: 밑줄 입력칸 + 돋보기. 검색하면 홈(/?q=)으로 이동합니다. */
export default function HeaderSearch() {
  const [params] = useSearchParams();
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const q = pathname === "/" ? params.get("q") ?? "" : "";
  const [draft, setDraft] = useState(q);

  useEffect(() => { setDraft(q); }, [q]);

  const submit = (e) => {
    e.preventDefault();
    const value = draft.trim();
    navigate(value ? `/?q=${encodeURIComponent(value)}` : "/");
  };

  return (
    <form className="header-search" role="search" onSubmit={submit}>
      <input type="search" aria-label="글 검색" placeholder="Search..." value={draft} onChange={(e) => setDraft(e.target.value)} />
      <button type="submit" aria-label="검색">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" aria-hidden="true">
          <circle cx="11" cy="11" r="7" /><path d="m20 20-3.5-3.5" />
        </svg>
      </button>
    </form>
  );
}
