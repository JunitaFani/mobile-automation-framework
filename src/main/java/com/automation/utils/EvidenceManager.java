package com.automation.utils;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.screenrecording.CanRecordScreen;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.io.*;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class EvidenceManager {
    private static final String BASE_DIR = "C:\\Users\\user\\.gemini\\antigravity-ide\\scratch\\Evidence";
    private static final String PROJECT_NAME = "mobile-automation-framework";
    
    // Store screenshots per scenario
    private static final Map<String, List<File>> scenarioScreenshots = new ConcurrentHashMap<>();
    
    // Track current test name per thread
    private static final ThreadLocal<String> currentTestName = new ThreadLocal<>();
    
    public static void setCurrentTestName(String testName) {
        currentTestName.set(testName);
    }
    
    public static String getCurrentTestName() {
        return currentTestName.get() != null ? currentTestName.get() : "Unknown_Scenario";
    }

    public static void startRecording(AppiumDriver driver) {
        if (driver instanceof CanRecordScreen) {
            try {
                ((CanRecordScreen) driver).startRecordingScreen();
            } catch (Exception e) {
                System.out.println("Warning: Cannot start screen recording - " + e.getMessage());
            }
        }
    }

    public static void stopRecordingAndSave(AppiumDriver driver, String testName) {
        if (driver instanceof CanRecordScreen) {
            try {
                String base64Video = ((CanRecordScreen) driver).stopRecordingScreen();
                byte[] videoData = Base64.getDecoder().decode(base64Video);
                saveFile(videoData, testName + ".mp4");
            } catch (Exception e) {
                System.out.println("Warning: Cannot save screen recording - " + e.getMessage());
            }
        }
    }

    public static void takeScreenshot(AppiumDriver driver, String scenarioName, String stepName) {
        if (driver instanceof TakesScreenshot) {
            try {
                byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
                String fileName = scenarioName + "_" + stepName + "_" + System.currentTimeMillis() + ".png";
                File savedFile = saveFile(screenshot, fileName);
                
                if (savedFile != null) {
                    scenarioScreenshots.computeIfAbsent(scenarioName, k -> new ArrayList<>()).add(savedFile);
                }
            } catch (Exception e) {
                System.out.println("Warning: Cannot save screenshot - " + e.getMessage());
            }
        }
    }

    private static File saveFile(byte[] data, String fileName) {
        String dateFolder = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        File directory = new File(BASE_DIR + File.separator + PROJECT_NAME + File.separator + dateFolder);
        
        if (!directory.exists()) {
            directory.mkdirs();
        }
        
        File file = new File(directory, fileName);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(data);
            System.out.println("Saved evidence: " + file.getAbsolutePath());
            return file;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void generateExcelReport() {
        if (scenarioScreenshots.isEmpty()) {
            System.out.println("No screenshots to generate Excel report.");
            return;
        }

        String dateFolder = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        File directory = new File(BASE_DIR + File.separator + PROJECT_NAME + File.separator + dateFolder);
        if (!directory.exists()) directory.mkdirs();

        String excelFileName = "TestReport_" + System.currentTimeMillis() + ".xlsx";
        File excelFile = new File(directory, excelFileName);

        try (Workbook workbook = new XSSFWorkbook(); FileOutputStream fos = new FileOutputStream(excelFile)) {
            for (Map.Entry<String, List<File>> entry : scenarioScreenshots.entrySet()) {
                String scenarioName = entry.getKey();
                String sheetName = scenarioName.replaceAll("[\\\\/?*\\[\\]]", "_");
                if (sheetName.length() > 31) {
                    sheetName = sheetName.substring(0, 31);
                }
                
                Sheet sheet = workbook.createSheet(sheetName);
                List<File> screenshots = entry.getValue();
                
                int currentRow = 0;
                CreationHelper helper = workbook.getCreationHelper();
                Drawing<?> drawing = sheet.createDrawingPatriarch();

                for (File imgFile : screenshots) {
                    try {
                        byte[] bytes = Files.readAllBytes(imgFile.toPath());
                        int pictureIdx = workbook.addPicture(bytes, Workbook.PICTURE_TYPE_PNG);
                        
                        Row labelRow = sheet.createRow(currentRow++);
                        labelRow.createCell(0).setCellValue(imgFile.getName());

                        ClientAnchor anchor = helper.createClientAnchor();
                        anchor.setCol1(0);
                        anchor.setRow1(currentRow);
                        
                        Picture pict = drawing.createPicture(anchor, pictureIdx);
                        pict.resize(0.3); // Scale image to 30% to fit better in excel cells
                        
                        currentRow += 35; // Advance rows for next image
                    } catch (IOException e) {
                        System.out.println("Could not add image to excel: " + imgFile.getName());
                    }
                }
            }
            workbook.write(fos);
            System.out.println("Generated Excel Report: " + excelFile.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("Failed to create Excel report: " + e.getMessage());
        }
    }
}
