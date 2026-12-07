package com.seulgae.techblog.member.service;

import com.seulgae.techblog.member.dto.request.SignupRequestDTO;
import com.seulgae.techblog.member.dto.response.MemberResponseDTO;

/**
 * 회원 가입·조회와 관리자 계정 부트스트랩을 처리한다.
 *
 * @author seulgae
 * @version 1.0, 회원 서비스 도입
 * @see com.seulgae.techblog.member.service.impl.MemberServiceImpl
 */
public interface MemberService {

    /**
     * 승인 대기 상태로 가입시킨다. 이메일은 소문자로 저장한다.
     *
     * @param request 가입 요청
     * @return 가입한 아이디
     * @throws com.seulgae.techblog.global.exception.ApiException 아이디·이메일이 이미 있으면 409
     */
    String signup(SignupRequestDTO request);

    /**
     * 회원 정보를 조회한다.
     *
     * @param id 회원 식별자
     * @return 회원 응답
     * @throws com.seulgae.techblog.global.exception.ApiException 없으면 404
     */
    MemberResponseDTO get(long id);

    /**
     * 같은 아이디가 있으면 관리자(등급 3·ACTIVE)로 바꾸고 비밀번호를 교체하며, 없으면 관리자를 만든다.
     *
     * @param username 아이디(영소문자·숫자·밑줄 3~50자)
     * @param email 이메일(새 계정이면 필수, 기존 계정이면 null 일 때 유지)
     * @param name 이름(새 계정이면 필수, 기존 계정이면 null 일 때 유지)
     * @param rawPassword 평문 비밀번호(12자 이상)
     * @return 새로 만들었으면 true
     */
    boolean createOrResetAdmin(String username, String email, String name, String rawPassword);
}
