import { beforeEach, describe, expect, it } from "vitest";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "../auth/AuthContext";
import LoginPage, { safeNext } from "../pages/LoginPage";
import { mockApi } from "./server";

const view = (url) => render(
  <MemoryRouter initialEntries={[url]} future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
    <AuthProvider>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="*" element={<div>도착 화면</div>} />
      </Routes>
    </AuthProvider>
  </MemoryRouter>,
);

const fill = async () => {
  fireEvent.change(await screen.findByLabelText("아이디"), { target: { value: "reader1" } });
  fireEvent.change(screen.getByLabelText("비밀번호"), { target: { value: "password123" } });
  fireEvent.click(screen.getByRole("button", { name: "로그인" }));
};

describe("LoginPage", () => {
  beforeEach(() => localStorage.clear());

  it("pending login shows server message", async () => {
    mockApi({
      "GET /api/auth/me": () => ({ status: 401, body: {} }),
      "GET /api/auth/csrf": { status: 200, body: {} },
      "POST /api/auth/login": () => ({ status: 403, body: { message: "관리자 승인 대기 중인 계정입니다." } }),
    });
    view("/login");
    await fill();
    expect(await screen.findByRole("alert")).toHaveTextContent("관리자 승인 대기 중인 계정입니다.");
  });

  it("login redirects to next", async () => {
    mockApi({
      "GET /api/auth/me": () => ({ status: 401, body: {} }),
      "GET /api/auth/csrf": { status: 200, body: {} },
      "POST /api/auth/login": { id: 1, username: "reader1", name: "독자", grade: "MEMBER" },
    });
    view("/login?next=%2Fposts%2Fa");
    await fill();
    await waitFor(() => expect(screen.getByText("도착 화면")).toBeInTheDocument());
  });

  it("safeNext only allows same-origin relative paths", () => {
    expect(safeNext("/posts/a?x=1")).toBe("/posts/a?x=1");
    expect(safeNext("//evil.com")).toBe("/");
    expect(safeNext("/\\evil.com")).toBe("/");
    expect(safeNext("https://evil.com")).toBe("/");
    expect(safeNext(null)).toBe("/");
    expect(safeNext("/a\\b")).toBe("/");
    expect(safeNext("/a\tb")).toBe("/");
    expect(safeNext("/a\nb")).toBe("/");
  });

  it("generic 401 shows friendly credentials message", async () => {
    mockApi({
      "GET /api/auth/me": () => ({ status: 401, body: {} }),
      "GET /api/auth/csrf": { status: 200, body: {} },
      "POST /api/auth/login": () => ({ status: 401, body: {} }),
    });
    view("/login");
    await fill();
    expect(await screen.findByRole("alert")).toHaveTextContent("아이디 또는 비밀번호가 맞지 않습니다.");
  });

  it("logged-in user is redirected away from login", async () => {
    mockApi({
      "GET /api/auth/me": { id: 1, username: "reader1", name: "독자", grade: "MEMBER" },
    });
    view("/login?next=%2Fposts%2Fa");
    await waitFor(() => expect(screen.getByText("도착 화면")).toBeInTheDocument());
  });
});
