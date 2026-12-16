package gt.edu.cunoc.clockdemo.clock.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record SetClockRequest(
        @NotNull(message = "dateTime es obligatorio (formato ISO-8601, ej. 2027-06-27T07:00:00)")
        LocalDateTime dateTime
) {
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public static SetClockRequest fromJson(@JsonProperty("dateTime") String dateTime) {
        // Parse the original value so a supplied UTC suffix cannot be discarded.
        return new SetClockRequest(dateTime == null ? null : LocalDateTime.parse(dateTime));
    }
}
