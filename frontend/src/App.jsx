import { Route, Routes, useLocation } from "react-router-dom";
import Header from "./components/Header";
import HomePage from "./pages/HomePage";
import PostPage from "./pages/PostPage";
import WritePage from "./pages/WritePage";
import LoginPage from "./pages/LoginPage";
import NotFoundPage from "./pages/NotFoundPage";

/** 화면 경로. 글쓰기 화면은 상단 바 없이 전체 화면을 씁니다. */
export default function App() {
  const { pathname } = useLocation();
  const writing = pathname.startsWith("/write");
  return (
    <>
      {!writing && <Header />}
      <main className={writing ? "main-write" : "main"}>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/posts/:slug" element={<PostPage />} />
          <Route path="/write" element={<WritePage />} />
          <Route path="/write/:slug" element={<WritePage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </main>
    </>
  );
}
