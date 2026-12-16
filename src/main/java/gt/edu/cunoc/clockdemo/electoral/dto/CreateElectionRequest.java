package gt.edu.cunoc.clockdemo.electoral.dto;

import java.time.LocalDateTime;

public record CreateElectionRequest(
        String code,
        LocalDateTime partyRegistrationDeadline,
        LocalDateTime candidacyRegistrationDeadline,
        LocalDateTime voterRegistrationDeadline,
        LocalDateTime electionDayStart,
        LocalDateTime electionDayEnd
) {
}
