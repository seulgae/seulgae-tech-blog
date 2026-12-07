import { useEffect, useLayoutEffect, useRef, useState } from "react";
import { useLocation, useNavigate, useParams } from "react-router-dom";
import { postApi } from "../api/client";
import EditorToolbar from "../editor/EditorToolbar";
import { DOCUMENT_TEMPLATES } from "../editor/documentTemplates";
import { insertSnippet } from "../editor/insert";
import MarkdownView from "../components/MarkdownView";
import "../styles/write.css";
import usePageTitle from "../components/usePageTitle";
import ReviewPromptButton from "../components/ReviewPromptButton";

export const SLUG_PATTERN = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;

/** 쉼표로 나눈 태그 입력을 정리합니다(공백 제거, 중복 제거). */
export function parseTags(input) {
  return [...new Set(input.split(",").map((t) => t.trim()).filter(Boolean))];
}

/** 입력 오류 문구. 문제가 없으면 null. */
export function validate({ slug, title, summary, categoryId, tags, bodyMd }) {
  if (!SLUG_PATTERN.test(slug)) return "주소(slug)는 영문 소문자·숫자와 하이픈(-)만 쓸 수 있습니다.";
  if (!title.trim()) return "제목을 입력해 주세요.";
  if (title.length > 200) return "제목은 200자 이하여야 합니다.";
  if (summary.length > 500) return "요약은 500자 이하여야 합니다.";
  if (!categoryId) return "카테고리를 골라 주세요.";
  if (tags.length > 20) return "태그는 20개까지 달 수 있습니다.";
  if (tags.some((t) => t.length > 40)) return "태그는 하나당 40자 이하여야 합니다.";
  if (!bodyMd.trim()) return "본문을 입력해 주세요.";
  return null;
}

