import { describe, expect, it } from "vitest";
import { screen } from "@testing-library/react";
import { renderAt } from "./render";
import { mockApi } from "./server";

const member = (grade) => ({ id: 1, username: "u", name: "홍길동", grade });
const withMe = (grade) => mockApi({ "GET /api/auth/me": () => (grade ? { status: 200, body: member(grade) } : { status: 401, body: { message: "no" } }) });

describe("App", () => {
  it("admin link only for grade 3", async () => {
    withMe(2);
    const { unmount } = renderAt("/");
    await screen.findByText("홍길동");
    expect(screen.queryByRole("link", { name: "관리자" })).toBeNull();
    unmount();
    withMe(3);
    renderAt("/");
    expect(await screen.findByRole("link", { name: "관리자" })).toBeInTheDocument();
  });

  it("write link for grade 2", async () => {
    withMe(2);
    const { unmount } = renderAt("/");
    expect(await screen.findByRole("link", { name: "글쓰기" })).toBeInTheDocument();
    unmount();
    withMe(1);
    renderAt("/");
    await screen.findByText("홍길동");
    expect(screen.queryByRole("link", { name: "글쓰기" })).toBeNull();
  });

  it("admin route redirects anonymous to login", async () => {
    withMe(null);
    renderAt("/admin/members");
    expect(await screen.findByRole("heading", { name: "로그인" })).toBeInTheDocument();
  });

  it("grade 2 sees forbidden on /admin", async () => {
    withMe(2);
    renderAt("/admin");
    expect(await screen.findByText("권한이 없습니다")).toBeInTheDocument();
  });
});
