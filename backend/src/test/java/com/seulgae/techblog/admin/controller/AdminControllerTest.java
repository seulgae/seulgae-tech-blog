package com.seulgae.techblog.admin.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seulgae.techblog.admin.dto.response.AdminMemberResponseDTO;
import com.seulgae.techblog.admin.service.AdminService;
import com.seulgae.techblog.global.exception.ApiException;
import com.seulgae.techblog.global.security.MemberAuthorityFilter;
import com.seulgae.techblog.global.security.MemberPrincipal;
import com.seulgae.techblog.global.security.PasswordConfig;
import com.seulgae.techblog.global.security.SecurityConfig;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.repository.MemberStatus;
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
 * 관리자 API 의 접근 규칙·검증·오류 응답을 웹 계층만 띄워 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 관리자 API 접근·검증 규칙 검증
 * @see AdminMemberController
 */
@WebMvcTest({AdminDashboardController.class, AdminMemberController.class, AdminPostController.class,
        AdminCommentController.class})
@Import({SecurityConfig.class, PasswordConfig.class})
class AdminControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean AdminService adminService;
    @MockitoBean MemberRepository memberRepository;

    /** DB 에 주어진 등급·ACTIVE 회원이 있다고 두고, 세션에 담기는 것과 같은 회원 인증을 만든다. */
    private RequestPostProcessor member(long id, MemberGrade grade) {
        Member m = Member.signup("m" + id, "x", "m" + id + "@example.com", "이름", "");
        ReflectionTestUtils.setField(m, "id", id);
        ReflectionTestUtils.setField(m, "grade", grade);
        ReflectionTestUtils.setField(m, "status", MemberStatus.ACTIVE);
        when(memberRepository.findById(id)).thenReturn(Optional.of(m));
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new MemberPrincipal(id, "m" + id), null, MemberAuthorityFilter.authoritiesOf(MemberGrade.ADMIN)));
    }

    @Test
    void nonAdminGets403AndAnonymousGets401() throws Exception {
        mvc.perform(get("/api/admin/dashboard").with(member(2, MemberGrade.OPERATOR))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/members").with(member(3, MemberGrade.MEMBER))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/comments/1").with(member(2, MemberGrade.OPERATOR)).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminChangesStatusAsActingMember() throws Exception {
        when(adminService.changeStatus(5L, "ACTIVE", new MemberPrincipal(1L, "m1")))
                .thenReturn(AdminMemberResponseDTO.builder().id(5).status("ACTIVE").grade(1).build());

        mvc.perform(put("/api/admin/members/5/status").with(member(1, MemberGrade.ADMIN)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void protectionRuleConflictIs409WithMessage() throws Exception {
        when(adminService.changeGrade(1L, 1, new MemberPrincipal(1L, "m1")))
                .thenThrow(ApiException.conflict("자기 계정은 바꿀 수 없습니다."));

        mvc.perform(put("/api/admin/members/1/grade").with(member(1, MemberGrade.ADMIN)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"grade\":1}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("자기 계정은 바꿀 수 없습니다."));
    }

    @Test
    void invalidBodiesAreRejected() throws Exception {
        mvc.perform(put("/api/admin/members/5/grade").with(member(1, MemberGrade.ADMIN)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"grade\":9}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/admin/members/5/status").with(member(1, MemberGrade.ADMIN)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteEndpointsReturn204() throws Exception {
        mvc.perform(delete("/api/admin/posts/a-post").with(member(1, MemberGrade.ADMIN)).with(csrf()))
                .andExpect(status().isNoContent());
        verify(adminService).deletePost("a-post");
        mvc.perform(delete("/api/admin/comments/7").with(member(1, MemberGrade.ADMIN)).with(csrf()))
                .andExpect(status().isNoContent());
        verify(adminService).deleteComment(7L);
        mvc.perform(get("/api/admin/posts").with(member(1, MemberGrade.ADMIN))).andExpect(status().isOk());
        verify(adminService).listPosts(false, 0, 20);
    }
}
