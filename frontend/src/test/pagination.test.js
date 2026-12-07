import { describe, expect, it } from "vitest";
import { pageCount, pageForRatio, ratioForPage } from "../reader/pagination";

describe("pagination", () => {
  it("counts pages from scroll width", () => {
    expect(pageCount(3000, 1000)).toBe(3);
    expect(pageCount(2950, 1000)).toBe(3);
    expect(pageCount(0, 1000)).toBe(1);
    expect(pageCount(3000, 0)).toBe(1);
  });
  it("maps ratio to page and back", () => {
    expect(pageForRatio(0.5, 4)).toBe(2);
    expect(pageForRatio(0, 4)).toBe(1);
    expect(pageForRatio(1, 4)).toBe(4);
    expect(ratioForPage(3, 4)).toBe(0.75);
    expect(ratioForPage(4, 4)).toBe(1);
  });
});
