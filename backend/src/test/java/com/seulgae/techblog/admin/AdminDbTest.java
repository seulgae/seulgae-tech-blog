package com.seulgae.techblog.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 테스트 DB 에서 관리자 API 의 집계·승인·보호 규칙·접근 제한을 검증하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 관리자 도메인 DB 검증
 * @see com.seulgae.techblog.admin.service.impl.AdminServiceImpl
 */
@Tag("db")
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL}",
        "spring.datasource.username=${DB_USERNAME}",
        "spring.datasource.password=${DB_PASSWORD}",
})
@AutoConfigureMockMvc
class AdminDbTest {

    private static final String PASSWORD = "password-1234";
    private static final String MONTH_START =
            "(date_trunc('month', now() AT TIME ZONE 'Asia/Seoul') AT TIME ZONE 'Asia/Seoul')";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM tb_blog_comment WHERE post_id IN (SELECT id FROM tb_blog_post WHERE slug LIKE 't6-%')");
        jdbc.update("DELETE FROM tb_blog_post WHERE slug LIKE 't6-%'");
        jdbc.update("DELETE FROM tb_blog_member WHERE username LIKE 't6\\_%'");
    }

    private void insertPost(String slug, String categoryId, boolean deleted) {
        jdbc.update("INSERT INTO tb_blog_post (slug, title, summary, body_md, category_id, tags, created_at, updated_at, deleted_at)"
                + " VALUES (?, '제목', '요약', '본문', ?, ARRAY[]::text[], now(), now(), "
                + (deleted ? "now()" : "NULL") + ")", slug, categoryId);
    }

    private long userId(String username) {
        return jdbc.queryForObject("SELECT id FROM tb_blog_member WHERE username = ?", Long.class, username);
    }

    private void signup(String username) throws Exception {
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\",\"email\":\""
                        + username + "@example.com\",\"name\":\"" + username + "\",\"signupSource\":\"지인\"}"))
                .andExpect(status().isCreated());
    }

    private Cookie login(String username, int grade) throws Exception {
        signup(username);
        jdbc.update("UPDATE tb_blog_member SET status = 'ACTIVE', grade = ? WHERE username = ?", grade, username);
        // Spring Session JDBC 는 SESSION 쿠키로 세션을 찾으므로 로그인 응답의 쿠키를 다음 요청에 싣는다.
        return mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("SESSION");
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }

    @Test
    void dashboardCountsMatchData() throws Exception {
        List<String> categories = jdbc.queryForList("SELECT id FROM tb_blog_category ORDER BY sort_order LIMIT 2", String.class);
        insertPost("t6-a", categories.get(0), false);
        insertPost("t6-b", categories.get(0), false);
        insertPost("t6-c", categories.get(1), true);
        Cookie admin = login("t6_admin", 3);
        signup("t6_pending");

        mvc.perform(get("/api/admin/dashboard").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPosts").value(count("SELECT count(*) FROM tb_blog_post WHERE deleted_at IS NULL")))
                .andExpect(jsonPath("$.deletedPosts").value(count("SELECT count(*) FROM tb_blog_post WHERE deleted_at IS NOT NULL")))
                .andExpect(jsonPath("$.postsThisMonth").value(count("SELECT count(*) FROM tb_blog_post WHERE deleted_at IS NULL"
                        + " AND created_at >= " + MONTH_START + " AND created_at < " + MONTH_START + " + interval '1 month'")))
                .andExpect(jsonPath("$.byCategory.length()").value(count(
                        "SELECT count(DISTINCT category_id) FROM tb_blog_post WHERE deleted_at IS NULL")))
                .andExpect(jsonPath("$.byCategory[?(@.categoryId=='" + categories.get(0) + "')].count").value(
                        count("SELECT count(*) FROM tb_blog_post WHERE deleted_at IS NULL AND category_id = '"
                                + categories.get(0) + "'")))
                .andExpect(jsonPath("$.membersByGrade['1']").value(count("SELECT count(*) FROM tb_blog_member WHERE grade = 1")))
                .andExpect(jsonPath("$.membersByGrade['3']").value(count("SELECT count(*) FROM tb_blog_member WHERE grade = 3")))
                .andExpect(jsonPath("$.membersByStatus.PENDING").value(count("SELECT count(*) FROM tb_blog_member WHERE status = 'PENDING'")))
                .andExpect(jsonPath("$.pendingMembers").value(count("SELECT count(*) FROM tb_blog_member WHERE status = 'PENDING'")))
                .andExpect(jsonPath("$.recentPosts.length()").value(Math.min(5,
                        count("SELECT count(*) FROM tb_blog_post WHERE deleted_at IS NULL"))));
    }

    @Test
    void approvePendingMember() throws Exception {
        Cookie admin = login("t6_admin", 3);
        signup("t6_pending");
        long pendingId = userId("t6_pending");

        mvc.perform(put("/api/admin/members/" + pendingId + "/status").cookie(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));

        assertThat(jdbc.queryForObject("SELECT approved_by FROM tb_blog_member WHERE id = ?", Long.class, pendingId))
                .isEqualTo(userId("t6_admin"));
        assertThat(jdbc.queryForObject("SELECT approved_at IS NOT NULL FROM tb_blog_member WHERE id = ?", Boolean.class, pendingId))
                .isTrue();
        // 거절했던 회원도 다시 ACTIVE 로 바꿀 수 있다.
        mvc.perform(put("/api/admin/members/" + pendingId + "/status").cookie(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/admin/members/" + pendingId + "/status").cookie(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/admin/members?status=ACTIVE").cookie(admin)).andExpect(status().isOk());
    }

    /**
     * 요청하는 관리자는 항상 ACTIVE 관리자라 HTTP 로는 "다른 관리자가 마지막"인 상황이 생기지 않는다.
     * 그래서 여기서는 유일한 관리자가 자기 자신을 강등하는 경우가 막히는지 확인하고,
     * 마지막 관리자 규칙 자체는 AdminServiceImplTest 가 확인한다.
     */
    @Test
    void cannotChangeOwnGrade() throws Exception {
        Cookie admin = login("t6_admin", 3);

        mvc.perform(put("/api/admin/members/" + userId("t6_admin") + "/grade").cookie(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"grade\":1}"))
                .andExpect(status().isConflict());
        assertThat(count("SELECT grade FROM tb_blog_member WHERE username = 't6_admin'")).isEqualTo(3);
    }

    @Test
    void cannotSetStatusToPending() throws Exception {
        Cookie admin = login("t6_admin", 3);
        long target = userId("t6_admin");

        mvc.perform(put("/api/admin/members/" + target + "/status").cookie(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PENDING\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("승인 대기 상태로는 바꿀 수 없습니다."));
    }

    @Test
    void cannotSuspendSelf() throws Exception {
        Cookie admin = login("t6_admin", 3);

        mvc.perform(put("/api/admin/members/" + userId("t6_admin") + "/status").cookie(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SUSPENDED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("자기 계정은 바꿀 수 없습니다."));
    }

    @Test
    void restoreDeletedPost() throws Exception {
        String category = jdbc.queryForObject("SELECT id FROM tb_blog_category LIMIT 1", String.class);
        insertPost("t6-gone", category, true);
        Cookie admin = login("t6_admin", 3);

        mvc.perform(get("/api/posts/t6-gone")).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/posts?includeDeleted=true&size=100").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.slug=='t6-gone')].deleted").value(true));

        mvc.perform(post("/api/admin/posts/t6-gone/restore").cookie(admin).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.deleted").value(false));

        mvc.perform(get("/api/posts/t6-gone")).andExpect(status().isOk());
    }

    @Test
    void nonAdminGets403() throws Exception {
        Cookie operator = login("t6_operator", 2);

        mvc.perform(get("/api/admin/dashboard").cookie(operator)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/members").cookie(operator)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
    }
}
