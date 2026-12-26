package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPageResponse;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.exception.OrganizerProfileNotFoundException;
import edu.sst.volunteershifthub.exception.VolunteerShiftNotFoundException;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VolunteerShiftService {

    private final VolunteerShiftRepository shiftRepository;
    private final OrganizerProfileRepository profileRepository;

    public VolunteerShiftService(VolunteerShiftRepository shiftRepository,
                                 OrganizerProfileRepository profileRepository) {
        this.shiftRepository = shiftRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        VolunteerShift shift = new VolunteerShift();
        shift.setOwner(getOwner(request.ownerId()));
        shift.setTitle(request.title());
        shift.setDescription(request.description());
        shift.setTags(Tags.normalize(request.tags()));
        return toResponse(shiftRepository.save(shift));
    }

    public VolunteerShiftPageResponse findAll(int page, int size) {
        return toPageResponse(Paging.fetch(page, size, shiftRepository::findAll));
    }

    public VolunteerShiftResponse findById(Long id) {
        return toResponse(getShift(id));
    }

    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        VolunteerShift shift = getShift(id);
        shift.setOwner(getOwner(request.ownerId()));
        shift.setTitle(request.title());
        shift.setDescription(request.description());
        shift.setTags(Tags.normalize(request.tags()));
        return toResponse(shiftRepository.save(shift));
    }

    @Transactional
    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        VolunteerShift shift = getShift(id);
        if (request.getOwnerId() != null) {
            shift.setOwner(getOwner(request.getOwnerId()));
        }
        if (request.getTitle() != null) {
            shift.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            shift.setDescription(request.getDescription());
        }
        if (request.getTags() != null) {
            shift.setTags(Tags.normalize(request.getTags()));
        }
        return toResponse(shiftRepository.save(shift));
    }

    public VolunteerShiftPageResponse searchByTag(String tag, int page, int size) {
        String searchTag = Tags.normalize(tag);
        return toPageResponse(Paging.fetch(page, size,
                pageable -> shiftRepository.findDistinctByTag(searchTag, pageable)));
    }

    public VolunteerShiftPageResponse findByOwnerId(Long ownerId, int page, int size) {
        getOwner(ownerId);
        return toPageResponse(Paging.fetch(page, size,
                pageable -> shiftRepository.findByOwner_Id(ownerId, pageable)));
    }

    private VolunteerShift getShift(Long id) {
        return shiftRepository.findById(id).orElseThrow(() -> new VolunteerShiftNotFoundException(id));
    }

    private OrganizerProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId).orElseThrow(() -> new OrganizerProfileNotFoundException(ownerId));
    }

    private VolunteerShiftPageResponse toPageResponse(Page<VolunteerShift> page) {
        return new VolunteerShiftPageResponse(
                page.getContent().stream().map(this::toResponse).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                Paging.isFirst(page),
                Paging.isLast(page));
    }

    private VolunteerShiftResponse toResponse(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                shift.getTags().stream().sorted().toList(),
                shift.getOwner().getId());
    }
}
