import { describe, expect, it } from "vitest";
import { render, screen, within } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import DashboardPage from "../../pages/admin/DashboardPage";
import { mockApi, summary } from "../server";

describe("DashboardPage", () => {
  it("dashboard renders stat values", async () => {
    mockApi({
      "GET /api/admin/dashboard": {
        totalPosts: 42, postsThisMonth: 5, deletedPosts: 3, pendingMembers: 7,
        byCategory: [{ categoryId: "java", label: "Java", count: 9 }, { categoryId: "kafka-di", label: "Kafka", count: 4 }],
        recentPosts: [summary("a")], membersByGrade: { 1: 10, 2: 2, 3: 1 }, membersByStatus: { PENDING: 7 },
        recentComments: [{ id: 1, postSlug: "a", postTitle: "제목 a", authorName: "독자", body: "좋은 글", createdAt: "2026-12-05T10:00:00+09:00" }],
      },
    });
    render(<MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}><DashboardPage /></MemoryRouter>);
    const total = (await screen.findByText("전체 글")).closest(".stat-card");
    expect(within(total).getByText("42")).toBeInTheDocument();
    const pending = screen.getByText("승인 대기").closest("a");
    expect(pending).toHaveAttribute("href", "/admin/members?status=PENDING");
    expect(within(pending).getByText("7")).toBeInTheDocument();
    expect(screen.getByText("13")).toBeInTheDocument();
    expect(screen.getByRole("img", { name: "카테고리별 글 수" })).toBeInTheDocument();
    expect(screen.getByText("좋은 글", { exact: false })).toBeInTheDocument();
  });
});
