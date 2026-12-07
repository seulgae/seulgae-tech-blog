package com.seulgae.techblog.member.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * 같은 계정 이름으로 5번 연속 실패하면 15분 동안 로그인을 막는다(서버 메모리 기준).
 *
 * @author seulgae
 * @version 1.0, member 패키지로 이동
 * @see AuthService
 */
@Component
public class LoginAttemptLimiter {

    static final int MAX_FAILURES = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private record State(int failures, Instant lockedUntil) {}

    private final Map<String, State> states = new ConcurrentHashMap<>();
    private final Clock clock;

    /**
     * 시계를 받아 제한기를 만든다.
     *
     * @param clock 시계
     */
    public LoginAttemptLimiter(Clock clock) {
        this.clock = clock;
    }

    /**
     * 계정 이름이 지금 잠겨 있는지 확인한다.
     *
     * @param username 계정 이름(대소문자 무시)
     * @return 잠겨 있으면 true
     */
    public boolean isLocked(String username) {
        State state = states.get(key(username));
        return state != null && state.lockedUntil() != null && clock.instant().isBefore(state.lockedUntil());
    }

    /**
     * 실패 한 번을 기록하고 5번째면 15분 잠근다.
     *
     * @param username 계정 이름(대소문자 무시)
     */
    public void recordFailure(String username) {
        states.compute(key(username), (k, old) -> {
            int failures = (old == null || isExpiredLock(old)) ? 1 : old.failures() + 1;
            Instant lockedUntil = failures >= MAX_FAILURES ? clock.instant().plus(LOCK_DURATION) : null;
            return new State(failures, lockedUntil);
        });
    }

    /**
     * 실패 기록을 지운다.
     *
     * @param username 계정 이름(대소문자 무시)
     */
    public void reset(String username) {
        states.remove(key(username));
    }

    private boolean isExpiredLock(State state) {
        return state.lockedUntil() != null && !clock.instant().isBefore(state.lockedUntil());
    }

    private static String key(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }
}
