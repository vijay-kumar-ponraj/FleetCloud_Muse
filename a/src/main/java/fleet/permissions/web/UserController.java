package fleet.permissions.web;

import fleet.permissions.Constants;
import fleet.permissions.service.AssignmentsRequest;
import fleet.permissions.service.CreateUserRequest;
import fleet.permissions.service.UpdateUserRequest;
import fleet.permissions.service.CursorPage;
import fleet.permissions.service.UserResponse;
import fleet.permissions.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Constants.API_V1 + "/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public CursorPage<UserResponse> list(
            @RequestParam(required = false) @Size(max = Constants.MAX_CURSOR_LENGTH) String cursor,
            @RequestParam(defaultValue = "" + Constants.DEFAULT_PAGE_SIZE) @Min(Constants.MIN_PAGE_SIZE) @Max(Constants.MAX_PAGE_SIZE)
                    int limit) {
        return service.list(cursor, limit);
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@RequestBody @Valid CreateUserRequest request) {
        UserResponse created = service.create(request);
        return ResponseEntity.created(URI.create(Constants.API_V1 + "/users/" + request.id())).body(created);
    }

    @PatchMapping("/{id}")
    public UserResponse update(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id, @RequestBody @Valid UpdateUserRequest request) {
        return service.update(id, request);
    }

    @PutMapping("/{id}/assignments")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assign(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id, @RequestBody @Valid AssignmentsRequest request) {
        service.assign(id, request);
    }
}
