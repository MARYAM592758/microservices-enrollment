package com.demo.enrollment.service;

import com.demo.enrollment.client.CourseClient;
import com.demo.enrollment.client.StudentClient;
import com.demo.enrollment.dto.CourseCapacityDTO;
import com.demo.enrollment.dto.EnrollmentRequest;
import com.demo.enrollment.dto.EnrollmentResponseDTO;
import com.demo.enrollment.entity.Course;
import com.demo.enrollment.entity.Enrollment;
import com.demo.enrollment.entity.Student;
import com.demo.enrollment.repository.EnrollmentRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class EnrollmentService {

    private static final int MAX_STUDENTS_PER_COURSE = 3;

    private final EnrollmentRepository repository;
    private final StudentClient studentClient;
    private final CourseClient courseClient;

    public EnrollmentService(EnrollmentRepository repository, StudentClient studentClient, CourseClient courseClient) {
        this.repository = repository;
        this.studentClient = studentClient;
        this.courseClient = courseClient;
    }

    public Mono<EnrollmentResponseDTO> enrollStudent(EnrollmentRequest request) {
        if (request == null || request.getCnie() == null || request.getCnie().isBlank() || request.getCourseId() == null) {
            return Mono.error(new IllegalArgumentException("CNIE and courseId are required"));
        }

        return studentClient.getStudentByCnie(request.getCnie())
                .switchIfEmpty(Mono.error(new RuntimeException("Student not found")))
                .flatMap(student -> courseClient.getCourseById(request.getCourseId())
                        .switchIfEmpty(Mono.error(new RuntimeException("Course not found")))
                        .map(course -> saveEnrollmentAfterValidation(student, course)));
    }

    public Mono<CourseCapacityDTO> getCourseCapacity(Long courseId) {
        if (courseId == null) {
            return Mono.error(new IllegalArgumentException("courseId is required"));
        }

        return courseClient.getCourseById(courseId)
                .switchIfEmpty(Mono.error(new RuntimeException("Course not found")))
                .map(course -> buildCourseCapacity(course.getId()));
    }

    public List<EnrollmentResponseDTO> getEnrollmentsByCnie(String cnie) {
        return getMyEnrollments(cnie);
    }

    public List<EnrollmentResponseDTO> getMyEnrollments(String cnie) {
        Student student = studentClient.getStudentByCnie(cnie)
                .switchIfEmpty(Mono.error(new RuntimeException("Student not found")))
                .block();

        if (student == null) {
            return List.of();
        }

        return repository.findByStudentId(student.getId()).stream()
                .map(enrollment -> {
                    Course course = courseClient.getCourseById(enrollment.getCourseId()).block();
                    String courseTitle = course != null ? course.getTitle() : "Course not found";
                    return toDto(enrollment, student.getCnie(), courseTitle);
                })
                .collect(Collectors.toList());
    }

    public boolean deleteEnrollment(Long id) {
        Optional<Enrollment> opt = repository.findById(id);
        if (opt.isEmpty()) {
            return false;
        }

        Enrollment enrollment = opt.get();
        if (!isDeletable(enrollment)) {
            return false;
        }

        repository.delete(enrollment);
        return true;
    }

    private EnrollmentResponseDTO toDto(Enrollment enrollment, String studentCnie, String courseName) {
        EnrollmentResponseDTO dto = new EnrollmentResponseDTO();
        dto.setEnrollmentId(enrollment.getId());
        dto.setStudentCnie(studentCnie);
        dto.setCourseName(courseName);
        dto.setDate(enrollment.getEnrollmentDate().toString());
        dto.setDeletable(isDeletable(enrollment));
        return dto;
    }

    private boolean isDeletable(Enrollment enrollment) {
        long hours = ChronoUnit.HOURS.between(enrollment.getEnrollmentDate(), LocalDateTime.now());
        return hours < 24;
    }

    private synchronized EnrollmentResponseDTO saveEnrollmentAfterValidation(Student student, Course course) {
        boolean alreadyEnrolled = repository.existsByStudentIdAndCourseId(student.getId(), course.getId());
        if (alreadyEnrolled) {
            throw new RuntimeException("Student is already enrolled in this course");
        }

        long count = repository.countByCourseId(course.getId());
        if (count >= MAX_STUDENTS_PER_COURSE) {
            throw new RuntimeException("Maximum 3 students per course");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setStudentId(student.getId());
        enrollment.setCourseId(course.getId());
        enrollment.setEnrollmentDate(LocalDateTime.now());

        Enrollment saved = repository.save(enrollment);
        return toDto(saved, student.getCnie(), course.getTitle());
    }

    private CourseCapacityDTO buildCourseCapacity(Long courseId) {
        long count = repository.countByCourseId(courseId);
        return new CourseCapacityDTO(courseId, count, MAX_STUDENTS_PER_COURSE);
    }
}
