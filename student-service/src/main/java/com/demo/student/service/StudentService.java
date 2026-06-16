package com.demo.student.service;

import com.demo.student.entity.Student;
import com.demo.student.repository.StudentRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class StudentService {

    private final StudentRepository repository;

    public StudentService(StudentRepository repository) {
        this.repository = repository;
    }

    public List<Student> getAllStudents() {
        return repository.findAll();
    }

    public Optional<Student> getStudentByCnie(String cnie) {
        return repository.findByCnie(cnie);
    }

    public Student saveStudent(Student student) {
        return repository.save(student);
    }
}