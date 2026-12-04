package com.placement.service;

import com.placement.model.Application;
import com.placement.model.ApplicationStatus;
import com.placement.model.Company;
import com.placement.model.JobPosting;
import com.placement.model.JobStatus;
import com.placement.model.Student;
import com.placement.persistence.DataStore;
import com.placement.persistence.PlacementData;
import com.placement.util.SecurityUtil;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Collection;
import java.util.DoubleSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class PlacementService {
    private static final String OFFICER_EMAIL = "tpo@college.edu";
    private static final String OFFICER_PASSWORD_HASH = SecurityUtil.sha256("admin123");

    private final DataStore dataStore;
    private final PlacementData data;
    private final SmartMatchingEngine matchingEngine;

    public PlacementService(DataStore dataStore) {
        this.dataStore = dataStore;
        this.matchingEngine = new SmartMatchingEngine();
        PlacementData loaded = dataStore.load();
        if (loaded == null) {
            this.data = new PlacementData();
            seedSampleData();
            persist();
        } else {
            this.data = loaded;
        }
    }

    public void persist() {
        dataStore.save(data);
    }

    // ---------------- AUTHENTICATION ----------------

    public Optional<Student> authenticateStudent(String email, String password) {
        String hash = SecurityUtil.sha256(password);
        return data.students.values().stream()
                .filter(s -> s.getEmail().equalsIgnoreCase(email.trim()) && s.getPasswordHash().equals(hash))
                .findFirst();
    }

    public Optional<Company> authenticateRecruiter(String email, String password) {
        String hash = SecurityUtil.sha256(password);
        return data.companies.values().stream()
                .filter(c -> c.getRecruiterEmail().equalsIgnoreCase(email.trim()) && c.getPasswordHash().equals(hash))
                .findFirst();
    }

    public boolean authenticateOfficer(String email, String password) {
        return OFFICER_EMAIL.equalsIgnoreCase(email.trim())
                && OFFICER_PASSWORD_HASH.equals(SecurityUtil.sha256(password));
    }

    // ---------------- REGISTRATION ----------------

    public Student registerStudent(
            String name,
            String email,
            String rawPassword,
            String branch,
            double cgpa,
            int backlogs,
            int gradYear,
            Set<String> skills,
            String resumeSummary
    ) {
        boolean exists = data.students.values().stream()
                .anyMatch(s -> s.getEmail().equalsIgnoreCase(email.trim()));
        if (exists) {
            throw new IllegalArgumentException("A student with this email already exists.");
        }
        String id = "STU-" + (++data.studentSeq);
        Student student = new Student(
                id, name, email, SecurityUtil.sha256(rawPassword),
                branch, cgpa, backlogs, gradYear, skills, resumeSummary
        );
        data.students.put(id, student);
        persist();
        return student;
    }

    public Company registerCompany(
            String name,
            String industry,
            String location,
            String recruiterEmail,
            String rawPassword
    ) {
        boolean exists = data.companies.values().stream()
                .anyMatch(c -> c.getRecruiterEmail().equalsIgnoreCase(recruiterEmail.trim()));
        if (exists) {
            throw new IllegalArgumentException("A recruiter account with this email already exists.");
        }
        String id = "CMP-" + (++data.companySeq);
        Company company = new Company(
                id, name, industry, location, recruiterEmail,
                SecurityUtil.sha256(rawPassword), false
        );
        data.companies.put(id, company);
        persist();
        return company;
    }

    public void verifyCompany(String companyId, boolean verified) {
        Company company = getCompanyOrThrow(companyId);
        company.setVerified(verified);
        persist();
    }

    // ---------------- JOB MANAGEMENT ----------------

    public JobPosting createJobPosting(
            Company company,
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
        if (!company.isVerified()) {
            throw new IllegalStateException("Company must be verified by the Placement Officer before posting jobs.");
        }
        String id = "JOB-" + (++data.jobSeq);
        JobPosting job = new JobPosting(
                id, company.getId(), company.getName(), title, roleType,
                minCgpa, maxBacklogs, eligibleBranches, requiredSkills,
                packageLpa, openings, deadline
        );
        data.jobs.put(id, job);
        persist();
        return job;
    }

    public void closeJob(String jobId, String companyId) {
        JobPosting job = getJobOrThrow(jobId);
        if (!job.getCompanyId().equals(companyId)) {
            throw new IllegalArgumentException("You do not own this job posting.");
        }
        job.setStatus(JobStatus.CLOSED);
        persist();
    }

    // ---------------- APPLICATIONS & SMART MATCHING ----------------

    public List<SmartMatchingEngine.JobRecommendation> getRecommendedJobs(Student student) {
        return matchingEngine.recommendJobsForStudent(student, List.copyOf(data.jobs.values()));
    }

    public Application applyToJob(Student student, String jobId) {
        JobPosting job = getJobOrThrow(jobId);
        boolean alreadyApplied = data.applications.values().stream()
                .anyMatch(a -> a.getStudentId().equals(student.getId()) && a.getJobId().equals(jobId));
        if (alreadyApplied) {
            throw new IllegalStateException("You have already applied to this job.");
        }

        SmartMatchingEngine.EligibilityResult eligibility = matchingEngine.checkEligibility(student, job);
        if (!eligibility.eligible()) {
            throw new IllegalStateException("Not eligible: " + String.join(" ", eligibility.reasons()));
        }

        double score = matchingEngine.calculateMatchScore(student, job);
        String id = "APP-" + (++data.applicationSeq);
        Application app = new Application(id, student.getId(), jobId, score);
        data.applications.put(id, app);
        persist();
        return app;
    }

    public List<Application> getApplicationsByStudent(String studentId) {
        return data.applications.values().stream()
                .filter(a -> a.getStudentId().equals(studentId))
                .toList();
    }

    public List<Application> getRankedApplicantsForJob(String jobId, String companyId) {
        JobPosting job = getJobOrThrow(jobId);
        if (!job.getCompanyId().equals(companyId)) {
            throw new IllegalArgumentException("Unauthorized access to job applications.");
        }
        List<Application> jobApps = data.applications.values().stream()
                .filter(a -> a.getJobId().equals(jobId))
                .toList();
        return matchingEngine.rankApplicants(jobApps, data.students);
    }

    public List<Application> smartAutoShortlist(String jobId, String companyId, int topN) {
        List<Application> ranked = getRankedApplicantsForJob(jobId, companyId).stream()
                .filter(a -> a.getStatus() == ApplicationStatus.APPLIED)
                .limit(topN)
                .toList();
        for (Application app : ranked) {
            app.setStatus(ApplicationStatus.SHORTLISTED);
            app.setRecruiterNotes("Auto-shortlisted by Smart Matching Engine");
        }
        persist();
        return ranked;
    }

    public void scheduleInterview(String applicationId, String companyId, String slot) {
        Application app = getApplicationOwnedByCompany(applicationId, companyId);
        app.setStatus(ApplicationStatus.INTERVIEW_SCHEDULED);
        app.setInterviewSlot(slot);
        persist();
    }

    public void markApplicationDecision(String applicationId, String companyId, boolean selected, String notes) {
        Application app = getApplicationOwnedByCompany(applicationId, companyId);
        app.setStatus(selected ? ApplicationStatus.SELECTED : ApplicationStatus.REJECTED);
        app.setRecruiterNotes(notes);
        persist();
    }

    public void respondToOffer(Student student, String applicationId, boolean accept) {
        Application app = data.applications.get(applicationId);
        if (app == null || !app.getStudentId().equals(student.getId())) {
            throw new IllegalArgumentException("Application not found.");
        }
        if (app.getStatus() != ApplicationStatus.SELECTED) {
            throw new IllegalStateException("Offer can only be responded to when status is SELECTED.");
        }
        JobPosting job = getJobOrThrow(app.getJobId());
        if (!accept) {
            app.setStatus(ApplicationStatus.OFFER_DECLINED);
            persist();
            return;
        }
        if (job.getOpenings() <= 0) {
            throw new IllegalStateException("No openings remain for this job.");
        }

        app.setStatus(ApplicationStatus.OFFER_ACCEPTED);
        student.markPlaced(job.getCompanyName(), job.getPackageLpa());
        job.decrementOpenings();

        // Auto-withdraw pending applications that do not meet dream-offer upgrade threshold
        double dreamThreshold = job.getPackageLpa() * SmartMatchingEngine.DREAM_OFFER_MULTIPLIER;
        for (Application other : data.applications.values()) {
            if (other.getStudentId().equals(student.getId())
                    && !other.getId().equals(app.getId())
                    && (other.getStatus() == ApplicationStatus.APPLIED
                        || other.getStatus() == ApplicationStatus.SHORTLISTED
                        || other.getStatus() == ApplicationStatus.INTERVIEW_SCHEDULED)) {
                JobPosting otherJob = data.jobs.get(other.getJobId());
                if (otherJob != null && otherJob.getPackageLpa() < dreamThreshold) {
                    other.setStatus(ApplicationStatus.WITHDRAWN);
                }
            }
        }
        persist();
    }

    public void updateStudentProfile(Student student, double cgpa, int backlogs, Set<String> skills) {
        student.setCgpa(cgpa);
        student.setActiveBacklogs(backlogs);
        student.replaceSkills(skills);
        // Recompute match scores for active applications
        for (Application app : data.applications.values()) {
            if (app.getStudentId().equals(student.getId())
                    && app.getStatus() == ApplicationStatus.APPLIED) {
                JobPosting job = data.jobs.get(app.getJobId());
                if (job != null) {
                    app.setMatchScore(matchingEngine.calculateMatchScore(student, job));
                }
            }
        }
        persist();
    }

    // ---------------- ANALYTICS & LOOKUPS ----------------

    public Collection<Student> getAllStudents() {
        return data.students.values();
    }

    public Collection<Company> getAllCompanies() {
        return data.companies.values();
    }

    public Collection<JobPosting> getAllJobs() {
        return data.jobs.values();
    }

    public List<JobPosting> getJobsByCompany(String companyId) {
        return data.jobs.values().stream()
                .filter(j -> j.getCompanyId().equals(companyId))
                .toList();
    }

    public Optional<Student> findStudentById(String studentId) {
        return Optional.ofNullable(data.students.get(studentId));
    }

    public Optional<JobPosting> findJobById(String jobId) {
        return Optional.ofNullable(data.jobs.get(jobId));
    }

    public String buildAnalyticsReport() {
        int totalStudents = data.students.size();
        List<Student> placedStudents = data.students.values().stream()
                .filter(Student::isPlaced)
                .toList();
        int placedCount = placedStudents.size();
        double placementRate = totalStudents == 0 ? 0.0 : (placedCount * 100.0) / totalStudents;

        DoubleSummaryStatistics pkgStats = placedStudents.stream()
                .mapToDouble(Student::getOfferedPackageLpa)
                .summaryStatistics();

        Map<String, Long> placedByBranch = placedStudents.stream()
                .collect(Collectors.groupingBy(Student::getBranch, LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> totalByBranch = data.students.values().stream()
                .collect(Collectors.groupingBy(Student::getBranch, LinkedHashMap::new, Collectors.counting()));

        Map<String, Long> companyHires = placedStudents.stream()
                .collect(Collectors.groupingBy(Student::getPlacedCompany, LinkedHashMap::new, Collectors.counting()));

        StringBuilder sb = new StringBuilder();
        sb.append("\n========== PLACEMENT ANALYTICS DASHBOARD ==========\n");
        sb.append(String.format("Total Registered Students : %d%n", totalStudents));
        sb.append(String.format("Total Placed Students     : %d (%.1f%%)%n", placedCount, placementRate));
        sb.append(String.format("Registered Companies      : %d (Verified: %d)%n",
                data.companies.size(),
                data.companies.values().stream().filter(Company::isVerified).count()));
        sb.append(String.format("Total Job Postings        : %d (Open: %d)%n",
                data.jobs.size(),
                data.jobs.values().stream().filter(j -> j.getStatus() == JobStatus.OPEN).count()));
        sb.append(String.format("Total Applications        : %d%n", data.applications.size()));

        if (placedCount > 0) {
            sb.append(String.format("Highest Package           : %.2f LPA%n", pkgStats.getMax()));
            sb.append(String.format("Average Package           : %.2f LPA%n", pkgStats.getAverage()));
            sb.append(String.format("Lowest Package            : %.2f LPA%n", pkgStats.getMin()));
        } else {
            sb.append("Package Statistics        : No offers accepted yet.\n");
        }

        sb.append("\nBranch-wise Placement:\n");
        totalByBranch.forEach((branch, total) -> {
            long placed = placedByBranch.getOrDefault(branch, 0L);
            sb.append(String.format("  - %-6s : %d / %d placed%n", branch, placed, total));
        });

        if (!companyHires.isEmpty()) {
            sb.append("\nTop Hiring Companies:\n");
            companyHires.forEach((comp, count) ->
                    sb.append(String.format("  - %-20s : %d hire(s)%n", comp, count)));
        }
        sb.append("===================================================\n");
        return sb.toString();
    }

    public void exportReportCsv(String csvPath) throws IOException {
        dataStore.exportPlacementReportCsv(csvPath, data.students.values());
    }

    private Application getApplicationOwnedByCompany(String applicationId, String companyId) {
        Application app = data.applications.get(applicationId);
        if (app == null) {
            throw new IllegalArgumentException("Application ID not found: " + applicationId);
        }
        JobPosting job = getJobOrThrow(app.getJobId());
        if (!job.getCompanyId().equals(companyId)) {
            throw new IllegalArgumentException("You are not authorized to modify this application.");
        }
        return app;
    }

    private Company getCompanyOrThrow(String companyId) {
        Company c = data.companies.get(companyId);
        if (c == null) {
            throw new IllegalArgumentException("Company ID not found: " + companyId);
        }
        return c;
    }

    private JobPosting getJobOrThrow(String jobId) {
        JobPosting j = data.jobs.get(jobId);
        if (j == null) {
            throw new IllegalArgumentException("Job ID not found: " + jobId);
        }
        return j;
    }

    private void seedSampleData() {
        Student s1 = new Student(
                "STU-101", "Aarav Sharma", "aarav@college.edu", SecurityUtil.sha256("pass123"),
                "CSE", 8.9, 0, 2027,
                Set.of("Java", "Spring Boot", "SQL", "Docker", "DSA"),
                "Backend engineering enthusiast with internship experience."
        );
        Student s2 = new Student(
                "STU-102", "Priya Nair", "priya@college.edu", SecurityUtil.sha256("pass123"),
                "IT", 8.2, 0, 2027,
                Set.of("Python", "Machine Learning", "SQL", "TensorFlow"),
                "Focused on applied ML and data pipelines."
        );
        Student s3 = new Student(
                "STU-103", "Rohan Verma", "rohan@college.edu", SecurityUtil.sha256("pass123"),
                "ECE", 7.1, 1, 2027,
                Set.of("Java", "C++", "Embedded Systems"),
                "Hardware-software co-design projects."
        );
        data.students.put(s1.getId(), s1);
        data.students.put(s2.getId(), s2);
        data.students.put(s3.getId(), s3);
        data.studentSeq = 103;

        Company c1 = new Company(
                "CMP-101", "CloudScale Tech", "Cloud & SaaS", "Bengaluru",
                "hr@cloudscale.com", SecurityUtil.sha256("hr123"), true
        );
        Company c2 = new Company(
                "CMP-102", "FinPulse Analytics", "FinTech", "Hyderabad",
                "talent@finpulse.com", SecurityUtil.sha256("hr123"), true
        );
        Company c3 = new Company(
                "CMP-103", "NextGen Robotics", "Robotics", "Pune",
                "jobs@nextgen.com", SecurityUtil.sha256("hr123"), false
        );
        data.companies.put(c1.getId(), c1);
        data.companies.put(c2.getId(), c2);
        data.companies.put(c3.getId(), c3);
        data.companySeq = 103;

        JobPosting j1 = new JobPosting(
                "JOB-101", c1.getId(), c1.getName(), "Software Development Engineer - I", "Full-Time",
                7.5, 0, Set.of("CSE", "IT"), Set.of("Java", "Spring Boot", "SQL", "DSA"),
                14.5, 3, LocalDate.now().plusDays(30)
        );
        JobPosting j2 = new JobPosting(
                "JOB-102", c2.getId(), c2.getName(), "Data & ML Engineer", "Full-Time",
                7.0, 0, Set.of("CSE", "IT", "ECE"), Set.of("Python", "SQL", "Machine Learning"),
                12.0, 2, LocalDate.now().plusDays(25)
        );
        JobPosting j3 = new JobPosting(
                "JOB-103", c1.getId(), c1.getName(), "Associate QA Engineer", "Full-Time",
                6.5, 1, Set.of("ALL"), Set.of("Java", "SQL"),
                8.5, 4, LocalDate.now().plusDays(20)
        );
        data.jobs.put(j1.getId(), j1);
        data.jobs.put(j2.getId(), j2);
        data.jobs.put(j3.getId(), j3);
        data.jobSeq = 103;
    }
}
