package com.example.stationski.course.controllers;

import com.example.stationski.course.dto.Requests;
import com.example.stationski.course.entities.Course;
import com.example.stationski.course.entities.Instructor;
import com.example.stationski.course.services.IInstructorServices;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Set;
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

@Tag(name = "Moniteurs")
@RestController
@RequestMapping("/instructor")
@RequiredArgsConstructor
public class InstructorRestController {

    private final IInstructorServices instructorServices;

    @DeleteMapping("/delete/{id}")
    public void delete(@PathVariable Long id) {
        instructorServices.removeInstructor(id);
    }

    @PutMapping("/{id}/courses/{courseId}")
    public Instructor assign(@PathVariable Long id, @PathVariable Long courseId) {
        return instructorServices.assignCourse(id, courseId);
    }

    @DeleteMapping("/{id}/courses/{courseId}")
    public Instructor unassign(@PathVariable Long id, @PathVariable Long courseId) {
        return instructorServices.unassignCourse(id, courseId);
    }

    @GetMapping("/{id}/courses")
    public Set<Course> courses(@PathVariable Long id) {
        return instructorServices.courses(id);
    }

    @GetMapping("/search")
    public List<Instructor> search(@RequestParam(defaultValue = "") String name) {
        return instructorServices.search(name);
    }

    @Operation(description = "Add Instructor")
    @PostMapping("/add")
    public Instructor addInstructor(@RequestBody Requests.InstructorInput instructor) {
        return instructorServices.addInstructor(instructor.toEntity());
    }

    @Operation(description = "Add Instructor and Assign To Course")
    @PutMapping("/addAndAssignToCourse/{numCourse}")
    public Instructor addAndAssignToInstructor(@RequestBody Requests.InstructorInput instructor,
                                               @PathVariable("numCourse") Long numCourse) {
        return instructorServices.addInstructorAndAssignToCourse(instructor.toEntity(), numCourse);
    }

    @Operation(description = "Retrieve all Instructors")
    @GetMapping("/all")
    public List<Instructor> getAllInstructors() {
        return instructorServices.retrieveAllInstructors();
    }

    @Operation(description = "Update Instructor")
    @PutMapping("/update")
    public Instructor updateInstructor(@RequestBody Requests.InstructorInput instructor) {
        return instructorServices.updateInstructor(instructor.toEntity());
    }

    @Operation(description = "Retrieve Instructor by Id")
    @GetMapping("/get/{id-instructor}")
    public Instructor getById(@PathVariable("id-instructor") Long numInstructor) {
        return instructorServices.retrieveInstructor(numInstructor);
    }
}
