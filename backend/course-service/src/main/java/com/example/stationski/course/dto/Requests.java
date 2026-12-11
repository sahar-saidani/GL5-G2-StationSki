package com.example.stationski.course.dto;

import com.example.stationski.course.entities.Course;
import com.example.stationski.course.entities.Instructor;
import com.example.stationski.course.entities.Support;
import com.example.stationski.course.entities.TypeCourse;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import lombok.Getter;
import lombok.Setter;

public final class Requests {
    private Requests() { }

    @Getter @Setter
    public static class Availability {
        private DayOfWeek dayOfWeek;
        private LocalTime startTime;
        private LocalTime endTime;
        private LocalDate validFrom;
        private LocalDate validUntil;
    }

    @Getter @Setter
    public static class Slot {
        private Long courseId;
        private Long instructorId;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer maxCapacity;
    }

    @Getter @Setter
    public static class CourseInput {
        private Long numCourse;
        private int level;
        private TypeCourse typeCourse;
        private Support support;
        private Float price;
        private int timeSlot;

        public Course toEntity() {
            Course course = new Course();
            course.setNumCourse(numCourse);
            course.setLevel(level);
            course.setTypeCourse(typeCourse);
            course.setSupport(support);
            course.setPrice(price);
            course.setTimeSlot(timeSlot);
            return course;
        }
    }

    @Getter @Setter
    public static class InstructorInput {
        private Long numInstructor;
        private String firstName;
        private String lastName;
        private LocalDate dateOfHire;

        public Instructor toEntity() {
            Instructor instructor = new Instructor();
            instructor.setNumInstructor(numInstructor);
            instructor.setFirstName(firstName);
            instructor.setLastName(lastName);
            instructor.setDateOfHire(dateOfHire);
            return instructor;
        }
    }
}
