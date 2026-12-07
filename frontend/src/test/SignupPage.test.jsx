import { describe, expect, it } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import SignupPage from "../pages/SignupPage";
import { mockApi } from "./server";

const view = () => render(
  <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}><SignupPage /></MemoryRouter>,
);

const fill = (confirm = "password123") => {
  fireEvent.change(screen.getByLabelText("아이디"), { target: { value: "reader_1" } });
  fireEvent.change(screen.getByLabelText("비밀번호"), { target: { value: "password123" } });
  fireEvent.change(screen.getByLabelText("비밀번호 확인"), { target: { value: confirm } });
  fireEvent.change(screen.getByLabelText("이메일"), { target: { value: "a@b.com" } });
  fireEvent.change(screen.getByLabelText("이름"), { target: { value: "독자" } });
};

describe("SignupPage", () => {
  it("signup shows pending notice", async () => {
    const calls = mockApi({
      "GET /api/auth/csrf": {},
      "POST /api/auth/signup": () => ({ status: 201, body: { username: "reader_1", status: "PENDING" } }),
    });
    view();
    fill();
    fireEvent.change(screen.getByLabelText(/가입 경로/), { target: { value: "기타" } });
    fireEvent.change(screen.getByLabelText("기타 가입 경로"), { target: { value: "블로그" } });
    fireEvent.click(screen.getByRole("button", { name: "가입 신청" }));
    expect(await screen.findByText("가입 신청이 접수되었습니다. 관리자 승인 후 로그인할 수 있습니다.")).toBeInTheDocument();
    expect(calls.find((c) => c.path.endsWith("/signup")).body).toEqual({
      username: "reader_1", password: "password123", email: "a@b.com", name: "독자", signupSource: "블로그",
    });
  });

  it("password mismatch blocks submit", async () => {
    const calls = mockApi({ "GET /api/auth/csrf": {} });
    view();
    fill("different123");
    fireEvent.click(screen.getByRole("button", { name: "가입 신청" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("비밀번호가 서로 다릅니다.");
    expect(calls.some((c) => c.path.endsWith("/signup"))).toBe(false);
  });

  it("duplicate shows server message", async () => {
    mockApi({
      "GET /api/auth/csrf": {},
      "POST /api/auth/signup": () => ({ status: 409, body: { message: "이미 사용 중인 아이디입니다." } }),
    });
    view();
    fill();
    fireEvent.click(screen.getByRole("button", { name: "가입 신청" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("이미 사용 중인 아이디입니다.");
  });
});
