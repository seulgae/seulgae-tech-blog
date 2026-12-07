import { beforeEach, describe, expect, it } from "vitest";
import { listInProgress, loadProgress, saveProgress } from "../reader/progress";
import { coverStyle } from "../library/coverStyle";

describe("progress", () => {
  beforeEach(() => localStorage.clear());

  it("stores under reader.progress.<slug>", () => {
    saveProgress("a", 0.4);
    expect(JSON.parse(localStorage.getItem("reader.progress.a")).ratio).toBe(0.4);
  });

  it("corrupt JSON loads as null", () => {
    localStorage.setItem("reader.progress.x", "{nope");
    expect(loadProgress("x")).toBeNull();
  });

  it("clamps stored out-of-range ratio", () => {
    localStorage.setItem("reader.progress.y", JSON.stringify({ ratio: 3 }));
    expect(loadProgress("y").ratio).toBe(1);
  });

  it("listInProgress returns [] when storage throws", () => {
    const original = Object.getOwnPropertyDescriptor(globalThis, "localStorage");
    Object.defineProperty(globalThis, "localStorage", { configurable: true, get() { throw new Error("blocked"); } });
    try {
      expect(listInProgress()).toEqual([]);
    } finally {
      Object.defineProperty(globalThis, "localStorage", original);
    }
  });
});

describe("coverStyle", () => {
  it("is deterministic", () => {
    expect(coverStyle("java", "a")).toEqual(coverStyle("java", "a"));
    expect(coverStyle("java", "a").background).toMatch(/gradient/);
  });
});
