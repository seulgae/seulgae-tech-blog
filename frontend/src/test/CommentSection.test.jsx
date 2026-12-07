import { beforeEach, describe, expect, it } from "vitest";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { AuthProvider } from "../auth/AuthContext";
import CommentSection from "../comments/CommentSection";
import { mockApi } from "./server";

const c = (id, extra = {}) => ({
  id, parentId: null, authorName: "작성자", body: `내용 ${id}`, deleted: false, mine: false,
  createdAt: "2026-12-05T10:00:00+09:00", updatedAt: "2026-12-05T10:00:00+09:00", replies: [], ...extra,
});
const me = { id: 1, username: "u", name: "나", grade: "MEMBER" };

const view = () => render(
  <MemoryRouter initialEntries={["/posts/a/read"]} future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
    <AuthProvider><CommentSection slug="a" /></AuthProvider>
  </MemoryRouter>,
);

describe("CommentSection", () => {
  beforeEach(() => localStorage.clear());

  it("anonymous sees login prompt", async () => {
    mockApi({ "GET /api/auth/me": () => ({ status: 401, body: {} }), "GET /api/posts/a/comments": [c(1)] });
    view();
    const link = await screen.findByRole("link", { name: "로그인하고 댓글 쓰기" });
    expect(link).toHaveAttribute("href", "/login?next=%2Fposts%2Fa%2Fread");
    expect(screen.queryByLabelText("댓글 입력")).toBeNull();
    expect(await screen.findByText("내용 1")).toBeInTheDocument();
  });

  it("member posts comment and it appears", async () => {
    let list = [];
    const calls = mockApi({
      "GET /api/auth/me": me,
      "GET /api/auth/csrf": { status: 200, body: {} },
      "GET /api/posts/a/comments": () => ({ status: 200, body: list }),
      "POST /api/posts/a/comments": (req) => {
        list = [c(7, { body: req.body.body, mine: true })];
        return { status: 201, body: list[0] };
      },
    });
    view();
    fireEvent.change(await screen.findByLabelText("댓글 입력"), { target: { value: "안녕하세요" } });
    expect(screen.getByText("5 / 2000")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "등록" }));
    expect(await screen.findByText("안녕하세요", { selector: "p" })).toBeInTheDocument();
    expect(calls.find((x) => x.method === "POST" && x.path.endsWith("/comments")).body).toEqual({ body: "안녕하세요", parentId: null });
    await waitFor(() => expect(screen.getByLabelText("댓글 입력")).toHaveValue(""));
  });

  it("reply button only on top-level", async () => {
    mockApi({
      "GET /api/auth/me": me,
      "GET /api/posts/a/comments": [c(1, { replies: [c(2, { parentId: 1, mine: true })] })],
    });
    view();
    await screen.findByText("내용 2");
    expect(screen.getAllByRole("button", { name: "답글" })).toHaveLength(1);
    expect(screen.getByRole("button", { name: "수정" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "삭제" })).toBeInTheDocument();
  });

  it("deleted placeholder rendered", async () => {
    mockApi({
      "GET /api/auth/me": me,
      "GET /api/posts/a/comments": [c(1, { deleted: true, body: "삭제된 댓글입니다.", replies: [c(2, { parentId: 1 })] })],
    });
    view();
    expect(await screen.findByText("삭제된 댓글입니다.")).toBeInTheDocument();
    expect(screen.getByText("내용 2")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "수정" })).toBeNull();
  });

  it("over-limit disables submit and trims for count", async () => {
    mockApi({ "GET /api/auth/me": me, "GET /api/posts/a/comments": [] });
    view();
    const box = await screen.findByLabelText("댓글 입력");
    fireEvent.change(box, { target: { value: `  ${"가".repeat(2000)}  ` } });
    expect(screen.getByRole("button", { name: "등록" })).toBeEnabled();
    fireEvent.change(box, { target: { value: "가".repeat(2001) } });
    expect(screen.getByRole("button", { name: "등록" })).toBeDisabled();
  });

  it("shows server error message", async () => {
    mockApi({
      "GET /api/auth/me": me,
      "GET /api/auth/csrf": { status: 200, body: {} },
      "GET /api/posts/a/comments": [],
      "POST /api/posts/a/comments": () => ({ status: 400, body: { message: "답글에는 답글을 달 수 없습니다." } }),
    });
    view();
    fireEvent.change(await screen.findByLabelText("댓글 입력"), { target: { value: "x" } });
    fireEvent.click(screen.getByRole("button", { name: "등록" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("답글에는 답글을 달 수 없습니다.");
  });
});
