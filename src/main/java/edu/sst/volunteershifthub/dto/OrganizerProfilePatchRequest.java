package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Every field is optional. A field that is missing or null keeps its current value. */
public record OrganizerProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 120) String name,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Email @Size(max = 254) String email,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 1000) String description,
        @Size(min = 1, message = "must not be empty") List<@NotBlank @Size(max = 50) String> tags) {
}
