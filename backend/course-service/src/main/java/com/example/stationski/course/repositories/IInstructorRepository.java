package com.example.stationski.course.repositories;

import com.example.stationski.course.entities.Instructor;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface IInstructorRepository extends JpaRepository<Instructor, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Instructor i where i.numInstructor = :id")
    Optional<Instructor> lockById(@Param("id") Long id);

    List<Instructor> findByCourses_NumCourse(Long courseId);
}
