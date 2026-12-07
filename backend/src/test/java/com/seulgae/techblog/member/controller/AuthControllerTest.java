package com.seulgae.techblog.member.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seulgae.techblog.global.config.ClockConfig;
import com.seulgae.techblog.global.security.PasswordConfig;
import com.seulgae.techblog.global.security.SecurityConfig;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.repository.MemberStatus;
import com.seulgae.techblog.member.service.LoginAttemptLimiter;
import com.seulgae.techblog.member.service.impl.AuthServiceImpl;
import com.seulgae.techblog.member.service.impl.MemberServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 가입·회원 상태별 로그인·요청마다 권한 재확인을 웹 계층과 가짜 저장소로 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, member 패키지로 이동, 가입·상태별 로그인·세션 무효화 검증 추가
 * @see AuthController
 */
@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, PasswordConfig.class, ClockConfig.class, LoginAttemptLimiter.class,
        AuthServiceImpl.class, MemberServiceImpl.class})
class AuthControllerTest {

    private static final String HASH = new BCryptPasswordEncoder().encode("correct-password");

    @Autowired MockMvc mvc;
    @MockitoBean MemberRepository memberRepository;

    private Member member(long id, String username, MemberGrade grade, MemberStatus status) {
        Member member = Member.signup(username, HASH, username + "@example.com", "이름", "");
        ReflectionTestUtils.setField(member, "id", id);
        ReflectionTestUtils.setField(member, "grade", grade);
        ReflectionTestUtils.setField(member, "status", status);
        when(memberRepository.findByUsername(username)).thenReturn(Optional.of(member));
        when(memberRepository.findById(id)).thenReturn(Optional.of(member));
        return member;
    }

    @BeforeEach
    void setUp() {
        when(memberRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(memberRepository.findById(anyLong())).thenReturn(Optional.empty());
    }

    private static String body(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    private MockHttpSession login(String username) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(username, "correct-password")))
                .andExpect(status().isOk());
        return session;
    }

    @Test
    void 로그인_후_me는_등급을_돌려주고_로그아웃하면_401() throws Exception {
        member(1L, "seulgae", MemberGrade.ADMIN, MemberStatus.ACTIVE);
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body("seulgae", "correct-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("seulgae"))
                .andExpect(jsonPath("$.grade").value(3));

        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("seulgae"))
                .andExpect(jsonPath("$.name").value("이름"))
                .andExpect(jsonPath("$.grade").value(3));

        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void 상태별로_로그인을_막는다() throws Exception {
        member(2L, "pending", MemberGrade.MEMBER, MemberStatus.PENDING);
        member(3L, "rejected", MemberGrade.MEMBER, MemberStatus.REJECTED);
        member(4L, "suspended", MemberGrade.MEMBER, MemberStatus.SUSPENDED);
        String[][] cases = {
                {"pending", "관리자 승인 대기 중입니다."},
                {"rejected", "가입이 거절된 계정입니다."},
                {"suspended", "이용이 정지된 계정입니다."}};
        for (String[] c : cases) {
            mvc.perform(post("/api/auth/login").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(body(c[0], "correct-password")))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value(c[1]));
        }
    }

    @Test
    void 비밀번호가_틀리면_상태와_무관하게_401() throws Exception {
        member(2L, "pending", MemberGrade.MEMBER, MemberStatus.PENDING);
        mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body("pending", "wrong")))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body("nobody", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 다섯_번_실패하면_맞는_비밀번호도_429() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(body("locked", "wrong")));
        }
        member(5L, "locked", MemberGrade.ADMIN, MemberStatus.ACTIVE);
        mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body("locked", "correct-password")))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void 로그인_중_정지되면_다음_요청에서_세션이_무효화되고_401() throws Exception {
        Member m = member(6L, "member1", MemberGrade.MEMBER, MemberStatus.ACTIVE);
        MockHttpSession session = login("member1");
        ReflectionTestUtils.setField(m, "status", MemberStatus.SUSPENDED);

        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void 로그인_중_삭제된_회원도_401() throws Exception {
        member(7L, "member2", MemberGrade.MEMBER, MemberStatus.ACTIVE);
        MockHttpSession session = login("member2");
        when(memberRepository.findById(7L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void 익명_요청은_회원을_조회하지_않는다() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        verify(memberRepository, never()).findById(anyLong());
    }

    @Test
    void 가입하면_201과_PENDING을_돌려주고_이메일을_소문자로_저장한다() throws Exception {
        when(memberRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"new_user","password":"password-1234","email":"New@Example.com","name":"새 회원","signupSource":"검색"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("new_user"))
                .andExpect(jsonPath("$.status").value("PENDING"));
        verify(memberRepository).existsByEmailIgnoreCase("new@example.com");
        verify(memberRepository).saveAndFlush(org.mockito.ArgumentMatchers.argThat(m ->
                m.getEmail().equals("new@example.com") && m.getStatus() == MemberStatus.PENDING
                        && m.getGrade() == MemberGrade.MEMBER));
    }

    @Test
    void 아이디나_이메일이_중복이면_409() throws Exception {
        when(memberRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"dup_user","password":"password-1234","email":"DUP@example.com","name":"중복"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void 가입_입력_규칙을_어기면_400() throws Exception {
        String[] bodies = {
                "{\"username\":\"Abc_def\",\"password\":\"password-1234\",\"email\":\"a@b.com\",\"name\":\"n\"}",
                "{\"username\":\"abc\",\"password\":\"password-1234\",\"email\":\"a@b.com\",\"name\":\"n\"}",
                "{\"username\":\"abcd\",\"password\":\"short\",\"email\":\"a@b.com\",\"name\":\"n\"}",
                "{\"username\":\"abcd\",\"password\":\"password-1234\",\"email\":\"not-mail\",\"name\":\"n\"}",
                "{\"username\":\"abcd\",\"password\":\"password-1234\",\"email\":\"a@b.com\",\"name\":\"\"}"};
        for (String b : bodies) {
            mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(b))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void CSRF_토큰을_발급한다() throws Exception {
        mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
    }
}
