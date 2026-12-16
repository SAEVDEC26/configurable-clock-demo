package gt.edu.cunoc.clockdemo.electoral.controller;

import gt.edu.cunoc.clockdemo.electoral.dto.CreateElectionRequest;
import gt.edu.cunoc.clockdemo.electoral.service.ElectionService;
import gt.edu.cunoc.clockdemo.electoral.service.ElectionService.ElectionDetail;
import gt.edu.cunoc.clockdemo.electoral.service.ElectionService.StepResult;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/elections")
public class ElectoralFlowController {

    private final ElectionService elections;

    public ElectoralFlowController(ElectionService elections) {
        this.elections = elections;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StepResult create(@RequestBody CreateElectionRequest request) {
        return elections.createElection(request);
    }

    @GetMapping("/{code}")
    public ElectionDetail get(@PathVariable String code) {
        return elections.getElection(code);
    }

    @PostMapping("/{code}/parties")
    @ResponseStatus(HttpStatus.CREATED)
    public StepResult registerParty(@PathVariable String code) {
        return elections.registerParty(code);
    }

    @PostMapping("/{code}/candidacies")
    @ResponseStatus(HttpStatus.CREATED)
    public StepResult registerCandidacy(@PathVariable String code) {
        return elections.registerCandidacy(code);
    }

    @PostMapping("/{code}/schedule")
    public StepResult schedule(@PathVariable String code) {
        return elections.schedule(code);
    }

    @PostMapping("/{code}/voters")
    @ResponseStatus(HttpStatus.CREATED)
    public StepResult enrollVoter(@PathVariable String code) {
        return elections.enrollVoter(code);
    }

    @PostMapping("/{code}/open")
    public StepResult open(@PathVariable String code) {
        return elections.open(code);
    }

    @PostMapping("/{code}/votes")
    @ResponseStatus(HttpStatus.CREATED)
    public StepResult castVote(@PathVariable String code) {
        return elections.castVote(code);
    }

    @PostMapping("/{code}/close")
    public StepResult close(@PathVariable String code) {
        return elections.close(code);
    }

    @PostMapping("/{code}/publish")
    public StepResult publish(@PathVariable String code) {
        return elections.publish(code);
    }
}
