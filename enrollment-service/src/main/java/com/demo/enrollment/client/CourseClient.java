package com.demo.enrollment.client;



import com.demo.enrollment.entity.Course;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class CourseClient {

    private final WebClient webClient;

    public CourseClient(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.baseUrl("http://course-service").build();
    }

    public Mono<Course> getCourseById(Long courseId) {
        return webClient.get()
                .uri("/api/courses/{id}", courseId)
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(Course.class);
                    }
                    if (response.statusCode().equals(HttpStatus.NOT_FOUND)) {
                        return Mono.empty();
                    }
                    return response.createException().flatMap(Mono::error);
                });
    }
}
