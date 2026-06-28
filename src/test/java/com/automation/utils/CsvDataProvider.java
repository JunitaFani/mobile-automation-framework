package com.automation.utils;

import org.testng.annotations.DataProvider;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CsvDataProvider {

    @DataProvider(name = "loginData")
    public static Object[][] getLoginData() {
        String csvFile = "src/test/resources/testdata/login_data.csv";
        List<Object[]> data = new ArrayList<>();
        
        try (BufferedReader br = new BufferedReader(new FileReader(csvFile))) {
            String line;
            boolean isHeader = true;
            while ((line = br.readLine()) != null) {
                if (isHeader) {
                    isHeader = false; // Skip the header row
                    continue;
                }
                String[] fields = line.split(",", -1); // Keep empty strings for empty fields
                if (fields.length == 5) {
                    data.add(new Object[] {fields[0], fields[1], fields[2], fields[3], fields[4]});
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        
        return data.toArray(new Object[0][0]);
    }
}
