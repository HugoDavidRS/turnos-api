package io.github.hugodavidrs.turnos.professional;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProfessionalRepository extends JpaRepository<Professional, Long> {

    @Query("""
            select p from Professional p
            where p.active = true
              and (:specialty is null or lower(p.specialty) = lower(cast(:specialty as string)))
            """)
    Page<Professional> search(String specialty, Pageable pageable);

    @EntityGraph(attributePaths = "workingHours")
    @Query("select p from Professional p where p.id = :id")
    Optional<Professional> findWithHoursById(Long id);

    Optional<Professional> findByUserId(Long userId);
}
