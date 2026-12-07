package com.seulgae.techblog.post.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seulgae.techblog.global.exception.ApiException;
import com.seulgae.techblog.global.security.PasswordConfig;
import com.seulgae.techblog.global.security.SecurityConfig;
import com.seulgae.techblog.post.dto.request.PostListRequestDTO;
import com.seulgae.techblog.post.dto.response.PostDetailResponseDTO;
import com.seulgae.techblog.post.dto.response.PostPageResponseDTO;
import com.seulgae.techblog.post.service.PostService;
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

/**
 * 글 API 의 접근 규칙·검증·오류 응답을 웹 계층만 띄워 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see PostController
 */
@WebMvcTest(PostController.class)
@Import({SecurityConfig.class, PasswordConfig.class})
class PostControllerTest {

    private static final String VALID = """
            {"slug":"new-post","title":"제목","summary":"요약","categoryId":"java","tags":["Java"],"bodyMd":"# 본문"}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean PostService postService;
    @MockitoBean UserRepository userRepository;

    private static PostDetailResponseDTO detail(String slug) {
        OffsetDateTime t = OffsetDateTime.parse("2026-12-05T00:00:00+09:00");
        return PostDetailResponseDTO.builder().slug(slug).title("제목").summary("요약").categoryId("java")
                .tags(List.of("Java")).createdAt(t).updatedAt(t).bodyMd("# 본문").build();
    }

    @Test
    void 누구나_목록을_본다() throws Exception {
        when(postService.list(any())).thenReturn(PostPageResponseDTO.builder().items(List.of()).page(0).size(20).total(0).build());
        mvc.perform(get("/api/posts")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        // 쿼리가 없으면 page 0, size 20 으로 바인딩된다
        verify(postService).list(new PostListRequestDTO(null, null, null, 0, 20));
    }

    @Test
    void 목록_쿼리_조건을_그대로_넘긴다() throws Exception {
        when(postService.list(any())).thenReturn(PostPageResponseDTO.builder().items(List.of()).page(1).size(5).total(0).build());
        mvc.perform(get("/api/posts").param("category", "java").param("tag", "JPA").param("q", "검색")
                        .param("page", "1").param("size", "5"))
                .andExpect(status().isOk());
        verify(postService).list(new PostListRequestDTO("java", "JPA", "검색", 1, 5));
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
