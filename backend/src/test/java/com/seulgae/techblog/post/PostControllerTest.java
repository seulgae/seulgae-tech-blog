package com.seulgae.techblog.post;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seulgae.techblog.common.ApiException;
import com.seulgae.techblog.post.PostDtos.PostDetail;
import com.seulgae.techblog.post.PostDtos.PostPage;
import com.seulgae.techblog.security.PasswordConfig;
import com.seulgae.techblog.security.SecurityConfig;
import com.seulgae.techblog.user.UserRepository;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PostController.class)
@Import({SecurityConfig.class, PasswordConfig.class})
class PostControllerTest {

    private static final String VALID = """
            {"slug":"new-post","title":"제목","summary":"요약","categoryId":"java","tags":["Java"],"bodyMd":"# 본문"}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean PostService postService;
    @MockitoBean UserRepository userRepository;

    private static PostDetail detail(String slug) {
        OffsetDateTime t = OffsetDateTime.parse("2026-12-05T00:00:00+09:00");
        return new PostDetail(slug, "제목", "요약", "java", List.of("Java"), t, t, "# 본문", null, null);
    }

    @Test
    void 누구나_목록을_본다() throws Exception {
        when(postService.list(any(), any(), any(), anyInt(), anyInt())).thenReturn(new PostPage(List.of(), 0, 20, 0));
        mvc.perform(get("/api/posts")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void 없는_글은_404() throws Exception {
        when(postService.get("nope")).thenThrow(ApiException.notFound("없음"));
        mvc.perform(get("/api/posts/nope")).andExpect(status().isNotFound());
    }

    @Test
    void 로그인하지_않은_쓰기는_401() throws Exception {
        mvc.perform(post("/api/posts").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/posts/a").with(csrf())).andExpect(status().isUnauthorized());
        verifyNoInteractions(postService);
    }

    @Test
    void 관리자라도_CSRF_토큰이_없으면_403() throws Exception {
        mvc.perform(post("/api/posts").with(user("seulgae").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isForbidden());
        verifyNoInteractions(postService);
    }

    @Test
    void 관리자가_아닌_로그인_사용자는_403() throws Exception {
        mvc.perform(post("/api/posts").with(user("guest").roles("USER")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isForbidden());
    }

    @Test
    void 관리자는_글을_만든다() throws Exception {
        when(postService.create(any())).thenReturn(detail("new-post"));
        mvc.perform(post("/api/posts").with(user("seulgae").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("new-post"));
    }

    @Test
    void slug_규칙에_어긋나면_400() throws Exception {
        for (String slug : List.of("Bad", "has space", "a/b", "-lead", "trail-", "a--b")) {
            String body = VALID.replace("new-post", slug);
            mvc.perform(post("/api/posts").with(user("seulgae").roles("ADMIN")).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(postService);
    }

    @Test
    void 이미_있는_slug는_409() throws Exception {
        when(postService.create(any())).thenThrow(ApiException.conflict("중복"));
        mvc.perform(post("/api/posts").with(user("seulgae").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("중복"));
    }
}
