package com.seulgae.techblog.member.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * 로그인 요청이다.
 *
 * @param username 아이디
 * @param password 비밀번호
 * @author seulgae
 * @version 1.0, member 패키지로 이동
 * @see "None"
 */
public record LoginRequestDTO(@NotBlank String username, @NotBlank String password) {
}
