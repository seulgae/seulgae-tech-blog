import { Navigate, Route, Routes, useParams } from "react-router-dom";
import RequireGrade from "./auth/RequireGrade";
import SiteShell from "./layout/SiteShell";
import AdminShell from "./layout/AdminShell";
import NotFoundPage from "./pages/NotFoundPage";
import HomePage from "./pages/HomePage";
import PostPage from "./pages/PostPage";
import WritePage from "./pages/WritePage";
import LoginPage from "./pages/LoginPage";
import SignupPage from "./pages/SignupPage";
import DashboardPage from "./pages/admin/DashboardPage";
import MembersPage from "./pages/admin/MembersPage";
import PostsPage from "./pages/admin/PostsPage";
import CommentsPage from "./pages/admin/CommentsPage";

/** 예전 뷰어 주소(/posts/:slug/read)는 글 상세로 보냅니다. */
function LegacyReadRedirect() {
  const { slug } = useParams();
  return <Navigate to={`/posts/${encodeURIComponent(slug)}`} replace />;
}

/** 화면 경로. /write/** 는 등급 2 이상, /admin/** 은 등급 3 만 들어옵니다. */
export default function App() {
  return (
    <Routes>
      <Route element={<SiteShell />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/posts/:slug" element={<PostPage />} />
        <Route path="/posts/:slug/read" element={<LegacyReadRedirect />} />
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
