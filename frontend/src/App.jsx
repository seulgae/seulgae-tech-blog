import { Route, Routes } from "react-router-dom";
import RequireGrade from "./auth/RequireGrade";
import ReaderShell from "./layout/ReaderShell";
import AdminShell from "./layout/AdminShell";
import NotFoundPage from "./pages/NotFoundPage";
import LibraryPage from "./pages/LibraryPage";
import BookPage from "./pages/BookPage";
import ReaderPage from "./pages/ReaderPage";
import WritePage from "./pages/WritePage";
import LoginPage from "./pages/LoginPage";
import SignupPage from "./pages/SignupPage";
import DashboardPage from "./pages/admin/DashboardPage";
import MembersPage from "./pages/admin/MembersPage";
import PostsPage from "./pages/admin/PostsPage";
import CommentsPage from "./pages/admin/CommentsPage";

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
        <Route index element={<DashboardPage />} />
        <Route path="members" element={<MembersPage />} />
        <Route path="posts" element={<PostsPage />} />
        <Route path="comments" element={<CommentsPage />} />
      </Route>
    </Routes>
  );
}
