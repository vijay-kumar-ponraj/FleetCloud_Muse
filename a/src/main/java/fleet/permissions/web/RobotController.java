package fleet.permissions.web;

import fleet.permissions.Constants;
import fleet.permissions.service.CreateRobotRequest;
import fleet.permissions.service.UpdateRobotRequest;
import fleet.permissions.service.CursorPage;
import fleet.permissions.service.RobotResponse;
import fleet.permissions.service.RobotService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Constants.API_V1 + "/robots")
public class RobotController {

    private final RobotService service;

    public RobotController(RobotService service) {
        this.service = service;
    }

    @GetMapping
    public CursorPage<RobotResponse> list(
            @RequestParam(required = false) @Size(max = Constants.MAX_CURSOR_LENGTH) String cursor,
            @RequestParam(defaultValue = "" + Constants.DEFAULT_PAGE_SIZE) @Min(Constants.MIN_PAGE_SIZE) @Max(Constants.MAX_PAGE_SIZE)
                    int limit) {
        return service.list(cursor, limit);
    }

    @GetMapping("/{id}")
    public RobotResponse get(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<RobotResponse> create(@RequestBody @Valid CreateRobotRequest request) {
        RobotResponse created = service.create(request);
        return ResponseEntity.created(URI.create(Constants.API_V1 + "/robots/" + request.id())).body(created);
    }

    @PatchMapping("/{id}")
    public RobotResponse update(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id, @RequestBody @Valid UpdateRobotRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id) {
        service.delete(id);
    }
}
