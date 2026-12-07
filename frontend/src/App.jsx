import { Route, Routes } from "react-router-dom";
import RequireGrade from "./auth/RequireGrade";
import ReaderShell from "./layout/ReaderShell";
import AdminShell from "./layout/AdminShell";
import PlaceholderPage from "./pages/PlaceholderPage";
import NotFoundPage from "./pages/NotFoundPage";
import LibraryPage from "./pages/LibraryPage";
import BookPage from "./pages/BookPage";
import ReaderPage from "./pages/ReaderPage";
import WritePage from "./pages/WritePage";
import LoginPage from "./pages/LoginPage";
import SignupPage from "./pages/SignupPage";

const page = (title) => <PlaceholderPage title={title} />;

/** 화면 경로. /write/** 는 등급 2 이상, /admin/** 은 등급 3 만 들어옵니다. */
export default function App() {
  return (
    <Routes>
      <Route path="/posts/:slug/read" element={<ReaderPage />} />
      <Route element={<ReaderShell />}>
        <Route path="/" element={<LibraryPage />} />
        <Route path="/posts/:slug" element={<BookPage />} />
        <Route path="/write" element={<RequireGrade min={2}><WritePage /></RequireGrade>} />
        <Route path="/write/:slug" element={<RequireGrade min={2}><WritePage /></RequireGrade>} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignupPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
      <Route path="/admin" element={<RequireGrade min={3}><AdminShell /></RequireGrade>}>
        <Route index element={page("대시보드")} />
        <Route path="members" element={page("회원 관리")} />
        <Route path="posts" element={page("글 관리")} />
        <Route path="comments" element={page("댓글 관리")} />
      </Route>
    </Routes>
  );
}
