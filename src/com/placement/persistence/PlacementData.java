package com.placement.persistence;

import com.placement.model.Application;
import com.placement.model.Company;
import com.placement.model.JobPosting;
import com.placement.model.Student;

import java.io.Serial;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

public class PlacementData implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public final Map<String, Student> students = new LinkedHashMap<>();
    public final Map<String, Company> companies = new LinkedHashMap<>();
    public final Map<String, JobPosting> jobs = new LinkedHashMap<>();
    public final Map<String, Application> applications = new LinkedHashMap<>();
    public int studentSeq = 100;
    public int companySeq = 100;
    public int jobSeq = 100;
    public int applicationSeq = 1000;
}
