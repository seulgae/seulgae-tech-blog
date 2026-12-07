package com.seulgae.techblog.member.service.impl;

import com.seulgae.techblog.global.exception.ApiException;
import com.seulgae.techblog.member.dto.request.LoginRequestDTO;
import com.seulgae.techblog.member.dto.response.MemberResponseDTO;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.service.AuthService;
import com.seulgae.techblog.member.service.LoginAttemptLimiter;
import com.seulgae.techblog.member.service.MemberResponseAssembler;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 비밀번호를 먼저 확인한 뒤 회원 상태로 로그인 가능 여부를 정한다.
 *
 * @author seulgae
 * @version 1.0, 회원 로그인 도입
 * @see AuthService
 */
@Service
public class AuthServiceImpl implements AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptLimiter limiter;
    private final String dummyHash;

    /**
     * 의존성을 받아 서비스를 만든다.
     *
     * @param memberRepository 회원 저장소
     * @param passwordEncoder 비밀번호 인코더
     * @param limiter 로그인 실패 제한
     */
    public AuthServiceImpl(MemberRepository memberRepository, PasswordEncoder passwordEncoder,
                           LoginAttemptLimiter limiter) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.limiter = limiter;
        // 없는 아이디도 해시 비교 시간을 들여 아이디 존재 여부가 응답 시간으로 드러나지 않게 한다.
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public MemberResponseDTO authenticate(LoginRequestDTO request) {
        String username = request.username();
        if (limiter.isLocked(username)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "로그인 실패가 많아 잠시 막았습니다. 15분 뒤 다시 시도하세요.");
        }
        Optional<Member> found = memberRepository.findByUsername(username);
        boolean matches = passwordEncoder.matches(request.password(),
                found.map(Member::getPasswordHash).orElse(dummyHash));
        if (found.isEmpty() || !matches) {
            limiter.recordFailure(username);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "계정 이름 또는 비밀번호가 맞지 않습니다.");
        }
        limiter.reset(username);
        Member member = found.get();
        switch (member.getStatus()) {
            case ACTIVE -> {
                return MemberResponseAssembler.toResponse(member);
            }
            case PENDING -> throw new ApiException(HttpStatus.FORBIDDEN, "관리자 승인 대기 중입니다.");
            case REJECTED -> throw new ApiException(HttpStatus.FORBIDDEN, "가입이 거절된 계정입니다.");
            case SUSPENDED -> throw new ApiException(HttpStatus.FORBIDDEN, "이용이 정지된 계정입니다.");
            default -> throw new IllegalStateException("알 수 없는 회원 상태: " + member.getStatus());
        }
    }
}
