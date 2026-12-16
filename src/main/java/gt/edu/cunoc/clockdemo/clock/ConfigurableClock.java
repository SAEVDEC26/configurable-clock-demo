package gt.edu.cunoc.clockdemo.clock;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Objects;

public class ConfigurableClock extends Clock {

    public static final ZoneId GUATEMALA_ZONE = ZoneId.of("America/Guatemala");

    private final Clock baseClock;
    private Clock delegate;
    private Duration offset;

    public ConfigurableClock() {
        this(Clock.system(GUATEMALA_ZONE));
    }

    public ConfigurableClock(Clock baseClock) {
        Objects.requireNonNull(baseClock, "baseClock must not be null");
        this.baseClock = baseClock.withZone(GUATEMALA_ZONE);
        this.delegate = this.baseClock;
        this.offset = Duration.ZERO;
    }

    public ClockSnapshot setSimulatedTime(LocalDateTime targetDateTime) {
        Objects.requireNonNull(targetDateTime, "targetDateTime must not be null");
        Instant nowReal = baseClock.instant();
        Instant targetInstant = targetDateTime.atZone(getZone()).toInstant();
        Duration newOffset = Duration.between(nowReal, targetInstant);
        this.delegate = Clock.offset(baseClock, newOffset);
        this.offset = newOffset;
        return buildSnapshot(newOffset, nowReal);
    }

    public ClockSnapshot reset() {
        this.delegate = baseClock;
        this.offset = Duration.ZERO;
        return buildSnapshot(Duration.ZERO, baseClock.instant());
    }

    public ClockSnapshot snapshot() {
        return buildSnapshot(this.offset, baseClock.instant());
    }

    private ClockSnapshot buildSnapshot(Duration currentOffset, Instant realInstant) {
        Instant appInstant = realInstant.plus(currentOffset);
        return new ClockSnapshot(
                ZonedDateTime.ofInstant(appInstant, getZone()),
                ZonedDateTime.ofInstant(realInstant, getZone()),
                getZone(),
                currentOffset,
                !currentOffset.isZero()
        );
    }

    @Override
    public ZoneId getZone() {
        return baseClock.getZone();
    }

    @Override
    public Clock withZone(ZoneId zone) {
        Objects.requireNonNull(zone, "zone must not be null");
        return delegate.withZone(zone);
    }

    @Override
    public Instant instant() {
        return delegate.instant();
    }

    public record ClockSnapshot(
            ZonedDateTime applicationTime,
            ZonedDateTime realTime,
            ZoneId zone,
            Duration offset,
            boolean simulated
    ) {
    }
}
