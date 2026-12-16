package gt.edu.cunoc.clockdemo.clock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class ConfigurableClockTest {

    @Test
    void startsInRealTimeWithZeroOffsetAndGuatemalaZone() {
        MutableBaseClock baseClock = new MutableBaseClock(
                LocalDateTime.of(2026, 12, 16, 10, 0, 0).atZone(ConfigurableClock.GUATEMALA_ZONE).toInstant()
        );
        ConfigurableClock clock = new ConfigurableClock(baseClock);

        ConfigurableClock.ClockSnapshot snapshot = clock.snapshot();

        assertThat(clock.getZone()).isEqualTo(ZoneId.of("America/Guatemala"));
        assertThat(snapshot.offset()).isEqualTo(Duration.ZERO);
        assertThat(snapshot.simulated()).isFalse();
        assertThat(snapshot.applicationTime().toLocalDateTime()).isEqualTo(LocalDateTime.of(2026, 12, 16, 10, 0, 0));
        assertThat(snapshot.realTime().toLocalDateTime()).isEqualTo(LocalDateTime.of(2026, 12, 16, 10, 0, 0));
    }

    @Test
    void simulatesFutureAndPastDateTime() {
        MutableBaseClock baseClock = new MutableBaseClock(
                LocalDateTime.of(2026, 12, 16, 10, 0, 0).atZone(ConfigurableClock.GUATEMALA_ZONE).toInstant()
        );
        ConfigurableClock clock = new ConfigurableClock(baseClock);

        LocalDateTime future = LocalDateTime.of(2027, 6, 27, 7, 0, 0);
        ConfigurableClock.ClockSnapshot futureSnapshot = clock.setSimulatedTime(future);

        assertThat(futureSnapshot.simulated()).isTrue();
        assertThat(futureSnapshot.offset()).isPositive();
        assertThat(LocalDateTime.now(clock)).isEqualTo(future);

        LocalDateTime past = LocalDateTime.of(2025, 1, 15, 8, 30, 0);
        ConfigurableClock.ClockSnapshot pastSnapshot = clock.setSimulatedTime(past);

        assertThat(pastSnapshot.simulated()).isTrue();
        assertThat(pastSnapshot.offset()).isNegative();
        assertThat(LocalDateTime.now(clock)).isEqualTo(past);
    }

    @Test
    void advancesNaturallyWithBaseClockAfterSimulation() {
        MutableBaseClock baseClock = new MutableBaseClock(
                LocalDateTime.of(2026, 12, 16, 10, 0, 0).atZone(ConfigurableClock.GUATEMALA_ZONE).toInstant()
        );
        ConfigurableClock clock = new ConfigurableClock(baseClock);

        clock.setSimulatedTime(LocalDateTime.of(2027, 6, 27, 7, 0, 0));
        baseClock.advance(Duration.ofMinutes(45));

        assertThat(LocalDateTime.now(clock)).isEqualTo(LocalDateTime.of(2027, 6, 27, 7, 45, 0));
    }

    @Test
    void resetsBackToRealTime() {
        MutableBaseClock baseClock = new MutableBaseClock(
                LocalDateTime.of(2026, 12, 16, 10, 0, 0).atZone(ConfigurableClock.GUATEMALA_ZONE).toInstant()
        );
        ConfigurableClock clock = new ConfigurableClock(baseClock);

        clock.setSimulatedTime(LocalDateTime.of(2027, 6, 27, 18, 0, 0));
        baseClock.advance(Duration.ofMinutes(10));

        ConfigurableClock.ClockSnapshot resetSnapshot = clock.reset();

        assertThat(resetSnapshot.simulated()).isFalse();
        assertThat(resetSnapshot.offset()).isEqualTo(Duration.ZERO);
        assertThat(LocalDateTime.now(clock)).isEqualTo(LocalDateTime.of(2026, 12, 16, 10, 10, 0));
    }

    private static final class MutableBaseClock extends Clock {

        private Instant currentInstant;
        private final ZoneId zone;

        private MutableBaseClock(Instant initialInstant) {
            this(initialInstant, ConfigurableClock.GUATEMALA_ZONE);
        }

        private MutableBaseClock(Instant currentInstant, ZoneId zone) {
            this.currentInstant = currentInstant;
            this.zone = zone;
        }

        void advance(Duration duration) {
            this.currentInstant = this.currentInstant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            if (this.zone.equals(zone)) {
                return this;
            }
            return new MutableBaseClock(currentInstant, zone);
        }

        @Override
        public Instant instant() {
            return currentInstant;
        }
    }
}
