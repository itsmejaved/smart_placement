package com.placement.persistence;

import com.placement.model.Student;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Collection;

public class DataStore {
    private final String dataFilePath;

    public DataStore(String dataFilePath) {
        this.dataFilePath = dataFilePath;
    }

    public PlacementData load() {
        File file = new File(dataFilePath);
        if (!file.exists()) {
            return null;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            return (PlacementData) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Warning: Could not load saved state (" + e.getMessage() + "). Starting fresh.");
            return null;
        }
    }

    public void save(PlacementData data) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(dataFilePath))) {
            oos.writeObject(data);
        } catch (IOException e) {
            System.err.println("Error saving data: " + e.getMessage());
        }
    }

    public void exportPlacementReportCsv(String csvPath, Collection<Student> students) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(csvPath))) {
            writer.write("StudentID,Name,Email,Branch,CGPA,Backlogs,GraduationYear,Status,PlacedCompany,PackageLPA");
            writer.newLine();
            for (Student s : students) {
                writer.write(String.format("%s,%s,%s,%s,%.2f,%d,%d,%s,%s,%.2f",
                        escapeCsv(s.getId()),
                        escapeCsv(s.getName()),
                        escapeCsv(s.getEmail()),
                        escapeCsv(s.getBranch()),
                        s.getCgpa(),
                        s.getActiveBacklogs(),
                        s.getGraduationYear(),
                        s.isPlaced() ? "PLACED" : "UNPLACED",
                        s.isPlaced() ? escapeCsv(s.getPlacedCompany()) : "N/A",
                        s.isPlaced() ? s.getOfferedPackageLpa() : 0.0
                ));
                writer.newLine();
            }
        }
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
