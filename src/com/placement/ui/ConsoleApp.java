package com.placement.ui;

import com.placement.model.Application;
import com.placement.model.Company;
import com.placement.model.JobPosting;
import com.placement.model.Student;
import com.placement.service.PlacementService;
import com.placement.service.SmartMatchingEngine;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.Set;
import java.util.stream.Collectors;

public class ConsoleApp {
    private final PlacementService service;
    private final Scanner scanner;

    public ConsoleApp(PlacementService service, Scanner scanner) {
        this.service = service;
        this.scanner = scanner;
    }

    public void start() {
        while (true) {
            printBanner();
            System.out.println("1. Student Login");
            System.out.println("2. Student Registration");
            System.out.println("3. Recruiter Login");
            System.out.println("4. Company / Recruiter Registration");
            System.out.println("5. Placement Officer (TPO) Login");
            System.out.println("6. View Demo Credentials");
            System.out.println("0. Exit");

            String choice = readLine("Select option: ");
            switch (choice) {
                case "1" -> handleStudentLogin();
                case "2" -> handleStudentRegistration();
                case "3" -> handleRecruiterLogin();
                case "4" -> handleCompanyRegistration();
                case "5" -> handleOfficerLogin();
                case "6" -> printDemoCredentials();
                case "0" -> {
                    service.persist();
                    System.out.println("Data saved. Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private void printBanner() {
        System.out.println("\n=======================================================");
        System.out.println("    SMART PLACEMENT & RECRUITMENT MANAGEMENT SYSTEM    ");
        System.out.println("=======================================================");
    }

    private void printDemoCredentials() {
        System.out.println("\n--- Demo Accounts (Seeded on First Launch) ---");
        System.out.println("Students : aarav@college.edu / pass123 (CSE, 8.9 CGPA)");
        System.out.println("           priya@college.edu / pass123 (IT, 8.2 CGPA)");
        System.out.println("           rohan@college.edu / pass123 (ECE, 7.1 CGPA, 1 backlog)");
        System.out.println("Recruiter: hr@cloudscale.com / hr123 (Verified)");
        System.out.println("           talent@finpulse.com / hr123 (Verified)");
        System.out.println("           jobs@nextgen.com / hr123 (Pending Verification)");
        System.out.println("TPO Admin: tpo@college.edu / admin123");
    }

    // ---------------- STUDENT FLOW ----------------

    private void handleStudentLogin() {
        String email = readLine("Student Email: ");
        String password = readLine("Password: ");
        Optional<Student> opt = service.authenticateStudent(email, password);
        if (opt.isEmpty()) {
            System.out.println("Invalid student credentials.");
            return;
        }
        studentMenu(opt.get());
    }

    private void handleStudentRegistration() {
        try {
            String name = readLine("Full Name: ");
            String email = readLine("College Email: ");
            String password = readLine("Password: ");
            String branch = readLine("Branch (e.g., CSE, IT, ECE): ");
            double cgpa = readDouble("CGPA (0.0 - 10.0): ", 0.0, 10.0);
            int backlogs = readInt("Active Backlogs: ", 0, 20);
            int gradYear = readInt("Graduation Year (e.g., 2027): ", 2020, 2035);
            Set<String> skills = parseCsvSet(readLine("Skills (comma-separated, e.g., Java, SQL, Spring Boot): "));
            String summary = readLine("Resume Summary: ");

            Student s = service.registerStudent(name, email, password, branch, cgpa, backlogs, gradYear, skills, summary);
            System.out.println("Registered successfully! Your ID: " + s.getId());
        } catch (Exception e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
    }

    private void studentMenu(Student student) {
        while (true) {
            System.out.println("\n--- STUDENT PORTAL (" + student.getName() + " | " + student.getId() + ") ---");
            if (student.isPlaced()) {
                System.out.printf("Status: PLACED at %s (%.2f LPA)%n",
                        student.getPlacedCompany(), student.getOfferedPackageLpa());
            } else {
                System.out.println("Status: UNPLACED");
            }
            System.out.println("1. View Smart Recommended Jobs & Skill-Gap Analysis");
            System.out.println("2. View All Open Jobs");
            System.out.println("3. Apply for a Job");
            System.out.println("4. View My Applications & Interview Slots");
            System.out.println("5. Accept / Decline Job Offer");
            System.out.println("6. Update My CGPA / Backlogs / Skills");
            System.out.println("0. Logout");

            String choice = readLine("Select option: ");
            switch (choice) {
                case "1" -> {
                    List<SmartMatchingEngine.JobRecommendation> recs = service.getRecommendedJobs(student);
                    if (recs.isEmpty()) {
                        System.out.println("No currently eligible jobs match your profile.");
                    } else {
                        System.out.println("\n--- Smart Recommended Jobs (Ranked by Match Score) ---");
                        for (SmartMatchingEngine.JobRecommendation rec : recs) {
                            System.out.printf("Match: %.1f%% | %s%n", rec.matchScore(), rec.job());
                            if (!rec.missingSkills().isEmpty()) {
                                System.out.println("   Skill Gap (learn to boost score): " + rec.missingSkills());
                            } else {
                                System.out.println("   Skill Gap: None (100% skill match!)");
                            }
                        }
                    }
                }
                case "2" -> {
                    System.out.println("\n--- All Job Postings ---");
                    service.getAllJobs().forEach(System.out::println);
                }
                case "3" -> {
                    String jobId = readLine("Enter Job ID (e.g., JOB-101): ").toUpperCase();
                    try {
                        Application app = service.applyToJob(student, jobId);
                        System.out.printf("Applied successfully! Application ID: %s | Smart Match Score: %.1f%%%n",
                                app.getId(), app.getMatchScore());
                    } catch (Exception e) {
                        System.out.println("Could not apply: " + e.getMessage());
                    }
                }
                case "4" -> {
                    List<Application> apps = service.getApplicationsByStudent(student.getId());
                    if (apps.isEmpty()) {
                        System.out.println("You have not applied to any jobs yet.");
                    } else {
                        System.out.println("\n--- My Applications ---");
                        for (Application a : apps) {
                            String jobLabel = service.findJobById(a.getJobId())
                                    .map(j -> j.getTitle() + " @ " + j.getCompanyName())
                                    .orElse(a.getJobId());
                            System.out.printf("%s | Role: %s%n", a, jobLabel);
                        }
                    }
                }
                case "5" -> {
                    String appId = readLine("Enter Application ID (with SELECTED status): ").toUpperCase();
                    String ans = readLine("Accept offer? (yes/no): ");
                    try {
                        boolean accept = ans.equalsIgnoreCase("yes") || ans.equalsIgnoreCase("y");
                        service.respondToOffer(student, appId, accept);
                        System.out.println(accept
                                ? "Congratulations! Offer accepted and placement record updated."
                                : "Offer declined.");
                    } catch (Exception e) {
                        System.out.println("Action failed: " + e.getMessage());
                    }
                }
                case "6" -> {
                    double cgpa = readDouble("New CGPA: ", 0.0, 10.0);
                    int backlogs = readInt("New Active Backlogs: ", 0, 20);
                    Set<String> skills = parseCsvSet(readLine("Updated Skills (comma-separated): "));
                    service.updateStudentProfile(student, cgpa, backlogs, skills);
                    System.out.println("Profile updated and match scores refreshed.");
                }
                case "0" -> {
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    // ---------------- RECRUITER FLOW ----------------

    private void handleRecruiterLogin() {
        String email = readLine("Recruiter Email: ");
        String password = readLine("Password: ");
        Optional<Company> opt = service.authenticateRecruiter(email, password);
        if (opt.isEmpty()) {
            System.out.println("Invalid recruiter credentials.");
            return;
        }
        recruiterMenu(opt.get());
    }

    private void handleCompanyRegistration() {
        try {
            String name = readLine("Company Name: ");
            String industry = readLine("Industry: ");
            String location = readLine("Location: ");
            String email = readLine("Recruiter Email: ");
            String password = readLine("Password: ");
            Company c = service.registerCompany(name, industry, location, email, password);
            System.out.println("Company registered (" + c.getId() + "). Awaiting TPO verification before posting jobs.");
        } catch (Exception e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
    }

    private void recruiterMenu(Company company) {
        while (true) {
            System.out.println("\n--- RECRUITER PORTAL (" + company.getName() + " | "
                    + (company.isVerified() ? "VERIFIED" : "PENDING APPROVAL") + ") ---");
            System.out.println("1. Post a New Job");
            System.out.println("2. View My Company Job Postings");
            System.out.println("3. View Ranked Applicants for a Job");
            System.out.println("4. Smart Auto-Shortlist Top N Applicants");
            System.out.println("5. Schedule Interview");
            System.out.println("6. Mark Applicant Selected / Rejected");
            System.out.println("7. Close a Job Posting");
            System.out.println("0. Logout");

            String choice = readLine("Select option: ");
            switch (choice) {
                case "1" -> {
                    try {
                        String title = readLine("Job Title: ");
                        String roleType = readLine("Role Type (Full-Time / Internship): ");
                        double minCgpa = readDouble("Minimum CGPA: ", 0.0, 10.0);
                        int maxBacklogs = readInt("Max Allowed Backlogs: ", 0, 20);
                        Set<String> branches = parseCsvSet(readLine("Eligible Branches (comma-separated, or ALL): "));
                        Set<String> skills = parseCsvSet(readLine("Required Skills (comma-separated): "));
                        double pkg = readDouble("Package (LPA): ", 1.0, 200.0);
                        int openings = readInt("Number of Openings: ", 1, 500);
                        int days = readInt("Deadline in how many days from today: ", 1, 365);

                        JobPosting job = service.createJobPosting(
                                company, title, roleType, minCgpa, maxBacklogs,
                                branches, skills, pkg, openings, LocalDate.now().plusDays(days)
                        );
                        System.out.println("Job posted successfully: " + job.getId());
                    } catch (Exception e) {
                        System.out.println("Failed to post job: " + e.getMessage());
                    }
                }
                case "2" -> {
                    List<JobPosting> jobs = service.getJobsByCompany(company.getId());
                    if (jobs.isEmpty()) {
                        System.out.println("No jobs posted yet.");
                    } else {
                        jobs.forEach(System.out::println);
                    }
                }
                case "3" -> {
                    String jobId = readLine("Enter Job ID: ").toUpperCase();
                    try {
                        List<Application> apps = service.getRankedApplicantsForJob(jobId, company.getId());
                        if (apps.isEmpty()) {
                            System.out.println("No applicants yet for " + jobId);
                        } else {
                            System.out.println("\n--- Ranked Applicants for " + jobId + " ---");
                            for (Application app : apps) {
                                Student s = service.findStudentById(app.getStudentId()).orElse(null);
                                String sInfo = s == null ? app.getStudentId()
                                        : String.format("%s (%s, CGPA %.2f, Skills: %s)",
                                        s.getName(), s.getBranch(), s.getCgpa(), s.getSkills());
                                System.out.printf("%s | Candidate: %s%n", app, sInfo);
                            }
                        }
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                }
                case "4" -> {
                    String jobId = readLine("Enter Job ID: ").toUpperCase();
                    int topN = readInt("How many top candidates to shortlist: ", 1, 100);
                    try {
                        List<Application> shortlisted = service.smartAutoShortlist(jobId, company.getId(), topN);
                        System.out.println("Auto-shortlisted " + shortlisted.size() + " candidate(s):");
                        shortlisted.forEach(System.out::println);
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                }
                case "5" -> {
                    String appId = readLine("Enter Application ID: ").toUpperCase();
                    String slot = readLine("Enter Interview Slot (e.g., 2026-12-15 10:30 AM - Panel A): ");
                    try {
                        service.scheduleInterview(appId, company.getId(), slot);
                        System.out.println("Interview scheduled.");
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                }
                case "6" -> {
                    String appId = readLine("Enter Application ID: ").toUpperCase();
                    String decision = readLine("Select candidate? (yes=SELECTED / no=REJECTED): ");
                    String notes = readLine("Feedback / Notes: ");
                    try {
                        boolean selected = decision.equalsIgnoreCase("yes") || decision.equalsIgnoreCase("y");
                        service.markApplicationDecision(appId, company.getId(), selected, notes);
                        System.out.println("Application updated.");
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                }
                case "7" -> {
                    String jobId = readLine("Enter Job ID to close: ").toUpperCase();
                    try {
                        service.closeJob(jobId, company.getId());
                        System.out.println("Job closed.");
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                }
                case "0" -> {
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    // ---------------- PLACEMENT OFFICER FLOW ----------------

    private void handleOfficerLogin() {
        String email = readLine("Officer Email: ");
        String password = readLine("Password: ");
        if (!service.authenticateOfficer(email, password)) {
            System.out.println("Invalid Placement Officer credentials.");
            return;
        }
        officerMenu();
    }

    private void officerMenu() {
        while (true) {
            System.out.println("\n--- PLACEMENT OFFICER (TPO) PORTAL ---");
            System.out.println("1. View All Companies");
            System.out.println("2. Verify / Unverify a Company");
            System.out.println("3. View All Students & Placement Status");
            System.out.println("4. View All Job Postings");
            System.out.println("5. View Placement Analytics Dashboard");
            System.out.println("6. Export Placement Report to CSV");
            System.out.println("0. Logout");

            String choice = readLine("Select option: ");
            switch (choice) {
                case "1" -> service.getAllCompanies().forEach(System.out::println);
                case "2" -> {
                    String companyId = readLine("Enter Company ID: ").toUpperCase();
                    String verify = readLine("Approve verification? (yes/no): ");
                    try {
                        service.verifyCompany(companyId, verify.equalsIgnoreCase("yes") || verify.equalsIgnoreCase("y"));
                        System.out.println("Company verification status updated.");
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                }
                case "3" -> service.getAllStudents().forEach(System.out::println);
                case "4" -> service.getAllJobs().forEach(System.out::println);
                case "5" -> System.out.println(service.buildAnalyticsReport());
                case "6" -> {
                    String path = readLine("Output CSV filename (default placement_report.csv): ");
                    if (path.isBlank()) {
                        path = "placement_report.csv";
                    }
                    try {
                        service.exportReportCsv(path);
                        System.out.println("Report exported to " + path);
                    } catch (IOException e) {
                        System.out.println("Export failed: " + e.getMessage());
                    }
                }
                case "0" -> {
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    // ---------------- INPUT HELPERS ----------------

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            try {
                int val = Integer.parseInt(readLine(prompt));
                if (val >= min && val <= max) {
                    return val;
                }
                System.out.printf("Please enter an integer between %d and %d.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("Invalid integer. Try again.");
            }
        }
    }

    private double readDouble(String prompt, double min, double max) {
        while (true) {
            try {
                double val = Double.parseDouble(readLine(prompt));
                if (val >= min && val <= max) {
                    return val;
                }
                System.out.printf("Please enter a number between %.2f and %.2f.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Try again.");
            }
        }
    }

    private Set<String> parseCsvSet(String input) {
        if (input == null || input.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(input.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
