package gt.edu.cunoc.clockdemo.electoral.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.clockdemo.clock.ConfigurableClock;
import gt.edu.cunoc.clockdemo.electoral.dto.CreateElectionRequest;
import gt.edu.cunoc.clockdemo.electoral.exception.BusinessRuleException;
import gt.edu.cunoc.clockdemo.electoral.service.ElectionService.Phase;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ElectoralFlowUnitTest {

    private static final String CODE = "demo-2027";
    private static final Instant BASE = Instant.parse("2026-12-16T16:00:00Z");

    private final ConfigurableClock clock = new ConfigurableClock(Clock.fixed(BASE, ZoneOffset.UTC));
    private final ElectionService elections = new ElectionService(clock);
    private final CreateElectionRequest request = new CreateElectionRequest(
            CODE,
            at("2027-01-31T23:59:59"),
            at("2027-02-28T23:59:59"),
            at("2027-05-31T23:59:59"),
            at("2027-06-27T07:00:00"),
            at("2027-06-27T18:00:00")
    );

    @Test
    void enforcesDeadlinesAndTraversesEveryPhase() {
        assertThat(elections.createElection(request).phase()).isEqualTo(Phase.CONFIGURACION);
        rejected(() -> elections.enrollVoter(CODE));

        goTo(request.partyRegistrationDeadline());
        assertThat(elections.registerParty(CODE).action()).isEqualTo("party-registered");
        goTo(request.partyRegistrationDeadline().plusNanos(1));
        rejected(() -> elections.registerParty(CODE));

        goTo(request.candidacyRegistrationDeadline());
        assertThat(elections.registerCandidacy(CODE).action()).isEqualTo("candidacy-registered");
        rejected(() -> elections.schedule(CODE));

        goTo(request.candidacyRegistrationDeadline().plusNanos(1));
        rejected(() -> elections.registerCandidacy(CODE));
        assertThat(elections.schedule(CODE).phase()).isEqualTo(Phase.PROGRAMADA);

        goTo(request.voterRegistrationDeadline());
        assertThat(elections.enrollVoter(CODE).action()).isEqualTo("voter-enrolled");
        goTo(request.voterRegistrationDeadline().plusNanos(1));
        rejected(() -> elections.enrollVoter(CODE));

        goTo(request.electionDayStart().minusNanos(1));
        rejected(() -> elections.open(CODE));
        rejected(() -> elections.castVote(CODE));

        goTo(request.electionDayStart());
        assertThat(elections.open(CODE).phase()).isEqualTo(Phase.ABIERTA);
        rejected(() -> elections.publish(CODE));

        goTo(request.electionDayEnd().minusNanos(1));
        assertThat(elections.castVote(CODE).action()).isEqualTo("vote-cast");
        rejected(() -> elections.close(CODE));

        goTo(request.electionDayEnd());
        rejected(() -> elections.castVote(CODE));
        assertThat(elections.close(CODE).phase()).isEqualTo(Phase.CERRADA);
        assertThat(elections.publish(CODE).phase()).isEqualTo(Phase.PUBLICADA);

        assertThat(clock.reset().simulated()).isFalse();
        assertThat(clock.instant()).isEqualTo(BASE);
    }

    @Test
    void rejectsUnorderedDatesWithoutReservingCode() {
        var unordered = new CreateElectionRequest(
                CODE,
                request.partyRegistrationDeadline(),
                request.candidacyRegistrationDeadline(),
                request.electionDayStart(),
                request.voterRegistrationDeadline(),
                request.electionDayEnd()
        );

        rejected(() -> elections.createElection(unordered));
        assertThat(elections.createElection(request).phase()).isEqualTo(Phase.CONFIGURACION);
    }

    private void goTo(LocalDateTime time) {
        clock.setSimulatedTime(time);
    }

    private static LocalDateTime at(String value) {
        return LocalDateTime.parse(value);
    }

    private static void rejected(Runnable operation) {
        assertThatThrownBy(operation::run).isInstanceOf(BusinessRuleException.class);
    }
}
