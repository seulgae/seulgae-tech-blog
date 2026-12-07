package com.seulgae.techblog.comment;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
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
 * 테스트 DB 에서 댓글·대댓글 API 와 접근 규칙을 검증하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 댓글 도메인 DB 검증
 * @see com.seulgae.techblog.comment.service.impl.CommentServiceImpl
 */
@Tag("db")
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL}",
        "spring.datasource.username=${DB_USERNAME}",
        "spring.datasource.password=${DB_PASSWORD}",
})
@AutoConfigureMockMvc
class CommentDbTest {

    private static final String PASSWORD = "password-1234";
    private static final String SLUG = "t5-comment-post";
    private static final String URL = "/api/posts/" + SLUG + "/comments";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM comments WHERE post_id IN (SELECT id FROM posts WHERE slug LIKE 't5-%')");
        jdbc.update("DELETE FROM posts WHERE slug LIKE 't5-%'");
        jdbc.update("DELETE FROM users WHERE username LIKE 't5\\_%'");
    }

    private void insertPost(String slug, boolean deleted) {
        jdbc.update("INSERT INTO posts (slug, title, summary, body_md, category_id, tags, created_at, updated_at, deleted_at)"
                + " SELECT ?, '제목', '요약', '본문', id, ARRAY[]::text[], now(), now(), "
                + (deleted ? "now()" : "NULL") + " FROM categories LIMIT 1", slug);
    }

    private MockHttpSession login(String username, int grade) throws Exception {
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\",\"email\":\""
                        + username + "@example.com\",\"name\":\"" + username + "\",\"signupSource\":\"지인\"}"))
                .andExpect(status().isCreated());
        jdbc.update("UPDATE users SET status = 'ACTIVE', grade = ? WHERE username = ?", grade, username);
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk());
        return session;
    }

    private long write(MockHttpSession session, String body, Long parentId) throws Exception {
        String json = "{\"body\":\"" + body + "\"" + (parentId == null ? "" : ",\"parentId\":" + parentId) + "}";
        String response = mvc.perform(post(URL).session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    @Test
    void memberCanCommentAndReply() throws Exception {
        insertPost(SLUG, false);
        MockHttpSession alice = login("t5_alice", 1);
        long top = write(alice, "첫 댓글", null);
        write(alice, "답글", top);

        mvc.perform(get(URL).session(alice)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].body").value("첫 댓글"))
                .andExpect(jsonPath("$[0].mine").value(true))
                .andExpect(jsonPath("$[0].replies[0].body").value("답글"));
    }

    @Test
    void replyToReplyIsRejected() throws Exception {
        insertPost(SLUG, false);
        MockHttpSession alice = login("t5_alice", 1);
        long reply = write(alice, "답글", write(alice, "첫 댓글", null));

        mvc.perform(post(URL).session(alice).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"답글의 답글\",\"parentId\":" + reply + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("답글에는 답글을 달 수 없습니다."));
    }

    @Test
    void bodyOver2000IsRejected() throws Exception {
        insertPost(SLUG, false);
        MockHttpSession alice = login("t5_alice", 1);
        mvc.perform(post(URL).session(alice).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"" + "가".repeat(2001) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void otherMemberCannotEditComment() throws Exception {
        insertPost(SLUG, false);
        MockHttpSession alice = login("t5_alice", 1);
        MockHttpSession bob = login("t5_bob", 1);
        long id = write(alice, "첫 댓글", null);

        mvc.perform(put(URL + "/" + id).session(bob).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"고침\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put(URL + "/" + id).session(alice).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"고침\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.body").value("고침"));
    }

    @Test
    void deletedParentWithRepliesShowsPlaceholder() throws Exception {
        insertPost(SLUG, false);
        MockHttpSession alice = login("t5_alice", 1);
        long top = write(alice, "첫 댓글", null);
        write(alice, "답글", top);
        long lonely = write(alice, "외톨이", null);

        mvc.perform(delete(URL + "/" + top).session(alice).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(delete(URL + "/" + lonely).session(alice).with(csrf())).andExpect(status().isNoContent());

        mvc.perform(get(URL)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].deleted").value(true))
                .andExpect(jsonPath("$[0].body").value("삭제된 댓글입니다."))
                .andExpect(jsonPath("$[0].replies[0].body").value("답글"));
    }

    @Test
    void anonymousCanReadButNotWrite() throws Exception {
        insertPost(SLUG, false);
        mvc.perform(get(URL)).andExpect(status().isOk());
        mvc.perform(post(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"안녕\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void commentOnDeletedPostIs404() throws Exception {
        insertPost("t5-gone", true);
        MockHttpSession alice = login("t5_alice", 1);
        mvc.perform(get("/api/posts/t5-gone/comments")).andExpect(status().isNotFound());
        mvc.perform(post("/api/posts/t5-gone/comments").session(alice).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"안녕\"}"))
                .andExpect(status().isNotFound());
    }
}
