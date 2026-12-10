package app.dongjeon.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

// 시간에 의존하는 서비스가 테스트에서 시각을 고정할 수 있도록 Clock 을 주입해 쓴다.
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
