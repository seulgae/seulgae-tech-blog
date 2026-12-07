package com.seulgae.techblog.member.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.repository.MemberStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * create-admin 명령이 쓰는 관리자 계정 생성·갱신 규칙을 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, member 패키지로 이동, 등급 3·ACTIVE·이메일·이름 검증 추가
 * @see MemberServiceImpl
 */
class AdminAccountServiceTest {

    private MemberRepository repository;
    private BCryptPasswordEncoder encoder;
    private MemberServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(MemberRepository.class);
        encoder = new BCryptPasswordEncoder();
        service = new MemberServiceImpl(repository, encoder,
                Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void 없는_계정이면_등급3_ACTIVE_관리자를_만든다() {
        when(repository.findByUsername("seulgae")).thenReturn(Optional.empty());

        boolean created = service.createOrResetAdmin("seulgae", "Me@Example.com", "슬개", "correct-horse-battery");

        assertThat(created).isTrue();
        verify(repository).save(Mockito.argThat(m ->
                m.getUsername().equals("seulgae")
                        && m.getGrade() == MemberGrade.ADMIN
                        && m.getStatus() == MemberStatus.ACTIVE
                        && m.getEmail().equals("me@example.com")
                        && m.getName().equals("슬개")
                        && m.getApprovedAt() != null
                        && encoder.matches("correct-horse-battery", m.getPasswordHash())));
    }

    @Test
    void 새_계정에_이메일이나_이름이_없으면_거절한다() {
        when(repository.findByUsername("seulgae")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createOrResetAdmin("seulgae", null, "슬개", "correct-horse-battery"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.createOrResetAdmin("seulgae", "a@b.com", null, "correct-horse-battery"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 있는_계정이면_관리자로_갱신하고_새_행을_만들지_않는다() {
        Member existing = Member.signup("seulgae", encoder.encode("old-password-123"), "old@example.com", "옛 이름", "");
        when(repository.findByUsername("seulgae")).thenReturn(Optional.of(existing));

        boolean created = service.createOrResetAdmin("seulgae", null, null, "new-password-456");

        assertThat(created).isFalse();
        assertThat(encoder.matches("new-password-456", existing.getPasswordHash())).isTrue();
        assertThat(existing.getGrade()).isEqualTo(MemberGrade.ADMIN);
        assertThat(existing.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(existing.getEmail()).isEqualTo("old@example.com");
        verify(repository, never()).save(any());
    }

    @Test
    void 짧은_비밀번호와_잘못된_계정_이름은_거절한다() {
        assertThatThrownBy(() -> service.createOrResetAdmin("seulgae", "a@b.com", "n", "short"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.createOrResetAdmin("abc", "a@b.com", "n", "long-enough-password"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.createOrResetAdmin("Seul Gae", "a@b.com", "n", "long-enough-password"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
