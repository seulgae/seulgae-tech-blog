package com.seulgae.techblog.post.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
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
import com.seulgae.techblog.global.security.MemberPrincipal;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.repository.MemberStatus;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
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
 * @version 1.0, 등급별 쓰기 권한(운영자 이상)과 요청마다 권한 재확인 검증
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
    @MockitoBean MemberRepository memberRepository;

    /** DB 에 주어진 등급·ACTIVE 회원이 있다고 두고, 세션에 담기는 것과 같은 회원 인증을 만든다. */
    private org.springframework.test.web.servlet.request.RequestPostProcessor member(long id, MemberGrade grade) {
        Member m = Member.signup("m" + id, "x", "m" + id + "@example.com", "이름", "");
        ReflectionTestUtils.setField(m, "id", id);
        ReflectionTestUtils.setField(m, "grade", grade);
        ReflectionTestUtils.setField(m, "status", MemberStatus.ACTIVE);
        when(memberRepository.findById(id)).thenReturn(Optional.of(m));
        // 세션에 남은 권한(ADMIN)과 무관하게 필터가 DB 등급으로 권한을 다시 정한다.
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new MemberPrincipal(id, "m" + id), null,
                com.seulgae.techblog.global.security.MemberAuthorityFilter.authoritiesOf(MemberGrade.ADMIN)));
    }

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
        when(postService.get(eq("nope"), any())).thenThrow(ApiException.notFound("없음"));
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
    void 운영자라도_CSRF_토큰이_없으면_403() throws Exception {
        mvc.perform(post("/api/posts").with(member(2L, MemberGrade.OPERATOR))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isForbidden());
        verifyNoInteractions(postService);
    }

    @Test
    void 일반_회원은_글을_쓸_수_없어_403() throws Exception {
        mvc.perform(post("/api/posts").with(member(1L, MemberGrade.MEMBER)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isForbidden());
    }

    @Test
    void 운영자는_글을_만든다() throws Exception {
        when(postService.create(any(), any())).thenReturn(detail("new-post"));
        mvc.perform(post("/api/posts").with(member(2L, MemberGrade.OPERATOR)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("new-post"));
    }

    @Test
    void slug_규칙에_어긋나면_400() throws Exception {
        for (String slug : List.of("Bad", "has space", "a/b", "-lead", "trail-", "a--b")) {
            String body = VALID.replace("new-post", slug);
            mvc.perform(post("/api/posts").with(member(2L, MemberGrade.OPERATOR)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(postService);
    }

    @Test
    void 이미_있는_slug는_409() throws Exception {
        when(postService.create(any(), any())).thenThrow(ApiException.conflict("중복"));
        mvc.perform(post("/api/posts").with(member(2L, MemberGrade.OPERATOR)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("중복"));
    }
}
