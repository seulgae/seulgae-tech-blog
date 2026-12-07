package com.seulgae.techblog.global.security;

import com.seulgae.techblog.member.repository.MemberRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/**
 * 등급별 접근 규칙과 세션 로그인·CSRF 를 설정한다.
 * 글·카테고리 조회와 /api/auth/** 는 누구나, 댓글 쓰기는 ROLE_MEMBER, 글 쓰기는 ROLE_OPERATOR,
 * /api/admin/** 는 ROLE_ADMIN 이다. 권한은 MemberAuthorityFilter 가 요청마다 DB 에서 다시 정한다.
 * 쓰기 요청은 XSRF-TOKEN 쿠키 값을 X-XSRF-TOKEN 헤더로 보내야 한다.
 *
 * @author seulgae
 * @version 1.0, 등급별 접근 규칙과 요청마다 권한 재확인
 * @see MemberAuthorityFilter
 */
@Configuration
public class SecurityConfig {

    /**
     * 요청 접근 규칙과 CSRF·세션 정책을 담은 보안 필터 체인을 만든다.
     *
     * @param http 보안 설정 빌더
     * @param memberRepository 요청마다 회원 등급·상태를 읽을 저장소
     * @return 보안 필터 체인
     * @throws Exception 설정 구성에 실패한 경우
     */
    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    public SecurityFilterChain securityFilterChain(HttpSecurity http, MemberRepository memberRepository)
            throws Exception {
        // import·create-admin 처럼 웹 서버 없이(web-application-type=none) 실행할 때는 필터 체인을 만들지 않는다.
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        // SPA 가 쿠키 값을 그대로 헤더에 싣도록 마스킹하지 않은 토큰을 비교한다.
        csrfHandler.setCsrfRequestAttributeName(null);

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfHandler))
                .securityContext(context -> context.securityContextRepository(securityContextRepository()))
                // 세션에서 SecurityContext 를 읽은 직후, 권한 판단 전에 DB 기준으로 권한을 다시 정한다.
                .addFilterAfter(new MemberAuthorityFilter(memberRepository), SecurityContextHolderFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/posts/**", "/api/categories").permitAll()
                        .requestMatchers("/api/auth/**", "/actuator/health").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/posts/*/comments/**").hasRole("MEMBER")
                        .requestMatchers("/api/posts/**").hasRole("OPERATOR")
                        .anyRequest().denyAll())
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);
        return http.build();
    }

    /**
     * 인증 정보를 HTTP 세션에 저장하는 저장소를 반환한다.
     *
     * @return 세션 기반 보안 컨텍스트 저장소
     */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }
}
