package com.example.stationski.course.repositories;

import com.example.stationski.course.entities.PlanningSlot;
import com.example.stationski.course.entities.SlotStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PlanningSlotRepository extends JpaRepository<PlanningSlot, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from PlanningSlot s where s.id = :id")
    Optional<PlanningSlot> lockById(@Param("id") Long id);

    boolean existsByCourse_NumCourse(Long id);

    boolean existsByInstructor_NumInstructor(Long id);

    boolean existsByCourse_NumCourseAndInstructor_NumInstructorAndStatusNotAndEndTimeAfter(
            Long courseId, Long instructorId, SlotStatus status, LocalDateTime after);
}
