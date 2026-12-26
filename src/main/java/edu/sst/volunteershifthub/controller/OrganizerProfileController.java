package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.service.OrganizerProfileService;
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
@RequestMapping("/api/profiles")
public class OrganizerProfileController {

    /** 1 to 40 characters, not counting spaces around the tag. */
    private static final String TAG_PATTERN = "(?s)\\s*\\S(.{0,38}\\S)?\\s*";
    private static final String TAG_MESSAGE = "must have 1 to 40 characters after trimming";

    private final OrganizerProfileService service;

    public OrganizerProfileController(OrganizerProfileService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrganizerProfileResponse create(@Valid @RequestBody OrganizerProfileCreateRequest request) {
        return service.create(request);
    }

    @GetMapping
    public OrganizerProfilePageResponse findAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.findAll(page, size);
    }

    @GetMapping("/{id}")
    public OrganizerProfileResponse findById(@PathVariable @Positive Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public OrganizerProfileResponse replace(@PathVariable @Positive Long id,
                                            @Valid @RequestBody OrganizerProfileReplaceRequest request) {
        return service.replace(id, request);
    }

    @PatchMapping("/{id}")
    public OrganizerProfileResponse patch(@PathVariable @Positive Long id,
                                          @Valid @RequestBody OrganizerProfilePatchRequest request) {
        return service.patch(id, request);
    }

    @GetMapping("/search")
    public OrganizerProfilePageResponse searchByTag(
            @RequestParam @Pattern(regexp = TAG_PATTERN, message = TAG_MESSAGE) String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.searchByTag(tag, page, size);
    }
}
