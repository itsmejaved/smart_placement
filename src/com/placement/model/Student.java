package com.placement.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class Student implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private final String email;
    private String passwordHash;
    private String branch;
    private double cgpa;
    private int activeBacklogs;
    private int graduationYear;
    private final Set<String> skills = new LinkedHashSet<>();
    private String resumeSummary;
    private boolean placed;
    private String placedCompany;
    private double offeredPackageLpa;

    public Student(
            String id,
            String name,
            String email,
            String passwordHash,
            String branch,
            double cgpa,
            int activeBacklogs,
            int graduationYear,
            Set<String> skills,
            String resumeSummary
    ) {
        this.id = id;
        this.name = name;
        this.email = email.toLowerCase();
        this.passwordHash = passwordHash;
        this.branch = branch.toUpperCase();
        this.cgpa = cgpa;
        this.activeBacklogs = activeBacklogs;
        this.graduationYear = graduationYear;
        if (skills != null) {
            skills.forEach(this::addSkill);
        }
        this.resumeSummary = resumeSummary;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getBranch() {
        return branch;
    }

    public void setBranch(String branch) {
        this.branch = branch.toUpperCase();
    }

    public double getCgpa() {
        return cgpa;
    }

    public void setCgpa(double cgpa) {
        this.cgpa = cgpa;
    }

    public int getActiveBacklogs() {
        return activeBacklogs;
    }

    public void setActiveBacklogs(int activeBacklogs) {
        this.activeBacklogs = activeBacklogs;
    }

    public int getGraduationYear() {
        return graduationYear;
    }

    public void setGraduationYear(int graduationYear) {
        this.graduationYear = graduationYear;
    }

    public Set<String> getSkills() {
        return Collections.unmodifiableSet(skills);
    }

    public void addSkill(String skill) {
        if (skill != null && !skill.isBlank()) {
            skills.add(skill.trim());
        }
    }

    public void replaceSkills(Set<String> updatedSkills) {
        skills.clear();
        if (updatedSkills != null) {
            updatedSkills.forEach(this::addSkill);
        }
    }

    public String getResumeSummary() {
        return resumeSummary;
    }

    public void setResumeSummary(String resumeSummary) {
        this.resumeSummary = resumeSummary;
    }

    public boolean isPlaced() {
        return placed;
    }

    public String getPlacedCompany() {
        return placedCompany;
    }

    public double getOfferedPackageLpa() {
        return offeredPackageLpa;
    }

    public void markPlaced(String companyName, double packageLpa) {
        this.placed = true;
        this.placedCompany = companyName;
        this.offeredPackageLpa = packageLpa;
    }

    @Override
    public String toString() {
        String placementText = placed
                ? String.format("PLACED (%s - %.2f LPA)", placedCompany, offeredPackageLpa)
                : "UNPLACED";
        return String.format(
                "[%s] %s | %s | CGPA: %.2f | Backlogs: %d | Skills: %s | %s",
                id, name, branch, cgpa, activeBacklogs, skills, placementText
        );
    }
}
