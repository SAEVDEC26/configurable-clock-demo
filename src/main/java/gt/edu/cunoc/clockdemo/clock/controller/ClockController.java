package gt.edu.cunoc.clockdemo.clock.controller;

import gt.edu.cunoc.clockdemo.clock.ConfigurableClock;
import gt.edu.cunoc.clockdemo.clock.dto.ClockStatusResponse;
import gt.edu.cunoc.clockdemo.clock.dto.SetClockRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clock")
public class ClockController {

    private final ConfigurableClock clock;

    public ClockController(ConfigurableClock clock) {
        this.clock = clock;
    }

    @GetMapping
    public ClockStatusResponse status() {
        return ClockStatusResponse.from(clock.snapshot());
    }

    @PutMapping
    public ClockStatusResponse setTime(@Valid @RequestBody SetClockRequest request) {
        return ClockStatusResponse.from(clock.setSimulatedTime(request.dateTime()));
    }

    @PostMapping("/reset")
    public ClockStatusResponse reset() {
        return ClockStatusResponse.from(clock.reset());
    }
}
