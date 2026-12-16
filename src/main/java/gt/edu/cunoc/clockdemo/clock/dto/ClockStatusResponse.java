package gt.edu.cunoc.clockdemo.clock.dto;

import gt.edu.cunoc.clockdemo.clock.ConfigurableClock;
import java.time.ZonedDateTime;

public record ClockStatusResponse(
        ZonedDateTime applicationTime,
        ZonedDateTime realTime,
        String zone,
        String offset,
        long offsetSeconds,
        boolean simulated
) {
    public static ClockStatusResponse from(ConfigurableClock.ClockSnapshot snapshot) {
        return new ClockStatusResponse(
                snapshot.applicationTime(),
                snapshot.realTime(),
                snapshot.zone().getId(),
                snapshot.offset().toString(),
                snapshot.offset().toSeconds(),
                snapshot.simulated()
        );
    }
}
