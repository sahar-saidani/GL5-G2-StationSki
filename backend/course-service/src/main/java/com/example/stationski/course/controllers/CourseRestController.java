package com.example.stationski.course.controllers;

import com.example.stationski.course.dto.Requests;
import com.example.stationski.course.entities.Course;
import com.example.stationski.course.entities.Instructor;
import com.example.stationski.course.entities.Support;
import com.example.stationski.course.entities.TypeCourse;
import com.example.stationski.course.services.ICourseServices;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Cours")
@RestController
@RequestMapping("/course")
@RequiredArgsConstructor
public class CourseRestController {

    private final ICourseServices courseServices;

    @DeleteMapping("/delete/{id}")
    public void delete(@PathVariable Long id) {
        courseServices.removeCourse(id);
    }

    @GetMapping("/search")
    public List<Course> search(@RequestParam(required = false) TypeCourse type,
                               @RequestParam(required = false) Support support,
                               @RequestParam(required = false) Integer level) {
        return courseServices.search(type, support, level);
    }

    @Operation(description = "Inscriptions du cours (données de registration-service)")
    @GetMapping("/{id}/registrations")
    public List<Map<String, Object>> registrations(@PathVariable Long id) {
        return courseServices.registrations(id);
    }

    @GetMapping("/{id}/participants/count")
    public long participants(@PathVariable Long id) {
        return courseServices.participants(id);
    }

    @GetMapping("/{id}/instructors")
    public List<Instructor> instructors(@PathVariable Long id) {
        return courseServices.instructors(id);
    }

    @Operation(description = "Add Course")
    @PostMapping("/add")
    public Course addCourse(@RequestBody Requests.CourseInput course) {
        return courseServices.addCourse(course.toEntity());
    }

    @Operation(description = "Retrieve all Courses")
    @GetMapping("/all")
    public List<Course> getAllCourses() {
        return courseServices.retrieveAllCourses();
    }

    @Operation(description = "Update Course")
    @PutMapping("/update")
    public Course updateCourse(@RequestBody Requests.CourseInput course) {
        return courseServices.updateCourse(course.toEntity());
    }

    @Operation(description = "Retrieve Course by Id")
    @GetMapping("/get/{id-course}")
    public Course getById(@PathVariable("id-course") Long numCourse) {
        return courseServices.retrieveCourse(numCourse);
    }
}
