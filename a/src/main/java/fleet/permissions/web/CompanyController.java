package fleet.permissions.web;

import fleet.permissions.Constants;
import fleet.permissions.service.CreateCompanyRequest;
import fleet.permissions.service.RenameRequest;
import fleet.permissions.service.CursorPage;
import fleet.permissions.service.CompanyResponse;
import fleet.permissions.service.CompanyService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Constants.API_V1 + "/companies")
public class CompanyController {

    private final CompanyService service;

    public CompanyController(CompanyService service) {
        this.service = service;
    }

    @GetMapping
    public CursorPage<CompanyResponse> list(
            @RequestParam(required = false) @Size(max = Constants.MAX_CURSOR_LENGTH) String cursor,
            @RequestParam(defaultValue = "" + Constants.DEFAULT_PAGE_SIZE) @Min(Constants.MIN_PAGE_SIZE) @Max(Constants.MAX_PAGE_SIZE)
                    int limit) {
        return service.list(cursor, limit);
    }

    @GetMapping("/{id}")
    public CompanyResponse get(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<CompanyResponse> create(@RequestBody @Valid CreateCompanyRequest request) {
        CompanyResponse created = service.create(request);
        return ResponseEntity.created(URI.create(Constants.API_V1 + "/companies/" + request.id())).body(created);
    }

    @PatchMapping("/{id}")
    public CompanyResponse rename(@PathVariable @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id, @RequestBody @Valid RenameRequest request) {
        return service.rename(id, request);
    }
}
