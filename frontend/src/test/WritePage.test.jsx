import { beforeEach, describe, expect, it, vi } from "vitest";
import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { renderAt } from "./render";
import { categories, mockApi, summary } from "./server";

const me = { id: 1, username: "u", name: "슬개", grade: 2 };

describe("WritePage", () => {
  beforeEach(() => localStorage.clear());

  it("template only offered on empty body", async () => {
    mockApi({ "GET /api/auth/me": me, "GET /api/categories": categories });
    renderAt("/write");
    const select = await screen.findByLabelText("문서 틀");
    await userEvent.selectOptions(select, "troubleshooting");
    expect(screen.getByLabelText("본문")).toHaveValue("## 문제\n\n\n## 원인\n\n\n## 해결\n\n\n## 배운 점\n\n");
    expect(screen.queryByLabelText("문서 틀")).toBeNull();
  });

  it("slug disabled when editing", async () => {
    mockApi({
      "GET /api/auth/me": me, "GET /api/categories": categories,
      "GET /api/posts/a": { ...summary("a"), bodyMd: "본문" },
    });
    renderAt("/write/a");
    const slug = await screen.findByLabelText("주소(slug)");
    await waitFor(() => expect(screen.getByLabelText("제목")).toHaveValue("제목 a"));
    expect(slug).toBeDisabled();
    expect(slug).toHaveValue("a");
    expect(screen.queryByLabelText("문서 틀")).toBeNull();
  });

  it("save posts payload and navigates", async () => {
    const calls = mockApi({
      "GET /api/auth/me": me, "GET /api/categories": categories,
      "GET /api/csrf": {}, "GET /api/auth/csrf": {},
      "POST /api/posts": (req) => ({ status: 201, body: { ...summary(req.body.slug), bodyMd: req.body.bodyMd } }),
      "GET /api/posts/new-post": { ...summary("new-post", { title: "새 글" }), bodyMd: "x", canEdit: true, prev: null, next: null },
    });
    renderAt("/write");
    await userEvent.type(await screen.findByLabelText("주소(slug)"), "new-post");
    await userEvent.type(screen.getByLabelText("제목"), "새 글");
    await userEvent.type(screen.getByLabelText("요약"), "짧게");
    await userEvent.selectOptions(screen.getByLabelText("카테고리"), "java");
    await userEvent.type(screen.getByLabelText(/태그/), "Java, JPA, Java");
    await userEvent.type(screen.getByLabelText("본문"), "안녕");
    await userEvent.click(screen.getByRole("button", { name: "저장" }));
    await screen.findByRole("heading", { level: 1, name: "새 글" });
    const post = calls.find((c) => c.method === "POST" && c.path === "/api/posts");
    expect(post.body).toEqual({
      slug: "new-post", title: "새 글", summary: "짧게", categoryId: "java", tags: ["Java", "JPA"], bodyMd: "안녕",
    });
  });

  it("rejects invalid slug without calling the API", async () => {
    const calls = mockApi({ "GET /api/auth/me": me, "GET /api/categories": categories });
    renderAt("/write");
    await userEvent.type(await screen.findByLabelText("주소(slug)"), "Bad Slug");
    await userEvent.click(screen.getByRole("button", { name: "저장" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("slug");
    expect(calls.some((c) => c.method === "POST" && c.path === "/api/posts")).toBe(false);
  });

  it("toolbar inserts a snippet and preview shows callout", async () => {
    mockApi({ "GET /api/auth/me": me, "GET /api/categories": categories });
    renderAt("/write");
    await userEvent.click(await screen.findByRole("button", { name: "참고" }));
    expect(screen.getByLabelText("본문")).toHaveValue("> [!NOTE]\n> ");
    await userEvent.type(screen.getByLabelText("본문"), "메모");
    expect(document.querySelector(".write-preview aside.callout-note")).toHaveTextContent("메모");
  });

  it("shows server message when save is forbidden", async () => {
    mockApi({
      "GET /api/auth/me": me, "GET /api/categories": categories, "GET /api/auth/csrf": {},
      "GET /api/posts/a": { ...summary("a"), bodyMd: "본문" },
      "PUT /api/posts/a": () => ({ status: 403, body: { message: "남의 글입니다." } }),
    });
    renderAt("/write/a");
    await waitFor(() => expect(screen.getByLabelText("제목")).toHaveValue("제목 a"));
    await userEvent.click(screen.getByRole("button", { name: "저장" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("남의 글입니다.");
  });

  it("shows server message on 400 and stays on the page", async () => {
    mockApi({
      "GET /api/auth/me": me, "GET /api/categories": categories, "GET /api/auth/csrf": {},
      "POST /api/posts": () => ({ status: 400, body: { message: "이미 있는 slug 입니다." } }),
    });
    renderAt("/write");
    await userEvent.type(await screen.findByLabelText("주소(slug)"), "dup");
    await userEvent.type(screen.getByLabelText("제목"), "t");
    await userEvent.selectOptions(screen.getByLabelText("카테고리"), "java");
    await userEvent.type(screen.getByLabelText("본문"), "x");
    await userEvent.click(screen.getByRole("button", { name: "저장" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("이미 있는 slug 입니다.");
    expect(screen.getByRole("button", { name: "저장" })).toBeEnabled();
  });

  it("hides the form when loading the post fails", async () => {
    mockApi({
      "GET /api/auth/me": me, "GET /api/categories": categories,
      "GET /api/posts/a": () => ({ status: 403, body: { message: "볼 수 없습니다." } }),
    });
    renderAt("/write/a");
    expect(await screen.findByRole("alert")).toHaveTextContent("볼 수 없습니다.");
    expect(screen.queryByRole("button", { name: "저장" })).toBeNull();
  });

  it("cancel asks before discarding and goes home without history", async () => {
    mockApi({ "GET /api/auth/me": me, "GET /api/categories": categories, "GET /api/posts*": { content: [], totalElements: 0 } });
    const confirm = vi.spyOn(window, "confirm").mockReturnValueOnce(false).mockReturnValueOnce(true);
    renderAt("/write");
    await userEvent.type(await screen.findByLabelText("제목"), "t");
    await userEvent.click(screen.getByRole("button", { name: "취소" }));
    expect(confirm).toHaveBeenCalledTimes(1);
    expect(screen.getByLabelText("제목")).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "취소" }));
    await waitFor(() => expect(screen.queryByLabelText("제목")).toBeNull());
    confirm.mockRestore();
  });

  it("warns on beforeunload only when dirty", async () => {
    mockApi({ "GET /api/auth/me": me, "GET /api/categories": categories });
    renderAt("/write");
    const title = await screen.findByLabelText("제목");
    const fire = () => { const e = new Event("beforeunload", { cancelable: true }); window.dispatchEvent(e); return e.defaultPrevented; };
    expect(fire()).toBe(false);
    await userEvent.type(title, "t");
    expect(fire()).toBe(true);
  });

  it("AI review copies the draft being written", async () => {
    const writeText = vi.fn().mockResolvedValue();
    Object.defineProperty(navigator, "clipboard", { value: { writeText }, configurable: true });
    mockApi({ "GET /api/auth/me": me, "GET /api/categories": categories });
    renderAt("/write");
    await userEvent.type(await screen.findByLabelText("제목"), "초안 제목");
    await userEvent.type(screen.getByLabelText("본문"), "초안 본문입니다");
    await userEvent.click(screen.getByRole("button", { name: "AI 검토" }));
    await waitFor(() => expect(writeText).toHaveBeenCalled());
    expect(writeText.mock.calls[0][0]).toContain("제목: 초안 제목");
    expect(writeText.mock.calls[0][0]).toContain("초안 본문입니다");
  });
});
