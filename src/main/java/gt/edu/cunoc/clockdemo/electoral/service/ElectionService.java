package gt.edu.cunoc.clockdemo.electoral.service;

import gt.edu.cunoc.clockdemo.electoral.dto.CreateElectionRequest;
import gt.edu.cunoc.clockdemo.electoral.exception.BusinessRuleException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ElectionService {

    public enum Phase {
        CONFIGURACION, PROGRAMADA, ABIERTA, CERRADA, PUBLICADA
    }

    public record StepResult(String code, Phase phase, String action, LocalDateTime timestamp) {
    }

    public record ElectionDetail(
            String code,
            Phase phase,
            LocalDateTime partyRegistrationDeadline,
            LocalDateTime candidacyRegistrationDeadline,
            LocalDateTime voterRegistrationDeadline,
            LocalDateTime electionDayStart,
            LocalDateTime electionDayEnd
    ) {
    }

    private final Clock clock;
    private final Map<String, ElectionState> elections = new HashMap<>();

    public ElectionService(Clock clock) {
        this.clock = clock;
    }

    public StepResult createElection(CreateElectionRequest request) {
        if (request == null || request.code() == null || request.code().isBlank()) {
            throw BusinessRuleException.badRequest("Election code is required.");
        }
        validateDates(request);

        if (elections.containsKey(request.code())) {
            throw BusinessRuleException.conflict("The election code is already in use.");
        }
        var state = new ElectionState(request);
        elections.put(request.code(), state);
        return new StepResult(request.code(), state.phase, "created", LocalDateTime.now(clock));
    }

    public ElectionDetail getElection(String code) {
        ElectionState state = findElection(code);
        return new ElectionDetail(
                code,
                state.phase,
                state.dates.partyRegistrationDeadline(),
                state.dates.candidacyRegistrationDeadline(),
                state.dates.voterRegistrationDeadline(),
                state.dates.electionDayStart(),
                state.dates.electionDayEnd()
        );
    }

    public StepResult registerParty(String code) {
        ElectionState state = findElection(code);
        state.requirePhase(Phase.CONFIGURACION);
        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isAfter(state.dates.partyRegistrationDeadline())) {
            throw BusinessRuleException.conflict("The party registration deadline has passed.");
        }
        return new StepResult(code, state.phase, "party-registered", now);
    }

    public StepResult registerCandidacy(String code) {
        ElectionState state = findElection(code);
        state.requirePhase(Phase.CONFIGURACION);
        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isAfter(state.dates.candidacyRegistrationDeadline())) {
            throw BusinessRuleException.conflict("The candidacy registration deadline has passed.");
        }
        return new StepResult(code, state.phase, "candidacy-registered", now);
    }

    public StepResult schedule(String code) {
        ElectionState state = findElection(code);
        state.requirePhase(Phase.CONFIGURACION);
        LocalDateTime now = LocalDateTime.now(clock);
        if (!now.isAfter(state.dates.candidacyRegistrationDeadline())) {
            throw BusinessRuleException.conflict("Scheduling requires the candidacy deadline to have passed.");
        }
        state.phase = Phase.PROGRAMADA;
        return new StepResult(code, state.phase, "scheduled", now);
    }

    public StepResult enrollVoter(String code) {
        ElectionState state = findElection(code);
        state.requirePhase(Phase.PROGRAMADA);
        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isAfter(state.dates.voterRegistrationDeadline())) {
            throw BusinessRuleException.conflict("The voter registration deadline has passed.");
        }
        return new StepResult(code, state.phase, "voter-enrolled", now);
    }

    public StepResult open(String code) {
        ElectionState state = findElection(code);
        state.requirePhase(Phase.PROGRAMADA);
        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isBefore(state.dates.electionDayStart())) {
            throw BusinessRuleException.conflict("The election day has not started.");
        }
        state.phase = Phase.ABIERTA;
        return new StepResult(code, state.phase, "opened", now);
    }

    public StepResult castVote(String code) {
        ElectionState state = findElection(code);
        state.requirePhase(Phase.ABIERTA);
        LocalDateTime now = LocalDateTime.now(clock);
        if (!now.isBefore(state.dates.electionDayEnd())) {
            throw BusinessRuleException.conflict("The election day has ended.");
        }
        return new StepResult(code, state.phase, "vote-cast", now);
    }

    public StepResult close(String code) {
        ElectionState state = findElection(code);
        state.requirePhase(Phase.ABIERTA);
        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isBefore(state.dates.electionDayEnd())) {
            throw BusinessRuleException.conflict("The election day has not ended.");
        }
        state.phase = Phase.CERRADA;
        return new StepResult(code, state.phase, "closed", now);
    }

    public StepResult publish(String code) {
        ElectionState state = findElection(code);
        state.requirePhase(Phase.CERRADA);
        state.phase = Phase.PUBLICADA;
        return new StepResult(code, state.phase, "published", LocalDateTime.now(clock));
    }

    private ElectionState findElection(String code) {
        ElectionState state = elections.get(code);
        if (state == null) {
            throw BusinessRuleException.badRequest("Unknown election code.");
        }
        return state;
    }

    private void validateDates(CreateElectionRequest r) {
        boolean missing = r.partyRegistrationDeadline() == null
                || r.candidacyRegistrationDeadline() == null
                || r.voterRegistrationDeadline() == null
                || r.electionDayStart() == null
                || r.electionDayEnd() == null;

        if (missing
                || !r.partyRegistrationDeadline().isBefore(r.candidacyRegistrationDeadline())
                || !r.candidacyRegistrationDeadline().isBefore(r.voterRegistrationDeadline())
                || !r.voterRegistrationDeadline().isBefore(r.electionDayStart())
                || !r.electionDayStart().isBefore(r.electionDayEnd())) {
            throw BusinessRuleException.badRequest("Calendar milestones must be present and strictly chronological.");
        }
    }

    private static final class ElectionState {
        private final CreateElectionRequest dates;
        private Phase phase = Phase.CONFIGURACION;

        private ElectionState(CreateElectionRequest dates) {
            this.dates = dates;
        }

        private void requirePhase(Phase expected) {
            if (phase != expected) {
                throw BusinessRuleException.conflict("This operation requires the election phase " + expected + ".");
            }
        }
    }
}
