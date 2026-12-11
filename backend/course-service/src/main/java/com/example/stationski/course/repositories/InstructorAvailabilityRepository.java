package com.example.stationski.course.repositories;

import com.example.stationski.course.entities.InstructorAvailability;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InstructorAvailabilityRepository extends JpaRepository<InstructorAvailability, Long> {
    List<InstructorAvailability> findByInstructor_NumInstructor(Long id);

    boolean existsByInstructor_NumInstructor(Long id);
}
