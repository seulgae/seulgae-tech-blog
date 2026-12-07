package com.seulgae.techblog.member.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/**
 * 로그인 실패 횟수 제한의 잠금·해제 규칙을 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, member 패키지로 이동
 * @see LoginAttemptLimiter
 */
class LoginAttemptLimiterTest {

    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-05T00:00:00Z");
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void 네_번까지는_열려_있고_다섯_번째에_15분_잠기며_대소문자를_구분하지_않는다() {
        MutableClock clock = new MutableClock();
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(clock);
        for (int i = 0; i < 4; i++) limiter.recordFailure("Seulgae");
        assertThat(limiter.isLocked("seulgae")).isFalse();

        limiter.recordFailure("seulgae");
        assertThat(limiter.isLocked("SEULGAE")).isTrue();

        clock.now = clock.now.plus(Duration.ofMinutes(15));
        assertThat(limiter.isLocked("seulgae")).isFalse();
        limiter.recordFailure("seulgae");
        assertThat(limiter.isLocked("seulgae")).isFalse();
    }

    @Test
    void 성공하면_실패_횟수를_지운다() {
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(new MutableClock());
        for (int i = 0; i < 4; i++) limiter.recordFailure("seulgae");
        limiter.reset("seulgae");
        limiter.recordFailure("seulgae");
        assertThat(limiter.isLocked("seulgae")).isFalse();
    }
}
