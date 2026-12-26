package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record OrganizerProfileReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> tags) {

    public OrganizerProfileReplaceRequest {
        name = Trim.text(name);
        description = Trim.text(description);
        tags = Trim.all(tags);
    }
}
