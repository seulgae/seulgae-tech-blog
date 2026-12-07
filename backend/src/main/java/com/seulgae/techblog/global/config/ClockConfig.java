package com.seulgae.techblog.global.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 시간 기준을 빈으로 두어 테스트에서 고정 시계로 바꿀 수 있게 한다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see "None"
 */
@Configuration
public class ClockConfig {

    /**
     * UTC 기준 시계를 반환한다.
     *
     * @return 시스템 UTC 시계
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
