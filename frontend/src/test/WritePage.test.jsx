import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { categories, mockApi, summary } from "./server";
import { renderAt } from "./render";

describe("글쓰기", () => {
  it("로그인하지 않으면 로그인 화면으로 보낸다", async () => {
    mockApi({ "GET /api/auth/me": () => ({ status: 401 }), "GET /api/categories": categories });
    renderAt("/write");
    expect(await screen.findByRole("heading", { name: "로그인" })).toBeInTheDocument();
  });

  it("편집 내용이 미리보기에 보이고, 출간하면 POST 후 상세로 간다", async () => {
    const calls = mockApi({
      "GET /api/auth/me": { username: "seulgae" },
      "GET /api/categories": categories,
      "POST /api/posts": (req) => ({ status: 201, body: { ...summary(req.body.slug), bodyMd: req.body.bodyMd, prev: null, next: null } }),
      "GET /api/posts/new-post": { ...summary("new-post"), bodyMd: "## 미리보기 제목", prev: null, next: null },
    });
    renderAt("/write");

    await userEvent.type(await screen.findByRole("textbox", { name: "제목" }), "새 글");
    await userEvent.type(screen.getByRole("textbox", { name: "태그" }), "Java, JPA ,");
    await userEvent.selectOptions(screen.getByRole("combobox", { name: "카테고리" }), "java");
    await userEvent.type(screen.getByRole("textbox", { name: "주소" }), "new-post");
    await userEvent.type(screen.getByRole("textbox", { name: "본문" }), "## 미리보기 제목");
    expect(screen.getByRole("region", { name: "미리보기" })).toHaveTextContent("미리보기 제목");

    await userEvent.click(screen.getByRole("button", { name: "출간하기" }));
    await waitFor(() => expect(calls.find((c) => c.method === "POST" && c.path === "/api/posts")).toBeTruthy());
    expect(calls.find((c) => c.path === "/api/posts").body).toEqual({
      slug: "new-post", title: "새 글", summary: "", categoryId: "java", tags: ["Java", "JPA"], bodyMd: "## 미리보기 제목",
    });
    expect(await screen.findByRole("heading", { level: 1, name: "제목 new-post" })).toBeInTheDocument();
  });

  it("주소 규칙이 틀리면 보내지 않고 안내한다", async () => {
    const calls = mockApi({ "GET /api/auth/me": { username: "seulgae" }, "GET /api/categories": categories });
    renderAt("/write");
    await userEvent.type(await screen.findByRole("textbox", { name: "주소" }), "Bad Slug");
    await userEvent.click(screen.getByRole("button", { name: "출간하기" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("영소문자");
    expect(calls.some((c) => c.method === "POST")).toBe(false);
  });
});
