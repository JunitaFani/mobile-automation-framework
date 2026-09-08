package com.automation.utils;

import io.appium.java_client.screenrecording.CanRecordScreen;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chromium.ChromiumDriver;
import org.openqa.selenium.firefox.HasFullPageScreenshot;

import java.io.*;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public class EvidenceManager {
    private static final String BASE_DIR = "C:\\Users\\user\\.gemini\\antigravity-ide\\scratch\\Evidence";
    private static final String PROJECT_NAME = "mobile-automation-framework";
    
    // Store screenshots per scenario
    private static final Map<String, List<File>> scenarioScreenshots = new ConcurrentHashMap<>();
    
    // Track current test run session folder
    private static String currentRunFolder = "Run_" + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
    private static boolean isReportGenerated = false;

    public static synchronized void initNewRunFolder() {
        currentRunFolder = "Run_" + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
        scenarioScreenshots.clear();
        isReportGenerated = false;
    }

    public static synchronized String getCurrentRunFolder() {
        if (currentRunFolder == null || currentRunFolder.isEmpty()) {
            initNewRunFolder();
        }
        return currentRunFolder;
    }

    public static File getRunDirectory() {
        String dateFolder = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        File directory = new File(BASE_DIR + File.separator + PROJECT_NAME + File.separator + dateFolder + File.separator + getCurrentRunFolder());
        if (!directory.exists()) {
            directory.mkdirs();
        }
        return directory;
    }

    // Track current test name per thread
    private static final ThreadLocal<String> currentTestName = new ThreadLocal<>();
    private static final ThreadLocal<String> currentDataNo = ThreadLocal.withInitial(() -> "001");
    private static final ThreadLocal<Integer> screenshotCounter = ThreadLocal.withInitial(() -> 1);

    
    public static void setCurrentTestName(String testName) {
        currentTestName.set(testName);
    }
    
    public static String getCurrentTestName() {
        return currentTestName.get() != null ? currentTestName.get() : "Unknown_Scenario";
    }

    public static void setCurrentDataNo(String rawNo) {
        if (rawNo != null && !rawNo.trim().isEmpty()) {
            try {
                int noInt = Integer.parseInt(rawNo.trim());
                currentDataNo.set(String.format("%03d", noInt));
            } catch (NumberFormatException e) {
                currentDataNo.set(rawNo.trim());
            }
        } else {
            currentDataNo.set("001");
        }
        screenshotCounter.set(1);
    }

    public static String getCurrentDataNo() {
        return currentDataNo.get() != null ? currentDataNo.get() : "001";
    }

    public static String formatDataNo(String rawNo) {
        if (rawNo == null || rawNo.trim().isEmpty()) return getCurrentDataNo();
        try {
            int noInt = Integer.parseInt(rawNo.trim());
            return String.format("%03d", noInt);
        } catch (NumberFormatException e) {
            return rawNo.trim();
        }
    }

    private static String getNextCounterString() {
        int count = screenshotCounter.get();
        screenshotCounter.set(count + 1);
        return String.format("%03d", count);
    }

    public static void startRecording(WebDriver driver) {
        if (driver instanceof CanRecordScreen) {
            try {
                ((CanRecordScreen) driver).startRecordingScreen();
            } catch (Exception e) {
                System.out.println("Notice: Screen recording not supported for this driver type.");
            }
        }
    }

    public static void stopRecordingAndSave(WebDriver driver, String testName) {
        if (driver instanceof CanRecordScreen) {
            try {
                String base64Video = ((CanRecordScreen) driver).stopRecordingScreen();
                byte[] videoData = Base64.getDecoder().decode(base64Video);
                saveFile(videoData, testName + ".mp4");
            } catch (Exception e) {
                System.out.println("Notice: Screen recording save skipped - " + e.getMessage());
            }
        }
    }

    public static void takeScreenshot(WebDriver driver, String scenarioName, String stepName) {
        takeScreenshot(driver, scenarioName, stepName, getCurrentDataNo());
    }

    public static void takeScreenshot(WebDriver driver, String scenarioName, String stepName, String dataNo) {
        if (driver instanceof TakesScreenshot) {
            try {
                byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
                String cleanStep = stepName.replaceAll("[^a-zA-Z0-9_-]", "_");
                String formattedNo = formatDataNo(dataNo);
                String counterStr = getNextCounterString();
                String fileName = scenarioName + "_" + cleanStep + "_" + formattedNo + "_" + counterStr + ".png";
                File savedFile = saveFile(screenshot, fileName);
                
                if (savedFile != null) {
                    scenarioScreenshots.computeIfAbsent(scenarioName, k -> new ArrayList<>()).add(savedFile);
                }
            } catch (Exception e) {
                System.out.println("Warning: Cannot save screenshot - " + e.getMessage());
            }
        }
    }

    public static void takeFullPageScreenshot(WebDriver driver, String scenarioName, String stepName) {
        takeFullPageScreenshot(driver, scenarioName, stepName, getCurrentDataNo());
    }

    public static void takeFullPageScreenshot(WebDriver driver, String scenarioName, String stepName, String dataNo) {
        if (driver == null) return;
        byte[] screenshot = null;

        try {
            // 1. Firefox Full Page Screenshot
            if (driver instanceof HasFullPageScreenshot) {
                screenshot = ((HasFullPageScreenshot) driver).getFullPageScreenshotAs(OutputType.BYTES);
            } 
            // 2. Chromium (Chrome/Edge) CDP Full Page Screenshot
            else if (driver instanceof ChromiumDriver) {
                ChromiumDriver chromiumDriver = (ChromiumDriver) driver;
                Map<String, Object> layoutMetrics = chromiumDriver.executeCdpCommand("Page.getLayoutMetrics", new HashMap<>());
                Map<String, Object> contentSize = (Map<String, Object>) layoutMetrics.get("contentSize");

                long width = ((Number) contentSize.get("width")).longValue();
                long height = ((Number) contentSize.get("height")).longValue();

                Map<String, Object> clip = new HashMap<>();
                clip.put("x", 0);
                clip.put("y", 0);
                clip.put("width", width);
                clip.put("height", height);
                clip.put("scale", 1);

                Map<String, Object> params = new HashMap<>();
                params.put("format", "png");
                params.put("captureBeyondViewport", true);
                params.put("clip", clip);

                Map<String, Object> result = chromiumDriver.executeCdpCommand("Page.captureScreenshot", params);
                String base64Data = (String) result.get("data");
                if (base64Data != null) {
                    screenshot = Base64.getDecoder().decode(base64Data);
                }
            }
        } catch (Exception e) {
            System.out.println("Notice: Full page screenshot CDP/Firefox API skipped (" + e.getMessage() + "), using fallback.");
        }

        // Fallback to standard screenshot if full page screenshot wasn't captured
        if (screenshot == null && driver instanceof TakesScreenshot) {
            try {
                screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            } catch (Exception e) {
                System.out.println("Warning: Cannot save screenshot - " + e.getMessage());
                return;
            }
        }

        if (screenshot != null) {
            String cleanStep = stepName.replaceAll("[^a-zA-Z0-9_-]", "_");
            String formattedNo = formatDataNo(dataNo);
            String counterStr = getNextCounterString();
            String fileName = scenarioName + "_" + cleanStep + "_WholePage_" + formattedNo + "_" + counterStr + ".png";
            File savedFile = saveFile(screenshot, fileName);

            if (savedFile != null) {
                scenarioScreenshots.computeIfAbsent(scenarioName, k -> new ArrayList<>()).add(savedFile);
            }
        }
    }

    public static void takeScrollPartScreenshots(WebDriver driver, String scenarioName, String stepName) {
        takeScrollPartScreenshots(driver, scenarioName, stepName, getCurrentDataNo());
    }

    public static void takeScrollPartScreenshots(WebDriver driver, String scenarioName, String stepName, String dataNo) {
        if (driver == null || !(driver instanceof TakesScreenshot)) return;
        try {
            org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver;
            long totalHeight = ((Number) js.executeScript("return Math.max(document.body.scrollHeight, document.body.offsetHeight, document.documentElement.clientHeight, document.documentElement.scrollHeight, document.documentElement.offsetHeight);")).longValue();
            long viewportHeight = ((Number) js.executeScript("return window.innerHeight;")).longValue();

            if (viewportHeight <= 0) viewportHeight = 800;

            long currentScroll = 0;
            int partIndex = 1;

            js.executeScript("window.scrollTo(0, 0);");
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}

            while (currentScroll < totalHeight) {
                js.executeScript("window.scrollTo(0, " + currentScroll + ");");
                try { Thread.sleep(500); } catch (InterruptedException ignored) {}

                byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
                String cleanStep = stepName.replaceAll("[^a-zA-Z0-9_-]", "_");
                String formattedNo = formatDataNo(dataNo);
                String counterStr = getNextCounterString();

                String fileName = scenarioName + "_" + cleanStep + "_Part" + partIndex + "_" + formattedNo + "_" + counterStr + ".png";
                File savedFile = saveFile(screenshot, fileName);

                if (savedFile != null) {
                    scenarioScreenshots.computeIfAbsent(scenarioName, k -> new ArrayList<>()).add(savedFile);
                }

            partIndex++;
                currentScroll += viewportHeight;
                if (currentScroll >= totalHeight) break;
            }

        } catch (Exception e) {
            System.out.println("Warning: Cannot save scroll part screenshot - " + e.getMessage());
            takeScreenshot(driver, scenarioName, stepName, dataNo);
        } finally {
            try {
                org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver;
                js.executeScript("window.scrollTo(0, 0);");
                Thread.sleep(800);
            } catch (Exception ignored) {}
        }
    }




    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                if (!scenarioScreenshots.isEmpty()) {
                    System.out.println("\n==================================================");
                    System.out.println("   [ShutdownHook] Auto-Generating Excel Report    ");
                    System.out.println("==================================================");
                    generateExcelReport();
                    ExcelReader.flushDatatableStatusToExcel();
                }
            } catch (Exception ignored) {}
        }));
    }

    private static byte[] compressImageBytes(byte[] rawData, String fileName) {
        if (rawData == null || rawData.length == 0) return rawData;
        try (ByteArrayInputStream bais = new ByteArrayInputStream(rawData)) {
            BufferedImage originalImage = ImageIO.read(bais);
            if (originalImage == null) return rawData;

            int originalWidth = originalImage.getWidth();
            int originalHeight = originalImage.getHeight();

            int targetWidth = Math.min(originalWidth, 1280);
            int targetHeight = (int) ((double) originalHeight * targetWidth / originalWidth);

            BufferedImage resizedImage = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2d = resizedImage.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.drawImage(originalImage, 0, 0, targetWidth, targetHeight, null);
            g2d.dispose();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
            if (writers.hasNext()) {
                ImageWriter writer = writers.next();
                try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
                    writer.setOutput(ios);
                    ImageWriteParam param = writer.getDefaultWriteParam();
                    if (param.canWriteCompressed()) {
                        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                        param.setCompressionQuality(0.80f); // 80% JPEG quality for high clarity & small size
                    }
                    writer.write(null, new IIOImage(resizedImage, null, null), param);
                }
                writer.dispose();
                byte[] compressed = baos.toByteArray();
                System.out.println("[EvidenceManager] Compressed screenshot '" + fileName + "' (" + (rawData.length / 1024) + " KB -> " + (compressed.length / 1024) + " KB)");
                return compressed;
            }
        } catch (Exception e) {
            System.out.println("Notice: Screenshot compression skipped (" + e.getMessage() + ")");
        }
        return rawData;
    }

    private static File saveFile(byte[] data, String fileName) {
        File directory = getRunDirectory();
        
        if (fileName.toLowerCase().endsWith(".png")) {
            fileName = fileName.substring(0, fileName.length() - 4) + ".jpg";
        }
        byte[] finalData = compressImageBytes(data, fileName);

        File file = new File(directory, fileName);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(finalData);
            System.out.println("Saved evidence: " + file.getAbsolutePath());
            return file;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static synchronized void generateExcelReport() {
        if (isReportGenerated) {
            return;
        }
        if (scenarioScreenshots.isEmpty()) {
            System.out.println("No screenshots to generate Excel report.");
            return;
        }
        isReportGenerated = true;

        File directory = getRunDirectory();
        String excelFileName = "TestReport_" + System.currentTimeMillis() + ".xlsx";
        File excelFile = new File(directory, excelFileName);

        try (Workbook workbook = new XSSFWorkbook(); FileOutputStream fos = new FileOutputStream(excelFile)) {
            int sheetIndex = 1;
            for (Map.Entry<String, List<File>> entry : scenarioScreenshots.entrySet()) {
                String scenarioName = entry.getKey();
                String cleanName = scenarioName.replaceAll("[\\\\/?*\\[\\]]", "_");
                if (cleanName.length() > 25) {
                    cleanName = cleanName.substring(cleanName.length() - 25);
                }
                String sheetName = sheetIndex + "_" + cleanName;
                sheetIndex++;
                
                Sheet sheet = workbook.createSheet(sheetName);
                for (int col = 0; col <= 10; col++) {
                    sheet.setColumnWidth(col, 3000);
                }

                List<File> screenshots = entry.getValue();
                
                int currentRow = 0;
                CreationHelper helper = workbook.getCreationHelper();
                Drawing<?> drawing = sheet.createDrawingPatriarch();

                for (File imgFile : screenshots) {
                    try {
                        byte[] bytes = Files.readAllBytes(imgFile.toPath());
                        int pictureType = (imgFile.getName().toLowerCase().endsWith(".jpg") || imgFile.getName().toLowerCase().endsWith(".jpeg"))
                                ? Workbook.PICTURE_TYPE_JPEG : Workbook.PICTURE_TYPE_PNG;
                        int pictureIdx = workbook.addPicture(bytes, pictureType);
                        
                        Row labelRow = sheet.createRow(currentRow);
                        labelRow.setHeightInPoints(22f);
                        CellStyle labelStyle = workbook.createCellStyle();
                        Font font = workbook.createFont();
                        font.setBold(true);
                        font.setFontHeightInPoints((short) 11);
                        labelStyle.setFont(font);
                        Cell cell = labelRow.createCell(0);
                        cell.setCellValue("Evidence: " + imgFile.getName());
                        cell.setCellStyle(labelStyle);
                        currentRow++;

                        int imgWidth = 800;
                        int imgHeight = 600;
                        try (ByteArrayInputStream bais = new ByteArrayInputStream(bytes)) {
                            BufferedImage bimg = ImageIO.read(bais);
                            if (bimg != null) {
                                imgWidth = bimg.getWidth();
                                imgHeight = bimg.getHeight();
                            }
                        } catch (Exception ignored) {}

                        double targetWidthPx = Math.min(imgWidth, 600);
                        double scale = targetWidthPx / imgWidth;
                        double displayHeightPx = imgHeight * scale;
                        
                        int rowSpan = Math.max(8, (int) Math.ceil(displayHeightPx / 24.0));
                        int startRow = currentRow;
                        int endRow = startRow + rowSpan;

                        for (int r = startRow; r <= endRow + 1; r++) {
                            Row rObj = sheet.createRow(r);
                            rObj.setHeightInPoints(18f);
                        }

                        ClientAnchor anchor = helper.createClientAnchor();
                        anchor.setCol1(0);
                        anchor.setRow1(startRow);
                        anchor.setCol2(8);
                        anchor.setRow2(endRow);
                        anchor.setAnchorType(ClientAnchor.AnchorType.MOVE_AND_RESIZE);

                        drawing.createPicture(anchor, pictureIdx);

                        currentRow = endRow + 3;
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
