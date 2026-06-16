package com.demo.enrollment.dto;

public class EnrollmentRequest {
    private String cnie;
    private Long courseId;

    public EnrollmentRequest() {
    }

    public EnrollmentRequest(String cnie, Long courseId) {
        this.cnie = cnie;
        this.courseId = courseId;
    }

    public String getCnie() {
        return cnie;
    }

    public void setCnie(String cnie) {
        this.cnie = cnie;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }
}
