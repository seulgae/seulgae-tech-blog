package com.seulgae.techblog.member.service;

import com.seulgae.techblog.member.dto.request.LoginRequestDTO;
import com.seulgae.techblog.member.dto.response.MemberResponseDTO;

/**
 * 아이디·비밀번호와 회원 상태를 확인해 로그인을 허용한다.
 *
 * @author seulgae
 * @version 1.0, 회원 로그인 도입
 * @see com.seulgae.techblog.member.service.impl.AuthServiceImpl
 */
public interface AuthService {

    /**
     * 로그인 자격을 확인한다. 실패 횟수 제한을 적용한다.
     *
     * @param request 로그인 요청
     * @return 로그인한 회원
     * @throws com.seulgae.techblog.global.exception.ApiException 잠김 429, 자격 불일치 401, ACTIVE 가 아니면 403
     */
    MemberResponseDTO authenticate(LoginRequestDTO request);
}
