package com.example.demo;
import org.springframework.web.bind.annotation.CrossOrigin;
import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
@RestController
@CrossOrigin(origins = "http://localhost:3000")
public class CourseController {
	 private final CourseService courseService;

	    public CourseController(CourseService courseService) {
	        this.courseService = courseService;
	    }
	     @PostMapping("/courses")
	     public Course addCourse(@RequestBody Course course)
	     {
	    	 return courseService.addCourse(course);
	     }
	     @GetMapping("/courses")
	     public List<Course> getAllCourses() {
	         return courseService.getAllCourses();
	     }
	     @GetMapping("/courses/{id}")
	     public Course getCourseById(@PathVariable Long id) {
	         return courseService.getCourseById(id);
	     }
	     @PutMapping("/courses/{id}")
	     public Course updateCourse(
	             @PathVariable Long id,
	             @RequestBody Course course) {
	         return courseService.updateCourse(id, course);
	     }
	     @DeleteMapping("/courses/{id}")
	     public String deleteCourse(@PathVariable Long id) {
	         courseService.deleteCourse(id);
	         return "Course deleted successfully";
	     }
	     
}
