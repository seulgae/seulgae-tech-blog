package com.seulgae.techblog.global.security;

import java.io.Serializable;

/**
 * 세션 SecurityContext 에 저장하는 로그인 회원이다. 권한은 담지 않고 요청마다 DB 에서 다시 읽는다.
 *
 * @param id 회원 식별자
 * @param username 아이디
 * @author seulgae
 * @version 1.0, 세션 principal 도입
 * @see MemberAuthorityFilter
 */
public record MemberPrincipal(long id, String username) implements Serializable {
}
