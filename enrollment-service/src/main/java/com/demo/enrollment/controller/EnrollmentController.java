package com.demo.enrollment.controller;

import com.demo.enrollment.dto.EnrollmentRequest;
import com.demo.enrollment.dto.EnrollmentResponseDTO;
import com.demo.enrollment.service.EnrollmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    // Inscription d'un étudiant à un cours
    @PostMapping
    public Mono<ResponseEntity<?>> enroll(@RequestBody EnrollmentRequest request) {
        return enrollmentService.enrollStudent(request)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .onErrorResume(error -> Mono.just(
                    ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error.getMessage())
                ));
    }

    // Récupérer les inscriptions d'un étudiant par CNIE
    @GetMapping("/student/{cnie}")
    public ResponseEntity<?> getEnrollmentsByStudent(@PathVariable String cnie) {
        try {
            List<EnrollmentResponseDTO> enrollments = enrollmentService.getEnrollmentsByCnie(cnie);
            return ResponseEntity.ok(enrollments);
        } catch (RuntimeException error) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error.getMessage());
        }
    }

    @GetMapping("/my/{cnie}")
    public ResponseEntity<?> getMyEnrollments(@PathVariable String cnie) {
        try {
            List<EnrollmentResponseDTO> enrollments = enrollmentService.getMyEnrollments(cnie);
            return ResponseEntity.ok(enrollments);
        } catch (RuntimeException error) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error.getMessage());
        }
    }

    @GetMapping("/courses/{courseId}/capacity")
    public Mono<ResponseEntity<?>> getCourseCapacity(@PathVariable Long courseId) {
        return enrollmentService.getCourseCapacity(courseId)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .onErrorResume(error -> Mono.just(
                        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error.getMessage())
                ));
    }

    // Supprimer une inscription (avec règle des 24 heures)
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteEnrollment(@PathVariable Long id) {
        boolean success = enrollmentService.deleteEnrollment(id);
        
        if (success) {
            return ResponseEntity.ok("Inscription supprimée avec succès !");
        } else {
            return ResponseEntity.badRequest()
                    .body("Impossible de supprimer : soit l'inscription n'existe pas, soit le délai de 24h est dépassé.");
        }
    }
}
