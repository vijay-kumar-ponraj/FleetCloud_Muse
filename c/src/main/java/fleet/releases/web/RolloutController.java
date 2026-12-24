package fleet.releases.web;

import fleet.releases.Constants;
import fleet.releases.service.CreateRolloutRequest;
import fleet.releases.service.DownloadPage;
import fleet.releases.service.ResultRequest;
import fleet.releases.service.RolloutResponse;
import fleet.releases.service.RolloutRobotPage;
import fleet.releases.service.RolloutRobotResponse;
import fleet.releases.service.RolloutService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constants.API_V1 + "/rollouts")
public class RolloutController {

    private final RolloutService service;

    public RolloutController(RolloutService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<RolloutResponse> create(@RequestBody @Valid CreateRolloutRequest request) {
        RolloutResponse created = service.create(request);
        return ResponseEntity.created(URI.create(Constants.API_V1 + "/rollouts/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public RolloutResponse get(@PathVariable @Positive long id) {
        return service.get(id);
    }

    @PostMapping("/{id}/stop")
    public RolloutResponse stop(@PathVariable @Positive long id) {
        return service.stop(id);
    }

    @GetMapping("/{id}/robots")
    public RolloutRobotPage robots(
            @PathVariable @Positive long id,
            @RequestParam(required = false) @Size(max = Constants.MAX_CURSOR_LENGTH) String cursor,
            @RequestParam(defaultValue = "" + Constants.DEFAULT_PAGE_SIZE)
                    @Min(Constants.MIN_PAGE_SIZE) @Max(Constants.MAX_PAGE_SIZE) int limit) {
        return service.robots(id, cursor, limit);
    }

    /** The files a robot needs, given only while it may download. */
    @GetMapping("/{id}/robots/{robotId}/files")
    public DownloadPage files(
            @PathVariable @Positive long id,
            @PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String robotId,
            @RequestParam(required = false) @Size(max = Constants.MAX_CURSOR_LENGTH) String cursor,
            @RequestParam(defaultValue = "" + Constants.DEFAULT_PAGE_SIZE)
                    @Min(Constants.MIN_PAGE_SIZE) @Max(Constants.MAX_PAGE_SIZE) int limit) {
        return service.files(id, robotId, cursor, limit);
    }

    @PostMapping("/{id}/robots/{robotId}/result")
    public RolloutRobotResponse report(
            @PathVariable @Positive long id,
            @PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String robotId,
            @RequestBody @Valid ResultRequest result) {
        return service.report(id, robotId, result);
    }
}
