package com.seulgae.techblog.member.service.impl;

import com.seulgae.techblog.global.exception.ApiException;
import com.seulgae.techblog.member.dto.request.SignupRequestDTO;
import com.seulgae.techblog.member.dto.response.MemberResponseDTO;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.service.MemberResponseAssembler;
import com.seulgae.techblog.member.service.MemberService;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회원 가입·조회와 관리자 계정 부트스트랩을 처리한다.
 *
 * @author seulgae
 * @version 1.0, 회원 서비스 도입(기존 AdminAccountService 통합)
 * @see MemberService
 */
@Service
public class MemberServiceImpl implements MemberService {

    static final int MIN_ADMIN_PASSWORD_LENGTH = 12;
    private static final String DUPLICATE = "이미 사용 중인 아이디 또는 이메일입니다.";

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    /**
     * 의존성을 받아 서비스를 만든다.
     *
     * @param memberRepository 회원 저장소
     * @param passwordEncoder 비밀번호 인코더
     * @param clock 시계
     */
    public MemberServiceImpl(MemberRepository memberRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public String signup(SignupRequestDTO request) {
        String email = normalizeEmail(request.email());
        if (memberRepository.existsByUsername(request.username()) || memberRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict(DUPLICATE);
        }
        Member member = Member.signup(request.username(), passwordEncoder.encode(request.password()), email,
                request.name().strip(), request.signupSource() == null ? "" : request.signupSource().strip());
        try {
            memberRepository.saveAndFlush(member);
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflict(DUPLICATE);
        }
        return member.getUsername();
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public MemberResponseDTO get(long id) {
        return memberRepository.findById(id)
                .map(MemberResponseAssembler::toResponse)
                .orElseThrow(() -> ApiException.notFound("회원을 찾을 수 없습니다."));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public boolean createOrResetAdmin(String username, String email, String name, String rawPassword) {
        if (username == null || !username.matches("^[a-z0-9_]{3,50}$")) {
            throw new IllegalArgumentException("계정 이름은 영소문자·숫자·밑줄 3~50자여야 합니다.");
        }
        if (rawPassword == null || rawPassword.length() < MIN_ADMIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("비밀번호는 " + MIN_ADMIN_PASSWORD_LENGTH + "자 이상이어야 합니다.");
        }
        String normalizedEmail = email == null ? null : normalizeEmail(email);
        String hash = passwordEncoder.encode(rawPassword);
        OffsetDateTime now = OffsetDateTime.now(clock);
        return memberRepository.findByUsername(username)
                .map(member -> {
                    member.promoteToAdmin(hash, normalizedEmail, name, now);
                    return false;
                })
                .orElseGet(() -> {
                    if (normalizedEmail == null || name == null || name.isBlank()) {
                        throw new IllegalArgumentException("새 관리자는 --admin.email, --admin.name 이 필요합니다.");
                    }
                    memberRepository.save(Member.admin(username, hash, normalizedEmail, name.strip(), now));
                    return true;
                });
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
