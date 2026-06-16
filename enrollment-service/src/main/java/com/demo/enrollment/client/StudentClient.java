package com.demo.enrollment.client;

import com.demo.enrollment.entity.Student;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class StudentClient {

    private final WebClient webClient;

    public StudentClient(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.baseUrl("http://student-service").build();
    }

    public Mono<Student> getStudentByCnie(String cnie) {
        return webClient.get()
                .uri("/api/students/cnie/{cnie}", cnie)
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(Student.class);
                    }
                    if (response.statusCode().equals(HttpStatus.NOT_FOUND)) {
                        return Mono.empty();
                    }
                    return response.createException().flatMap(Mono::error);
                });
    }
}
