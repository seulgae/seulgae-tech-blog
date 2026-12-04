import { vi } from "vitest";

/**
 * fetch 를 가짜 API 로 바꿉니다. routes: { "GET /api/posts/a": body | (req) => ({status, body}) }
 * 호출 기록은 calls 배열에 남깁니다.
 */
export function mockApi(routes) {
  const calls = [];
  global.fetch = vi.fn(async (url, options = {}) => {
    const method = options.method ?? "GET";
    const path = String(url);
    calls.push({ method, path, headers: options.headers ?? {}, body: options.body ? JSON.parse(options.body) : undefined });
    const key = Object.keys(routes).find((k) => {
      const [m, p] = k.split(" ");
      return m === method && (p.endsWith("*") ? path.startsWith(p.slice(0, -1)) : path === p);
    });
    if (!key) return new Response(JSON.stringify({ message: "not mocked" }), { status: 404 });
    const value = typeof routes[key] === "function" ? routes[key](calls.at(-1)) : { status: 200, body: routes[key] };
    if (value.status === 204) return new Response(null, { status: 204 });
    return new Response(JSON.stringify(value.body ?? null), { status: value.status ?? 200 });
  });
  return calls;
}

export const categories = [
  { groupId: "backend", groupLabel: "Backend", subs: [{ id: "java", label: "Java", count: 2 }, { id: "kafka-di", label: "Kafka", count: 0 }] },
];

export const summary = (slug, extra = {}) => ({
  slug, title: `제목 ${slug}`, summary: `요약 ${slug}`, categoryId: "java", tags: ["Java", "JPA"],
  createdAt: "2026-12-05T10:00:00+09:00", updatedAt: "2026-12-05T10:00:00+09:00", ...extra,
});
