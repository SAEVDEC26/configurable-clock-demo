package gt.edu.cunoc.clockdemo.clock.config;

import gt.edu.cunoc.clockdemo.clock.ConfigurableClock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfiguration {

    @Bean
    public ConfigurableClock configurableClock() {
        return new ConfigurableClock();
    }
}
