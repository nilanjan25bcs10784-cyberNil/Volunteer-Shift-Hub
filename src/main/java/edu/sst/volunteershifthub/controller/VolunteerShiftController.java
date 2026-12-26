package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPageResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.service.VolunteerShiftService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/listings")
public class VolunteerShiftController {

    /** 1 to 40 characters, not counting spaces around the tag. */
    private static final String TAG_PATTERN = "(?s)\\s*\\S(.{0,38}\\S)?\\s*";
    private static final String TAG_MESSAGE = "must have 1 to 40 characters after trimming";

    private final VolunteerShiftService service;

    public VolunteerShiftController(VolunteerShiftService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VolunteerShiftResponse create(@Valid @RequestBody VolunteerShiftCreateRequest request) {
        return service.create(request);
    }

    @GetMapping
    public VolunteerShiftPageResponse findAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.findAll(page, size);
    }

    @GetMapping("/{id}")
    public VolunteerShiftResponse findById(@PathVariable @Positive Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public VolunteerShiftResponse replace(@PathVariable @Positive Long id,
                                          @Valid @RequestBody VolunteerShiftReplaceRequest request) {
        return service.replace(id, request);
    }

    @PatchMapping("/{id}")
    public VolunteerShiftResponse patch(@PathVariable @Positive Long id,
                                        @Valid @RequestBody VolunteerShiftPatchRequest request) {
        return service.patch(id, request);
    }

    @GetMapping("/search")
    public VolunteerShiftPageResponse searchByTag(
            @RequestParam @Pattern(regexp = TAG_PATTERN, message = TAG_MESSAGE) String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.searchByTag(tag, page, size);
    }

    @GetMapping("/by-owner/{ownerId}")
    public VolunteerShiftPageResponse findByOwnerId(
            @PathVariable @Positive Long ownerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.findByOwnerId(ownerId, page, size);
    }
}
