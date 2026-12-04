package com.placement.service;

import com.placement.model.Application;
import com.placement.model.JobPosting;
import com.placement.model.JobStatus;
import com.placement.model.Student;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class SmartMatchingEngine {
    public static final double DREAM_OFFER_MULTIPLIER = 1.5;

    public record EligibilityResult(boolean eligible, List<String> reasons) {}

    public record JobRecommendation(JobPosting job, double matchScore, List<String> missingSkills) {}

    public EligibilityResult checkEligibility(Student student, JobPosting job) {
        List<String> reasons = new ArrayList<>();

        if (job.getStatus() != JobStatus.OPEN) {
            reasons.add("Job posting is closed.");
        }
        if (job.getOpenings() <= 0) {
            reasons.add("No remaining openings.");
        }
        if (job.getDeadline().isBefore(LocalDate.now())) {
            reasons.add("Application deadline (" + job.getDeadline() + ") has passed.");
        }
        if (student.getCgpa() < job.getMinCgpa()) {
            reasons.add(String.format("CGPA %.2f is below minimum %.2f.", student.getCgpa(), job.getMinCgpa()));
        }
        if (student.getActiveBacklogs() > job.getMaxBacklogs()) {
            reasons.add(String.format("Active backlogs (%d) exceed max allowed (%d).",
                    student.getActiveBacklogs(), job.getMaxBacklogs()));
        }
        Set<String> branches = job.getEligibleBranches();
        if (!branches.isEmpty() && !branches.contains("ALL") && !branches.contains(student.getBranch())) {
            reasons.add("Branch " + student.getBranch() + " is not in eligible branches " + branches + ".");
        }
        if (student.isPlaced()) {
            double requiredUpgradePackage = student.getOfferedPackageLpa() * DREAM_OFFER_MULTIPLIER;
            if (job.getPackageLpa() < requiredUpgradePackage) {
                reasons.add(String.format(
                        "Already placed at %.2f LPA. Dream-offer policy requires >= %.2f LPA (1.5x).",
                        student.getOfferedPackageLpa(), requiredUpgradePackage
                ));
            }
        }
        return new EligibilityResult(reasons.isEmpty(), reasons);
    }

    /**
     * Weighted suitability score (0 - 100):
     * - 60% Skill overlap
     * - 25% Academic merit (CGPA margin above cutoff)
     * - 15% Backlog readiness
     */
    public double calculateMatchScore(Student student, JobPosting job) {
        // 1. Skill score (60 points)
        double skillScore;
        Set<String> required = job.getRequiredSkills();
        if (required.isEmpty()) {
            skillScore = 60.0;
        } else {
            Set<String> studentSkillsLower = student.getSkills().stream()
                    .map(String::toLowerCase)
                    .collect(Collectors.toSet());
            long matched = required.stream()
                    .map(String::toLowerCase)
                    .filter(studentSkillsLower::contains)
                    .count();
            skillScore = ((double) matched / required.size()) * 60.0;
        }

        // 2. CGPA score (25 points)
        double cgpaScore;
        if (student.getCgpa() < job.getMinCgpa()) {
            cgpaScore = 0.0;
        } else if (job.getMinCgpa() >= 10.0) {
            cgpaScore = 25.0;
        } else {
            double normalized = Math.min(1.0, (student.getCgpa() - job.getMinCgpa()) / (10.0 - job.getMinCgpa()));
            cgpaScore = 10.0 + (normalized * 15.0);
        }

        // 3. Backlog readiness score (15 points)
        double backlogScore;
        if (student.getActiveBacklogs() == 0) {
            backlogScore = 15.0;
        } else if (student.getActiveBacklogs() <= job.getMaxBacklogs()) {
            backlogScore = 7.5;
        } else {
            backlogScore = 0.0;
        }

        return Math.round((skillScore + cgpaScore + backlogScore) * 10.0) / 10.0;
    }

    public List<String> analyzeSkillGap(Student student, JobPosting job) {
        Set<String> studentSkillsLower = student.getSkills().stream()
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
        return job.getRequiredSkills().stream()
                .filter(req -> !studentSkillsLower.contains(req.toLowerCase()))
                .toList();
    }

    public List<JobRecommendation> recommendJobsForStudent(Student student, List<JobPosting> jobs) {
        return jobs.stream()
                .filter(job -> checkEligibility(student, job).eligible())
                .map(job -> new JobRecommendation(
                        job,
                        calculateMatchScore(student, job),
                        analyzeSkillGap(student, job)
                ))
                .sorted(Comparator.comparingDouble(JobRecommendation::matchScore).reversed()
                        .thenComparing(rec -> rec.job().getPackageLpa(), Comparator.reverseOrder()))
                .toList();
    }

    public List<Application> rankApplicants(List<Application> applications, Map<String, Student> studentMap) {
        return applications.stream()
                .sorted(Comparator
                        .comparingDouble(Application::getMatchScore).reversed()
                        .thenComparing(app -> {
                            Student s = studentMap.get(app.getStudentId());
                            return s != null ? s.getCgpa() : 0.0;
                        }, Comparator.reverseOrder()))
                .toList();
    }
}