/** 글쓰기(/write)와 수정(/write/:slug). 왼쪽 편집, 오른쪽 미리보기(모바일은 탭 전환). */
export default function WritePage() {
  const { slug: editSlug } = useParams();
  usePageTitle(editSlug ? "글 수정" : "새 글 쓰기");
  const editing = Boolean(editSlug);
  const navigate = useNavigate();
  const location = useLocation();

  const [slug, setSlug] = useState(editSlug ?? "");
  const [title, setTitle] = useState("");
  const [summary, setSummary] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [tagsText, setTagsText] = useState("");
  const [bodyMd, setBodyMd] = useState("");
  const [groups, setGroups] = useState([]);
  const [tab, setTab] = useState("edit");
  const [loading, setLoading] = useState(editing);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);
  const [loadFailed, setLoadFailed] = useState(false);
  const [saved, setSaved] = useState(null); // 마지막으로 불러오거나 저장한 내용(변경 여부 비교용)
  const bodyRef = useRef(null);
  const pendingCursor = useRef(null);

  useEffect(() => {
    let alive = true;
    postApi.categories()
      .then((g) => alive && setGroups(g ?? []))
      .catch(() => alive && setError("카테고리를 불러오지 못했습니다."));
    return () => { alive = false; };
  }, []);

  useEffect(() => {
    if (!editing) return undefined;
    let alive = true;
    setLoading(true);
    postApi.get(editSlug)
      .then((p) => {
        if (!alive) return;
        setSlug(p.slug);
        setTitle(p.title ?? "");
        setSummary(p.summary ?? "");
        setCategoryId(p.categoryId ?? "");
        setTagsText((p.tags ?? []).join(", "));
        setBodyMd(p.bodyMd ?? "");
        setSaved(JSON.stringify([p.slug, p.title ?? "", p.summary ?? "", p.categoryId ?? "", (p.tags ?? []).join(", "), p.bodyMd ?? ""]));
        setLoading(false);
      })
      .catch((e) => { if (alive) { setError(e.message); setLoadFailed(true); setLoading(false); } });
    return () => { alive = false; };
  }, [editing, editSlug]);

  const current = JSON.stringify([slug, title, summary, categoryId, tagsText, bodyMd]);
  const dirty = !loading && !loadFailed && current !== (saved ?? JSON.stringify(["", "", "", "", "", ""]));

  // 저장하지 않은 내용이 있으면 탭을 닫거나 새로고침할 때 한 번 물어봅니다.
  useEffect(() => {
    if (!dirty) return undefined;
    const warn = (e) => { e.preventDefault(); e.returnValue = ""; };
    window.addEventListener("beforeunload", warn);
    return () => window.removeEventListener("beforeunload", warn);
  }, [dirty]);

  const cancel = () => {
    if (dirty && !window.confirm("저장하지 않은 내용이 사라집니다. 나갈까요?")) return;
    if (location.key !== "default") navigate(-1);
    else navigate(editing ? `/posts/${encodeURIComponent(editSlug)}` : "/");
  };

  // 조각을 넣은 뒤 커서를 맞춥니다.
  useLayoutEffect(() => {
    if (pendingCursor.current !== null && bodyRef.current) {
      const pos = pendingCursor.current;
      pendingCursor.current = null;
      bodyRef.current.focus();
      bodyRef.current.setSelectionRange(pos, pos);
    }
  }, [bodyMd]);

  const insert = (snippet, options) => {
    const el = bodyRef.current;
    const r = insertSnippet(bodyMd, el?.selectionStart ?? bodyMd.length, el?.selectionEnd ?? bodyMd.length, snippet, options);
    pendingCursor.current = r.cursor;
    setBodyMd(r.text);
  };

  const save = async (event) => {
    event.preventDefault();
    const payload = { slug, title: title.trim(), summary: summary.trim(), categoryId, tags: parseTags(tagsText), bodyMd };
    const problem = validate(payload);
    if (problem) { setError(problem); return; }
    setSaving(true);
    setError(null);
    try {
      const result = editing ? await postApi.update(editSlug, payload) : await postApi.create(payload);
      setSaved(current); // 저장했으니 더 이상 변경 없음으로 봅니다.
      navigate(`/posts/${encodeURIComponent(result?.slug ?? slug)}`);
    } catch (e) {
      setError(e.message);
      setSaving(false);
    }
  };

  if (loading) return <p className="state-box">글을 불러오는 중…</p>;
  if (loadFailed) return <p className="state-box" role="alert">{error}</p>;

  return (
    <form className="write" onSubmit={save} noValidate>
      <h1 className="write-heading">{editing ? "글 수정" : "글쓰기"}</h1>

      <div className="write-meta">
        <label>주소(slug)
          <input value={slug} onChange={(e) => setSlug(e.target.value)} disabled={editing}
            placeholder="my-first-post" autoComplete="off" />
        </label>
        <label>제목
          <input value={title} onChange={(e) => setTitle(e.target.value)} maxLength={200} />
        </label>
        <label className="write-wide">요약
          <textarea value={summary} onChange={(e) => setSummary(e.target.value)} maxLength={500} rows={2} />
        </label>
        <label>카테고리
          <select value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
            <option value="">선택</option>
            {groups.map((g) => (
              <optgroup key={g.groupId} label={g.groupLabel}>
                {g.subs.map((s) => <option key={s.id} value={s.id}>{s.label}</option>)}
              </optgroup>
            ))}
          </select>
        </label>
        <label>태그(쉼표로 구분)
          <input value={tagsText} onChange={(e) => setTagsText(e.target.value)} placeholder="Java, JPA" />
        </label>
      </div>

      <div className="write-tabs" role="tablist" aria-label="편집 화면">
        <button type="button" role="tab" aria-selected={tab === "edit"} onClick={() => setTab("edit")}>편집</button>
        <button type="button" role="tab" aria-selected={tab === "preview"} onClick={() => setTab("preview")}>미리보기</button>
      </div>

      <div className="write-panes">
        <section className={`write-pane${tab === "edit" ? "" : " is-hidden-mobile"}`} aria-label="편집">
          <EditorToolbar onInsert={insert} />
          {bodyMd.trim() === "" && (
            <label className="write-template">문서 틀
              <select value="" onChange={(e) => {
                const t = DOCUMENT_TEMPLATES.find((x) => x.id === e.target.value);
                if (t) setBodyMd(t.body);
              }}>
                <option value="">틀 선택…</option>
                {DOCUMENT_TEMPLATES.map((t) => <option key={t.id} value={t.id}>{t.label}</option>)}
              </select>
            </label>
          )}
          <textarea ref={bodyRef} className="write-body" aria-label="본문" value={bodyMd}
            onChange={(e) => setBodyMd(e.target.value)} spellCheck={false} />
        </section>
        <section className={`write-pane write-preview${tab === "preview" ? "" : " is-hidden-mobile"}`} aria-label="미리보기">
          <MarkdownView source={bodyMd} />
        </section>
      </div>

      {error && <p className="write-error" role="alert">{error}</p>}
      <div className="write-actions">
        <button type="submit" className="pill-button" disabled={saving}>{saving ? "저장 중…" : "저장"}</button>
        <button type="button" className="pill-button" onClick={cancel}>취소</button>
        <ReviewPromptButton post={{ title, summary, bodyMd, tags: parseTags(tagsText) }} />
      </div>
    </form>
  );
}
