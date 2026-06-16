package com.demo.enrollment.dto;

public class CourseCapacityDTO {
    private Long courseId;
    private long enrolledCount;
    private int maxStudents;
    private long remainingSeats;
    private boolean full;

    public CourseCapacityDTO() {
    }

    public CourseCapacityDTO(Long courseId, long enrolledCount, int maxStudents) {
        this.courseId = courseId;
        this.enrolledCount = enrolledCount;
        this.maxStudents = maxStudents;
        this.remainingSeats = Math.max(0, maxStudents - enrolledCount);
        this.full = enrolledCount >= maxStudents;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public long getEnrolledCount() {
        return enrolledCount;
    }

    public void setEnrolledCount(long enrolledCount) {
        this.enrolledCount = enrolledCount;
    }

    public int getMaxStudents() {
        return maxStudents;
    }

    public void setMaxStudents(int maxStudents) {
        this.maxStudents = maxStudents;
    }

    public long getRemainingSeats() {
        return remainingSeats;
    }

    public void setRemainingSeats(long remainingSeats) {
        this.remainingSeats = remainingSeats;
    }

    public boolean isFull() {
        return full;
    }

    public void setFull(boolean full) {
        this.full = full;
    }
}
