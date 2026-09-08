package com.automation.utils;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openqa.selenium.By;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ExcelReader {

    private static final String EXCEL_PATH = System.getProperty("user.dir") + 
            File.separator + "src" + File.separator + "test" + File.separator + "resources" + 
            File.separator + "testdata" + File.separator + "Teras Rumah Bank BSN.xlsm";

    private static final Map<String, String> xpathMap = new HashMap<>();
    private static final Map<Integer, String[]> datatableStatusMap = new ConcurrentHashMap<>();

    static {
        loadXPaths();
    }

    public static synchronized void loadXPaths() {
        File file = new File(EXCEL_PATH);
        if (!file.exists()) {
            System.err.println("Excel locator file not found at: " + EXCEL_PATH);
            return;
        }

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet("XPATH");
            if (sheet == null) return;

            xpathMap.clear();
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                Cell objCell = row.getCell(0);
                Cell xpathCell = row.getCell(1);

                if (objCell != null && xpathCell != null) {
                    String objName = getCellValueAsString(objCell).trim();
                    String xpathVal = getCellValueAsString(xpathCell).trim();
                    if (!objName.isEmpty() && !xpathVal.isEmpty()) {
                        xpathMap.put(objName, xpathVal);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to load XPaths from Excel: " + e.getMessage());
        }
    }

    public static String getXPathString(String objectName) {
        if (!xpathMap.containsKey(objectName)) {
            loadXPaths();
        }
        String xpath = xpathMap.get(objectName);
        if (xpath == null) {
            throw new IllegalArgumentException("XPath object '" + objectName + "' not found in Excel sheet 'XPATH'");
        }
        return xpath;
    }

    public static By getByXPath(String objectName) {
        return By.xpath(getXPathString(objectName));
    }

    public static Map<String, String> getDataInfo() {
        Map<String, String> infoMap = new HashMap<>();
        File file = new File(EXCEL_PATH);
        if (!file.exists()) return infoMap;

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet("DATA_INFO");
            if (sheet != null && sheet.getLastRowNum() >= 1) {
                Row headerRow = sheet.getRow(0);
                Row dataRow = sheet.getRow(1);
                if (headerRow != null && dataRow != null) {
                    for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                        String key = getCellValueAsString(headerRow.getCell(c)).trim();
                        String val = getCellValueAsString(dataRow.getCell(c)).trim();
                        infoMap.put(key, val);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error reading DATA_INFO: " + e.getMessage());
        }
        return infoMap;
    }

    public static List<Map<String, String>> getDatatableRows() {
        List<Map<String, String>> list = new ArrayList<>();
        File file = new File(EXCEL_PATH);
        if (!file.exists()) return list;

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet("Datatable");
            if (sheet == null) return list;

            Row headerRow = sheet.getRow(0);
            if (headerRow == null) return list;

            List<String> headers = new ArrayList<>();
            for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                headers.add(getCellValueAsString(headerRow.getCell(c)).trim());
            }

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row dataRow = sheet.getRow(r);
                if (dataRow == null) continue;

                Map<String, String> rowMap = new HashMap<>();
                for (int c = 0; c < headers.size(); c++) {
                    String colHeader = headers.get(c);
                    String val = getCellValueAsString(dataRow.getCell(c)).trim();
                    rowMap.put(colHeader, val);
                }

                if (rowMap.containsKey("NO") && !rowMap.get("NO").isEmpty()) {
                    list.add(rowMap);
                }
            }
        } catch (Exception e) {
            System.err.println("Error reading Datatable: " + e.getMessage());
        }
        return list;
    }

    public static List<Map<String, String>> getDataBySheet(String sheetName, String targetNo) {
        List<Map<String, String>> list = new ArrayList<>();
        File file = new File(EXCEL_PATH);
        if (!file.exists()) return list;

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet(sheetName);
            if (sheet == null) {
                System.err.println("Sheet '" + sheetName + "' not found in Excel file.");
                return list;
            }

            Row headerRow = sheet.getRow(0);
            if (headerRow == null) return list;

            List<String> headers = new ArrayList<>();
            for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                headers.add(getCellValueAsString(headerRow.getCell(c)).trim());
            }

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row dataRow = sheet.getRow(r);
                if (dataRow == null) continue;

                Map<String, String> rowMap = new HashMap<>();
                for (int c = 0; c < headers.size(); c++) {
                    String colHeader = headers.get(c);
                    if (colHeader.isEmpty()) continue;
                    String val = getCellValueAsString(dataRow.getCell(c)).trim();
                    rowMap.put(colHeader, val);
                }

                String rowNo = rowMap.getOrDefault("NO", "").trim();
                if (targetNo == null || targetNo.trim().isEmpty() || isNoMatching(rowNo, targetNo)) {
                    list.add(rowMap);
                }
            }
        } catch (Exception e) {
            System.err.println("Error reading sheet " + sheetName + ": " + e.getMessage());
        }
        return list;
    }

    private static boolean isNoMatching(String rowNo, String targetNo) {
        if (rowNo.equalsIgnoreCase(targetNo.trim())) return true;
        try {
            double d1 = Double.parseDouble(rowNo);
            double d2 = Double.parseDouble(targetNo.trim());
            return Math.abs(d1 - d2) < 0.0001;
        } catch (NumberFormatException e) {
            return false;
        }
    }


    public static List<Map<String, String>> getTestSteps(String sheetName) {
        List<Map<String, String>> stepList = new ArrayList<>();
        File file = new File(EXCEL_PATH);
        if (!file.exists()) return stepList;

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet(sheetName);
            if (sheet == null) return stepList;

            for (int i = 2; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String keyword = getCellValueAsString(row.getCell(2));
                if (keyword == null || keyword.trim().isEmpty()) continue;

                Map<String, String> step = new HashMap<>();
                step.put("Keyword", keyword.trim());
                step.put("Pagename", getCellValueAsString(row.getCell(3)));
                step.put("ObjectName", getCellValueAsString(row.getCell(4)));
                step.put("ObjectType", getCellValueAsString(row.getCell(5)));
                step.put("Value", getCellValueAsString(row.getCell(6)));

                stepList.add(step);
            }
        } catch (Exception e) {
            System.err.println("Error reading test steps for sheet " + sheetName + ": " + e.getMessage());
        }
        return stepList;
    }

    public static void setRowStatus(int rowNo, String status, String keterangan) {
        datatableStatusMap.put(rowNo, new String[]{status, keterangan});
    }

    public static synchronized void flushDatatableStatusToExcel() {
        if (datatableStatusMap.isEmpty()) return;
        File file = new File(EXCEL_PATH);
        if (!file.exists()) return;

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet("Datatable");
            if (sheet == null) return;

            Row headerRow = sheet.getRow(0);
            int statusCol = -1;
            int ketCol = -1;
            int noCol = -1;

            for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                String header = getCellValueAsString(headerRow.getCell(c)).trim();
                if ("NO".equalsIgnoreCase(header)) noCol = c;
                if ("STATUS".equalsIgnoreCase(header)) statusCol = c;
                if ("KETERANGAN".equalsIgnoreCase(header)) ketCol = c;
            }

            if (statusCol == -1 || noCol == -1) return;

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String valNoStr = getCellValueAsString(row.getCell(noCol)).trim();
                if (!valNoStr.isEmpty()) {
                    try {
                        int currentNo = Integer.parseInt(valNoStr);
                        if (datatableStatusMap.containsKey(currentNo)) {
                            String[] statusData = datatableStatusMap.get(currentNo);
                            Cell cellStatus = row.getCell(statusCol, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
                            cellStatus.setCellValue(statusData[0]);

                            if (ketCol != -1) {
                                Cell cellKet = row.getCell(ketCol, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
                                cellKet.setCellValue(statusData[1] != null ? statusData[1] : "");
                            }
                        }
                    } catch (NumberFormatException ignored) {}
                }
            }

            try (FileOutputStream fos = new FileOutputStream(file)) {
                workbook.write(fos);
                System.out.println("Flushed Datatable Statuses to Excel successfully!");
            }

        } catch (Exception e) {
            System.err.println("Failed to flush Datatable status to Excel: " + e.getMessage());
        }
    }

    private static String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING: return cell.getStringCellValue();
            case NUMERIC: return String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN: return String.valueOf(cell.getBooleanCellValue());
            case FORMULA: return cell.getCellFormula();
            default: return "";
        }
    }
}
