package com.seulgae.techblog.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 테스트 DB 에서 가입·승인 대기·로그인과 요청마다의 권한 재확인을 검증하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 회원 가입·로그인·권한 재확인 DB 검증
 * @see com.seulgae.techblog.global.security.MemberAuthorityFilter
 */
@Tag("db")
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL}",
        "spring.datasource.username=${DB_USERNAME}",
        "spring.datasource.password=${DB_PASSWORD}",
})
@AutoConfigureMockMvc
class MemberAuthDbTest {

    private static final String PASSWORD = "password-1234";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM users WHERE username LIKE 't3\\_%'");
    }

    private void signup(String username, String email) throws Exception {
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(username, email)))
                .andExpect(status().isCreated());
    }

    private static String signupBody(String username, String email) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\",\"email\":\"" + email
                + "\",\"name\":\"테스트\",\"signupSource\":\"지인 소개\"}";
    }

    private static String loginBody(String username) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}";
    }

    private MockHttpSession activeLogin(String username, int grade) throws Exception {
        signup(username, username + "@example.com");
        jdbc.update("UPDATE users SET status = 'ACTIVE', grade = ? WHERE username = ?", grade, username);
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(username)))
                .andExpect(status().isOk());
        return session;
    }

    @Test
    void signupCreatesPendingMember() throws Exception {
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody("t3_new", "T3_New@Example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("t3_new"))
                .andExpect(jsonPath("$.status").value("PENDING"));
        assertThat(jdbc.queryForMap("SELECT grade, status, email FROM users WHERE username = 't3_new'"))
                .containsEntry("grade", (short) 1).containsEntry("status", "PENDING")
                .containsEntry("email", "t3_new@example.com");
    }

    @Test
    void pendingMemberCannotLogin() throws Exception {
        signup("t3_pending", "t3_pending@example.com");
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("t3_pending")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("관리자 승인 대기 중입니다."));
    }

    @Test
    void duplicateUsernameOrEmailIsRejected() throws Exception {
        signup("t3_dup", "t3_dup@example.com");
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody("t3_dup", "t3_other@example.com")))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody("t3_dup2", "T3_DUP@example.com")))
                .andExpect(status().isConflict());
    }

    @Test
    void activeMemberMeReturnsGrade() throws Exception {
        MockHttpSession session = activeLogin("t3_active", 1);
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("t3_active"))
                .andExpect(jsonPath("$.grade").value(1));
    }

    @Test
    void suspendedMemberSessionIsRejectedOnNextRequest() throws Exception {
        MockHttpSession session = activeLogin("t3_suspend", 1);
        jdbc.update("UPDATE users SET status = 'SUSPENDED' WHERE username = 't3_suspend'");
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void demotedOperatorLosesWriteOnNextRequest() throws Exception {
        MockHttpSession session = activeLogin("t3_operator", 2);
        jdbc.update("UPDATE users SET grade = 1 WHERE username = 't3_operator'");
        mvc.perform(post("/api/posts").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"slug":"t3-post","title":"제목","summary":"요약","categoryId":"java","tags":[],"bodyMd":"본문"}
                                """))
                .andExpect(status().isForbidden());
    }
}
