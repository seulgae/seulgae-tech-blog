import "@testing-library/jest-dom/vitest";

// jsdom 에 없는 화면 스크롤은 아무 일도 하지 않게 둡니다.
window.scrollTo = () => {};
