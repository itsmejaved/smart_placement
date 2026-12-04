package com.placement.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Application implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String studentId;
    private final String jobId;
    private final LocalDateTime appliedAt;
    private double matchScore;
    private ApplicationStatus status;
    private String interviewSlot;
    private String recruiterNotes;

    public Application(String id, String studentId, String jobId, double matchScore) {
        this.id = id;
        this.studentId = studentId;
        this.jobId = jobId;
        this.appliedAt = LocalDateTime.now();
        this.matchScore = matchScore;
        this.status = ApplicationStatus.APPLIED;
        this.interviewSlot = "Not Scheduled";
        this.recruiterNotes = "";
    }

    public String getId() {
        return id;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getJobId() {
        return jobId;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public double getMatchScore() {
        return matchScore;
    }

    public void setMatchScore(double matchScore) {
        this.matchScore = matchScore;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public String getInterviewSlot() {
        return interviewSlot;
    }

    public void setInterviewSlot(String interviewSlot) {
        this.interviewSlot = interviewSlot;
    }

    public String getRecruiterNotes() {
        return recruiterNotes;
    }

    public void setRecruiterNotes(String recruiterNotes) {
        this.recruiterNotes = recruiterNotes;
    }

    @Override
    public String toString() {
        String timeStr = appliedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        return String.format(
                "[%s] Student: %s | Job: %s | Match: %.1f%% | Status: %s | Interview: %s | Applied: %s",
                id, studentId, jobId, matchScore, status, interviewSlot, timeStr
        );
    }
}
