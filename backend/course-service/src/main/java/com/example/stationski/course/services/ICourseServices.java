package com.example.stationski.course.services;

import com.example.stationski.course.entities.Course;
import com.example.stationski.course.entities.Instructor;
import com.example.stationski.course.entities.Support;
import com.example.stationski.course.entities.TypeCourse;
import java.util.List;
import java.util.Map;

public interface ICourseServices {
    void removeCourse(Long id);

    List<Course> search(TypeCourse type, Support support, Integer level);

    /** Données détenues par registration-service. */
    List<Map<String, Object>> registrations(Long id);

    long participants(Long id);

    List<Instructor> instructors(Long id);

    List<Course> retrieveAllCourses();

    Course addCourse(Course course);

    Course updateCourse(Course course);

    Course retrieveCourse(Long numCourse);
}
