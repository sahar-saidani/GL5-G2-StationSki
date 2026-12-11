package com.example.stationski.registration.repositories;

import com.example.stationski.registration.entities.Registration;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface IRegistrationRepository extends JpaRepository<Registration, Long> {
    List<Registration> findBySkierId(Long skierId);

    List<Registration> findByCourseId(Long courseId);

    List<Registration> findBySlotId(Long slotId);

    long countBySlotIdAndCancelledFalse(Long slotId);

    boolean existsBySkierId(Long skierId);

    boolean existsByCourseId(Long courseId);

    boolean existsBySlotId(Long slotId);

    /** Pour chaque skieur, nombre d'inscriptions actives, du plus actif au moins actif. */
    @Query("select r.skierId, count(r) from Registration r where r.cancelled = false "
            + "group by r.skierId order by count(r) desc, r.skierId asc")
    List<Object[]> activityBySkier();

    @Query("select distinct r.numWeek from Registration r "
            + "where r.courseId in :courseIds and r.cancelled = false order by r.numWeek")
    List<Integer> distinctWeeks(@Param("courseIds") Collection<Long> courseIds);
}
