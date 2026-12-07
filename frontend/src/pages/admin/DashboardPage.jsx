import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { adminApi } from "../../api/client";
import StatCard from "../../admin/StatCard";
import BarChart from "../../admin/BarChart";
import "../../styles/admin.css";
import usePageTitle from "../../components/usePageTitle";

const fmt = (iso) => (iso ? iso.slice(0, 10) : "");

/** 관리자 대시보드: 지표 카드, 카테고리 분포, 최근 글·댓글. */
export default function DashboardPage() {
  usePageTitle("관리자 대시보드");
  const [data, setData] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let alive = true;
    adminApi.dashboard().then((d) => alive && setData(d)).catch((e) => alive && setError(e.message));
    return () => { alive = false; };
  }, []);

  if (error) return <p role="alert" className="admin-error">{error}</p>;
  if (!data) return <p className="admin-empty">불러오는 중…</p>;

  const members = Object.values(data.membersByGrade ?? {}).reduce((a, b) => a + b, 0);
  const cats = (data.byCategory ?? []).map((c) => ({ id: c.categoryId, label: c.label ?? c.categoryId, count: c.count }));
  const recentPosts = (data.recentPosts ?? []).slice(0, 5);
  const recentComments = (data.recentComments ?? []).slice(0, 5);

  return (
    <div className="admin-page">
      <h1>대시보드</h1>
      <div className="stat-grid">
        <StatCard label="전체 글" value={data.totalPosts} hint={`삭제된 글 ${data.deletedPosts}`} />
        <StatCard label="이번 달 작성" value={data.postsThisMonth} />
        <StatCard label="승인 대기" value={data.pendingMembers} to="/admin/members?status=PENDING" />
        <StatCard label="회원 수" value={members} />
      </div>
      <section className="admin-card">
        <h2>카테고리별 글</h2>
        <BarChart data={cats} title="카테고리별 글 수" />
      </section>
      <div className="admin-two">
        <section className="admin-card">
          <h2>최근 글</h2>
          <ul className="admin-list">
            {recentPosts.map((p) => (
              <li key={p.slug}><Link to={`/posts/${p.slug}`}>{p.title}</Link><time>{fmt(p.createdAt)}</time></li>
            ))}
          </ul>
        </section>
        <section className="admin-card">
          <h2>최근 댓글</h2>
          <ul className="admin-list">
            {recentComments.map((c) => (
              <li key={c.id}>
                <span><b>{c.authorName}</b> {c.body}</span>
                <Link to={`/posts/${c.postSlug}`}>{c.postTitle}</Link>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </div>
  );
}
