package com.placement;

import com.placement.persistence.DataStore;
import com.placement.service.PlacementService;
import com.placement.ui.ConsoleApp;

import java.util.Scanner;

public class Main {
    private static final String DATA_FILE = "placement_data.ser";

    public static void main(String[] args) {
        DataStore dataStore = new DataStore(DATA_FILE);
        PlacementService service = new PlacementService(dataStore);
        try (Scanner scanner = new Scanner(System.in)) {
            ConsoleApp app = new ConsoleApp(service, scanner);
            app.start();
        }
    }
}
