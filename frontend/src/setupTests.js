import "@testing-library/jest-dom/vitest";

// jsdom 에 없는 화면 스크롤은 아무 일도 하지 않게 둡니다.
window.scrollTo = () => {};

// Node 22+ 의 내장 localStorage 가 jsdom 것을 가려 쓸 수 없을 때가 있어 메모리 저장소로 바꿉니다.
if (typeof globalThis.localStorage?.clear !== "function") {
  const data = new Map();
  const storage = {
    get length() { return data.size; },
    key: (i) => [...data.keys()][i] ?? null,
    getItem: (k) => (data.has(k) ? data.get(k) : null),
    setItem: (k, v) => { data.set(k, String(v)); },
    removeItem: (k) => { data.delete(k); },
    clear: () => data.clear(),
  };
  Object.defineProperty(globalThis, "localStorage", { value: storage, configurable: true });
}
