import { useEffect, useState } from "react";
import { Navigate, useLocation, useNavigate, useParams } from "react-router-dom";
import { api } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import MarkdownView from "../components/MarkdownView";

const SLUG_PATTERN = /^[a-z0-9]+(-[a-z0-9]+)*$/;
const EMPTY = { slug: "", title: "", summary: "", categoryId: "", tags: "", bodyMd: "" };

/** 글쓰기·수정: 왼쪽 markdown 편집, 오른쪽 미리보기. 관리자만 들어올 수 있습니다. */
export default function WritePage() {
  const { slug } = useParams();
  const editing = Boolean(slug);
  const { user } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [form, setForm] = useState(EMPTY);
  const [groups, setGroups] = useState([]);
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    api.get("/api/categories").then(setGroups).catch(() => setGroups([]));
  }, []);

  useEffect(() => {
    if (!editing) return;
    api.get(`/api/posts/${encodeURIComponent(slug)}`)
      .then((post) => setForm({ ...post, tags: post.tags.join(", ") }))
      .catch(() => setError("글을 불러오지 못했습니다."));
  }, [editing, slug]);

  if (user === undefined) return null;
  if (user === null) return <Navigate to={`/login?next=${encodeURIComponent(location.pathname)}`} replace />;

  const change = (key) => (event) => setForm((current) => ({ ...current, [key]: event.target.value }));

  const submit = async (event) => {
    event.preventDefault();
    setError("");
    if (!SLUG_PATTERN.test(form.slug)) {
      setError("주소는 영소문자·숫자·하이픈만 쓸 수 있습니다. 예: spring-transaction-basics");
      return;
    }
    if (!form.title.trim() || !form.categoryId || !form.bodyMd.trim()) {
      setError("제목, 카테고리, 본문을 입력하세요.");
      return;
    }
    const body = {
      slug: form.slug,
      title: form.title,
      summary: form.summary ?? "",
      categoryId: form.categoryId,
      tags: form.tags.split(",").map((tag) => tag.trim()).filter(Boolean),
      bodyMd: form.bodyMd,
    };
    setSaving(true);
    try {
      const saved = editing
        ? await api.put(`/api/posts/${encodeURIComponent(slug)}`, body)
        : await api.post("/api/posts", body);
      navigate(`/posts/${saved.slug}`);
    } catch (e) {
      setError(e.message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <form className="write" onSubmit={submit}>
      <section className="write-editor">
        <input className="write-title" value={form.title} onChange={change("title")} placeholder="제목을 입력하세요" aria-label="제목" />
        <div className="write-bar" />
        <input value={form.tags} onChange={change("tags")} placeholder="태그를 쉼표로 구분해 입력하세요" aria-label="태그" />
        <div className="write-row">
          <select value={form.categoryId} onChange={change("categoryId")} aria-label="카테고리">
            <option value="">카테고리 선택</option>
            {groups.map((group) => (
              <optgroup key={group.groupId} label={group.groupLabel}>
                {group.subs.map((sub) => <option key={sub.id} value={sub.id}>{sub.label}</option>)}
              </optgroup>
            ))}
          </select>
          <input value={form.slug} onChange={change("slug")} disabled={editing}
            placeholder="주소 (예: spring-transaction-basics)" aria-label="주소" />
        </div>
        <input value={form.summary ?? ""} onChange={change("summary")} placeholder="목록에 보일 요약" aria-label="요약" maxLength={500} />
        <textarea value={form.bodyMd} onChange={change("bodyMd")} placeholder="당신의 이야기를 적어보세요..." aria-label="본문" />
        <footer className="write-footer">
          <button type="button" className="text-button" onClick={() => navigate(-1)}>← 나가기</button>
          {error && <p className="write-error" role="alert">{error}</p>}
          <button type="submit" className="pill-button" disabled={saving}>{editing ? "수정하기" : "출간하기"}</button>
        </footer>
      </section>
      <section className="write-preview" aria-label="미리보기">
        <h1>{form.title}</h1>
        <MarkdownView source={form.bodyMd} />
      </section>
    </form>
  );
}
