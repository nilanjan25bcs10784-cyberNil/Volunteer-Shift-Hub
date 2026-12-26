package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.OrganizerProfile;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizerProfileRepository extends JpaRepository<OrganizerProfile, Long> {

    Optional<OrganizerProfile> findByEmailIgnoreCase(String email);

    @Query(value = "select distinct p from OrganizerProfile p join p.tags t where lower(t) = lower(:tag)",
            countQuery = "select count(distinct p) from OrganizerProfile p join p.tags t where lower(t) = lower(:tag)")
    Page<OrganizerProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
