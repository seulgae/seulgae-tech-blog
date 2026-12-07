import { describe, expect, it } from "vitest";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import MembersPage from "../../pages/admin/MembersPage";
import { mockApi } from "../server";

const member = (extra = {}) => ({
  id: 5, username: "kim", name: "김독자", email: "k@x.com", signupSource: "지인", grade: 1, status: "PENDING",
  createdAt: "2026-12-01T10:00:00+09:00", approvedAt: null, ...extra,
});
const view = (url = "/admin/members") => render(
  <MemoryRouter initialEntries={[url]} future={{ v7_startTransition: true, v7_relativeSplatPath: true }}><MembersPage /></MemoryRouter>,
);

describe("MembersPage", () => {
  it("pending tab lists members and approve calls API", async () => {
    const calls = mockApi({
      "GET /api/admin/members?status=PENDING": [member()],
      "GET /api/auth/csrf": { status: 200, body: {} },
      "PUT /api/admin/members/5/status": { status: 204 },
    });
    view();
    expect(await screen.findByText("김독자")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "승인" }));
    await waitFor(() => expect(calls.some((c) => c.method === "PUT" && c.path === "/api/admin/members/5/status"
      && c.body.status === "ACTIVE")).toBe(true));
  });

  it("409 message shown", async () => {
    mockApi({
      "GET /api/admin/members?status=ACTIVE": [member({ status: "ACTIVE", grade: 3 })],
      "GET /api/auth/csrf": { status: 200, body: {} },
      "PUT /api/admin/members/5/grade": () => ({ status: 409, body: { message: "마지막 관리자의 등급은 낮출 수 없습니다." } }),
    });
    view("/admin/members?status=ACTIVE");
    const select = await screen.findByLabelText("김독자 등급");
    fireEvent.change(select, { target: { value: "1" } });
    expect(await screen.findByRole("alert")).toHaveTextContent("마지막 관리자의 등급은 낮출 수 없습니다.");
  });
});
