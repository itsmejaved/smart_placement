package com.placement.model;

import java.io.Serial;
import java.io.Serializable;

public class Company implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private String industry;
    private String location;
    private final String recruiterEmail;
    private String passwordHash;
    private boolean verified;

    public Company(
            String id,
            String name,
            String industry,
            String location,
            String recruiterEmail,
            String passwordHash,
            boolean verified
    ) {
        this.id = id;
        this.name = name;
        this.industry = industry;
        this.location = location;
        this.recruiterEmail = recruiterEmail.toLowerCase();
        this.passwordHash = passwordHash;
        this.verified = verified;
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

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getRecruiterEmail() {
        return recruiterEmail;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    @Override
    public String toString() {
        return String.format(
                "[%s] %s (%s, %s) | Recruiter: %s | %s",
                id, name, industry, location, recruiterEmail,
                verified ? "VERIFIED" : "PENDING VERIFICATION"
        );
    }
}
