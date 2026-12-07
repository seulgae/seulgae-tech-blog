package com.seulgae.techblog.global.security;

import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.repository.MemberStatus;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 세션의 로그인 회원을 요청마다 DB 에서 다시 읽어 권한을 정한다.
 * ACTIVE 가 아니거나 없는 회원이면 세션을 무효화하고 익명으로 처리한다.
 * 빈으로 등록하지 않고 SecurityConfig 가 보안 필터 체인에만 넣는다(서블릿 필터 중복 등록 방지).
 *
 * @author seulgae
 * @version 1.0, 요청마다 권한 재확인 도입
 * @see MemberPrincipal
 */
public class MemberAuthorityFilter extends OncePerRequestFilter {

    private final MemberRepository memberRepository;

    /**
     * 회원 저장소를 받아 필터를 만든다.
     *
     * @param memberRepository 회원 저장소
     */
    public MemberAuthorityFilter(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    /**
     * 등급에 해당하는 권한 목록을 만든다. 상위 등급은 하위 권한을 모두 가진다.
     *
     * @param grade 회원 등급
     * @return ROLE_MEMBER / ROLE_OPERATOR / ROLE_ADMIN 중 해당하는 권한
     */
    public static List<GrantedAuthority> authoritiesOf(MemberGrade grade) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        int code = grade.code();
        if (code >= 1) authorities.add(new SimpleGrantedAuthority("ROLE_MEMBER"));
        if (code >= 2) authorities.add(new SimpleGrantedAuthority("ROLE_OPERATOR"));
        if (code >= 3) authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        return List.copyOf(authorities);
    }

    /** {@inheritDoc} */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        // 익명 요청은 DB 를 조회하지 않는다.
        if (current != null && current.getPrincipal() instanceof MemberPrincipal principal) {
            Optional<Member> member = memberRepository.findById(principal.id());
            if (member.isEmpty() || member.get().getStatus() != MemberStatus.ACTIVE) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
            } else {
                // 세션에 저장된 컨텍스트를 바꾸지 않도록 새 컨텍스트에 이번 요청의 권한을 담는다.
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                        principal, null, authoritiesOf(member.get().getGrade())));
                SecurityContextHolder.setContext(context);
            }
        }
        chain.doFilter(request, response);
    }
}
