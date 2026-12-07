package com.seulgae.techblog.member.controller;

import com.seulgae.techblog.global.security.MemberAuthorityFilter;
import com.seulgae.techblog.global.security.MemberPrincipal;
import com.seulgae.techblog.member.dto.request.LoginRequestDTO;
import com.seulgae.techblog.member.dto.request.SignupRequestDTO;
import com.seulgae.techblog.member.dto.response.MemberResponseDTO;
import com.seulgae.techblog.member.dto.response.SignupResponseDTO;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.service.AuthService;
import com.seulgae.techblog.member.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 회원 가입·로그인·로그아웃·현재 회원 확인과 CSRF 토큰 발급을 제공한다.
 *
 * @author seulgae
 * @version 1.0, member 패키지로 이동, 가입과 회원 상태별 로그인 추가
 * @see AuthService
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final MemberService memberService;
    private final SecurityContextRepository securityContextRepository;

    /**
     * 의존성을 받아 컨트롤러를 만든다.
     *
     * @param authService 로그인 서비스
     * @param memberService 회원 서비스
     * @param securityContextRepository 세션 보안 컨텍스트 저장소
     */
    public AuthController(AuthService authService, MemberService memberService,
                          SecurityContextRepository securityContextRepository) {
        this.authService = authService;
        this.memberService = memberService;
        this.securityContextRepository = securityContextRepository;
    }

    /**
     * 쓰기 요청 전에 한 번 불러 XSRF-TOKEN 쿠키를 받는다.
     *
     * @param token CSRF 토큰
     * @return 토큰 값
     */
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken());
    }

    /**
     * 승인 대기 상태로 가입한다.
     *
     * @param body 가입 요청
     * @return 201 과 아이디·상태
     */
    @PostMapping("/signup")
    public ResponseEntity<SignupResponseDTO> signup(@Valid @RequestBody SignupRequestDTO body) {
        String username = memberService.signup(body);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(SignupResponseDTO.builder().username(username).status("PENDING").build());
    }

    /**
     * ACTIVE 회원을 로그인시키고 세션에 회원 id 만 담은 인증을 저장한다.
     *
     * @param body 로그인 요청
     * @param request HTTP 요청
     * @param response HTTP 응답
     * @return 로그인한 회원
     */
    @PostMapping("/login")
    public MemberResponseDTO login(@Valid @RequestBody LoginRequestDTO body,
                                   HttpServletRequest request, HttpServletResponse response) {
        MemberResponseDTO member = authService.authenticate(body);
        // 세션 고정 공격 방지: 로그인 시 세션 ID 를 새로 발급한다.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new MemberPrincipal(member.id(), member.username()), null,
                MemberAuthorityFilter.authoritiesOf(MemberGrade.of(member.grade()))));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return member;
    }

    /**
     * 세션을 끝낸다.
     *
     * @param request HTTP 요청
     * @param response HTTP 응답
     * @param authentication 현재 인증
     * @return 204
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response,
                                       Authentication authentication) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return ResponseEntity.noContent().build();
    }

    /**
     * 현재 로그인한 회원을 돌려준다. 로그인하지 않았으면 401 이다.
     *
     * @param authentication 현재 인증
     * @return 회원 정보 또는 401
     */
    @GetMapping("/me")
    public ResponseEntity<MemberResponseDTO> me(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof MemberPrincipal principal)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(memberService.get(principal.id()));
    }
}
