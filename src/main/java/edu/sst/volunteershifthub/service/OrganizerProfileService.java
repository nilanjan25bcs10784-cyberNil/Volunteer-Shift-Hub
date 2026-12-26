package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePageResponse;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.exception.DuplicateOrganizerProfileEmailException;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        profile.setName(request.name());
        profile.setEmail(normalizeEmail(request.email()));
        profile.setDescription(request.description());
        profile.setTags(Tags.normalize(request.tags()));
        return save(profile);
    }

    public OrganizerProfilePageResponse findAll(int page, int size) {
        return toPageResponse(Paging.fetch(page, size, repository::findAll));
    }

    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile profile = getProfile(id);
        requireEmailAvailable(request.email(), id);
        profile.setName(request.name());
        profile.setEmail(normalizeEmail(request.email()));
        profile.setDescription(request.description());
        profile.setTags(Tags.normalize(request.tags()));
        return save(profile);
    }

    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile profile = getProfile(id);
        if (request.getEmail() != null) {
            requireEmailAvailable(request.getEmail(), id);
            profile.setEmail(normalizeEmail(request.getEmail()));
        }
        if (request.getName() != null) {
            profile.setName(request.getName());
        }
        if (request.getDescription() != null) {
            profile.setDescription(request.getDescription());
        }
        if (request.getTags() != null) {
            profile.setTags(Tags.normalize(request.getTags()));
        }
        return save(profile);
    }

    public OrganizerProfilePageResponse searchByTag(String tag, int page, int size) {
        String searchTag = Tags.normalize(tag);
        return toPageResponse(Paging.fetch(page, size,
                pageable -> repository.findDistinctByTag(searchTag, pageable)));
    }

    private OrganizerProfile getProfile(Long id) {
        return repository.findById(id).orElseThrow(() -> new OrganizerProfileNotFoundException(id));
    }

    /** A profile may keep its own email, so its own ID is not a conflict. */
    private void requireEmailAvailable(String email, Long ownId) {
        repository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(ownId))
                .ifPresent(existing -> {
                    throw new DuplicateOrganizerProfileEmailException(existing.getEmail());
                });
    }

    private OrganizerProfileResponse save(OrganizerProfile profile) {
        try {
            return toResponse(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException e) {
            // Two requests can pass the check above together; the unique constraint stops the second.
            throw new DuplicateOrganizerProfileEmailException(profile.getEmail());
        }
    }

    private static String normalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }

    private OrganizerProfilePageResponse toPageResponse(Page<OrganizerProfile> page) {
        return new OrganizerProfilePageResponse(
                page.getContent().stream().map(this::toResponse).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                Paging.isFirst(page),
                Paging.isLast(page));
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
