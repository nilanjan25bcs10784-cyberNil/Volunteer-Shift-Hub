package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class OrganizerProfileService {

    private final OrganizerProfileRepository repository;

    public OrganizerProfileService(OrganizerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        requireEmailAvailable(request.email(), null);
        OrganizerProfile profile = new OrganizerProfile();
        profile.setName(request.name().trim());
        profile.setEmail(normalizeEmail(request.email()));
        profile.setDescription(request.description().trim());
        profile.setTags(Tags.normalize(request.tags()));
        return save(profile);
    }

    public List<OrganizerProfileResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile profile = getProfile(id);
        requireEmailAvailable(request.email(), id);
        profile.setName(request.name().trim());
        profile.setEmail(normalizeEmail(request.email()));
        profile.setDescription(request.description().trim());
        profile.setTags(Tags.normalize(request.tags()));
        return save(profile);
    }

    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile profile = getProfile(id);
        if (request.email() != null) {
            requireEmailAvailable(request.email(), id);
            profile.setEmail(normalizeEmail(request.email()));
        }
        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.description() != null) {
            profile.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            profile.setTags(Tags.normalize(request.tags()));
        }
        return save(profile);
    }

    public List<OrganizerProfileResponse> searchByTag(String tag) {
        return repository.findDistinctByTag(Tags.requireSearchTag(tag)).stream().map(this::toResponse).toList();
    }

    private OrganizerProfile getProfile(Long id) {
        return repository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organizer profile " + id + " not found"));
    }

    /** A profile may keep its own email, so its own ID is not a conflict. */
    private void requireEmailAvailable(String email, Long ownId) {
        repository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(ownId))
                .ifPresent(existing -> {
                    throw emailConflict();
                });
    }

    private OrganizerProfileResponse save(OrganizerProfile profile) {
        try {
            return toResponse(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException e) {
            // Two requests can pass the check above together; the unique constraint stops the second.
            throw emailConflict();
        }
    }

    private static ResponseStatusException emailConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use");
    }

    private static String normalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile profile) {
        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                profile.getTags().stream().sorted().toList());
    }
}
