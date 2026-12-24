package fleet.releases.web;

import fleet.releases.Constants;
import fleet.releases.service.CreateReleaseRequest;
import fleet.releases.service.ReleaseRegistry;
import fleet.releases.service.ReleaseResponse;
import fleet.releases.service.ReleaseStateRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constants.API_V1)
public class ReleaseController {

    private final ReleaseRegistry registry;

    public ReleaseController(ReleaseRegistry registry) {
        this.registry = registry;
    }

    @PostMapping("/releases")
    public ResponseEntity<ReleaseResponse> create(@RequestBody @Valid CreateReleaseRequest request) {
        ReleaseResponse created = registry.create(request);
        return ResponseEntity.created(URI.create(Constants.API_V1 + "/releases/" + request.id())).body(created);
    }

    @GetMapping("/releases/{id}")
    public ReleaseResponse get(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id) {
        return registry.get(id);
    }

    /** On AWS a robot reports this itself. Locally, an admin does it in its place. */
    @PutMapping("/robots/{robotId}/release-state")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setReleaseState(
            @PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String robotId,
            @RequestBody @Valid ReleaseStateRequest request) {
        registry.setReleaseState(robotId, request);
    }
}
