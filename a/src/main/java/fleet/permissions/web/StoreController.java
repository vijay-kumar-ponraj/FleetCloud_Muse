package fleet.permissions.web;

import fleet.permissions.Constants;
import fleet.permissions.service.CreateStoreRequest;
import fleet.permissions.service.RenameRequest;
import fleet.permissions.service.CursorPage;
import fleet.permissions.service.StoreResponse;
import fleet.permissions.service.StoreService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Constants.API_V1 + "/stores")
public class StoreController {

    private final StoreService service;

    public StoreController(StoreService service) {
        this.service = service;
    }

    @GetMapping
    public CursorPage<StoreResponse> list(
            @RequestParam(required = false) @Size(max = Constants.MAX_CURSOR_LENGTH) String cursor,
            @RequestParam(defaultValue = "" + Constants.DEFAULT_PAGE_SIZE) @Min(Constants.MIN_PAGE_SIZE) @Max(Constants.MAX_PAGE_SIZE)
                    int limit) {
        return service.list(cursor, limit);
    }

    @GetMapping("/{id}")
    public StoreResponse get(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<StoreResponse> create(@RequestBody @Valid CreateStoreRequest request) {
        StoreResponse created = service.create(request);
        return ResponseEntity.created(URI.create(Constants.API_V1 + "/stores/" + request.id())).body(created);
    }

    @PatchMapping("/{id}")
    public StoreResponse rename(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id, @RequestBody @Valid RenameRequest request) {
        return service.rename(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id) {
        service.delete(id);
    }
}
