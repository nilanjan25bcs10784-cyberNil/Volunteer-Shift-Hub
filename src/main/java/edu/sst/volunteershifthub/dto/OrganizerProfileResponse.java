package edu.sst.volunteershifthub.dto;

import java.util.List;

public record OrganizerProfileResponse(
        Long id,
        String name,
        String email,
        String description,
        List<String> tags) {
}
