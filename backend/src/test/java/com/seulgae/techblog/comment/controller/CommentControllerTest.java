package com.seulgae.techblog.comment.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seulgae.techblog.comment.dto.response.CommentResponseDTO;
import com.seulgae.techblog.comment.service.CommentService;
import com.seulgae.techblog.global.security.MemberAuthorityFilter;
import com.seulgae.techblog.global.security.MemberPrincipal;
import com.seulgae.techblog.global.security.PasswordConfig;
import com.seulgae.techblog.global.security.SecurityConfig;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.repository.MemberStatus;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * 댓글 API 의 접근 규칙·검증·상태 코드를 웹 계층만 띄워 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 댓글 API 접근·검증 규칙 검증
 * @see CommentController
 */
@WebMvcTest(CommentController.class)
@Import({SecurityConfig.class, PasswordConfig.class})
class CommentControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean CommentService commentService;
    @MockitoBean MemberRepository memberRepository;

    private RequestPostProcessor member(long id) {
        Member m = Member.signup("m" + id, "x", "m" + id + "@example.com", "이름", "");
        ReflectionTestUtils.setField(m, "id", id);
        ReflectionTestUtils.setField(m, "grade", MemberGrade.MEMBER);
        ReflectionTestUtils.setField(m, "status", MemberStatus.ACTIVE);
        when(memberRepository.findById(id)).thenReturn(Optional.of(m));
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new MemberPrincipal(id, "m" + id), null, MemberAuthorityFilter.authoritiesOf(MemberGrade.MEMBER)));
    }

    private static CommentResponseDTO sample() {
        return CommentResponseDTO.builder().id(1).authorName("이름").body("안녕").mine(true)
                .createdAt(OffsetDateTime.now()).updatedAt(OffsetDateTime.now()).replies(List.of()).build();
    }

    @Test
    void anonymousCanReadButNotWrite() throws Exception {
        when(commentService.list(eq("a-post"), any())).thenReturn(List.of(sample()));

        mvc.perform(get("/api/posts/a-post/comments")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].body").value("안녕"));
        mvc.perform(post("/api/posts/a-post/comments").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"안녕\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(memberRepository);
    }

    @Test
    void memberPostGets201() throws Exception {
        when(commentService.create(eq("a-post"), any(), any())).thenReturn(sample());

        mvc.perform(post("/api/posts/a-post/comments").with(member(1)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"안녕\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void bodyOver2000IsRejected() throws Exception {
        String tooLong = "가".repeat(2001);
        mvc.perform(post("/api/posts/a-post/comments").with(member(1)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/posts/a-post/comments").with(member(1)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/posts/a-post/comments/5").with(member(1)).with(csrf()))
                .andExpect(status().isNoContent());
    }
}
