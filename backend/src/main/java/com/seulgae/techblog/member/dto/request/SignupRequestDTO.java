package com.seulgae.techblog.member.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 회원 가입 요청이다.
 *
 * @param username 아이디(영소문자·숫자·밑줄 4~50자)
 * @param password 비밀번호(8~72자)
 * @param email 이메일(254자 이하)
 * @param name 이름(1~50자)
 * @param signupSource 가입 경로(100자 이하, 생략 가능)
 * @author seulgae
 * @version 1.0, 회원 가입 요청 도입
 * @see "None"
 */
public record SignupRequestDTO(
        @NotBlank @Size(min = 4, max = 50) @Pattern(regexp = "^[a-z0-9_]+$") String username,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 1, max = 50) String name,
        @Size(max = 100) String signupSource) {
}
