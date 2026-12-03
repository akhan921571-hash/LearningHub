package com.example.demo.controller;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.entity.Student;
import com.example.demo.service.StudentService;

@RestController
@CrossOrigin(origins = "http://localhost:3000")
public class StudentController {
	private StudentService studentService;
	public StudentController(StudentService studentService)
	{
		this.studentService=studentService;
	}
	@PostMapping("/students")
	public Student addStudent(@RequestBody Student student)
	{
		return studentService.saveStudent(student);
	}
	@GetMapping("/students")
	public List<Student>getAllStudents(){
		return studentService.getAllStudents();
	}
	@GetMapping("/students/{id}")
	public Student getStudentById(@PathVariable Long id)
	{
		return studentService.getStudentById(id);
	}
	@DeleteMapping("/students/{id}")
	public void deleteStudent(@PathVariable Long id) {
		studentService.deleteStudent(id);
	}
	@PutMapping("/students/{id}")
	public Student updateStudent(@PathVariable Long id,@RequestBody Student student)
	{
		return studentService.updateStudent(id, student);
	}
}