package com.placement.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class JobPosting implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String companyId;
    private final String companyName;
    private String title;
    private String roleType;
    private double minCgpa;
    private int maxBacklogs;
    private final Set<String> eligibleBranches = new LinkedHashSet<>();
    private final Set<String> requiredSkills = new LinkedHashSet<>();
    private double packageLpa;
    private int openings;
    private LocalDate deadline;
    private JobStatus status;

    public JobPosting(
            String id,
            String companyId,
            String companyName,
            String title,
            String roleType,
            double minCgpa,
            int maxBacklogs,
            Set<String> eligibleBranches,
            Set<String> requiredSkills,
            double packageLpa,
            int openings,
            LocalDate deadline
    ) {
        this.id = id;
        this.companyId = companyId;
        this.companyName = companyName;
        this.title = title;
        this.roleType = roleType;
        this.minCgpa = minCgpa;
        this.maxBacklogs = maxBacklogs;
        if (eligibleBranches != null) {
            eligibleBranches.forEach(b -> {
                if (b != null && !b.isBlank()) {
                    this.eligibleBranches.add(b.trim().toUpperCase());
                }
            });
        }
        if (requiredSkills != null) {
            requiredSkills.forEach(s -> {
                if (s != null && !s.isBlank()) {
                    this.requiredSkills.add(s.trim());
                }
            });
        }
        this.packageLpa = packageLpa;
        this.openings = openings;
        this.deadline = deadline;
        this.status = JobStatus.OPEN;
    }

    public String getId() {
        return id;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getTitle() {
        return title;
    }

    public String getRoleType() {
        return roleType;
    }

    public double getMinCgpa() {
        return minCgpa;
    }

    public int getMaxBacklogs() {
        return maxBacklogs;
    }

    public Set<String> getEligibleBranches() {
        return Collections.unmodifiableSet(eligibleBranches);
    }

    public Set<String> getRequiredSkills() {
        return Collections.unmodifiableSet(requiredSkills);
    }

    public double getPackageLpa() {
        return packageLpa;
    }

    public int getOpenings() {
        return openings;
    }

    public void decrementOpenings() {
        if (openings > 0) {
            openings--;
        }
        if (openings == 0) {
            status = JobStatus.CLOSED;
        }
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return String.format(
                "[%s] %s @ %s (%s) | %.2f LPA | Openings: %d | Min CGPA: %.2f | Max Backlogs: %d | Branches: %s | Skills: %s | Deadline: %s | %s",
                id, title, companyName, roleType, packageLpa, openings, minCgpa, maxBacklogs,
                eligibleBranches, requiredSkills, deadline, status
        );
    }
}
