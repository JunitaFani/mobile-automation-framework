package com.automation.tests;

import com.automation.engine.KeywordEngine;
import com.automation.utils.ExcelReader;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.automation.base.BaseTest;

public class KeywordLoopTest extends BaseTest {

    @DataProvider(name = "excelLoopDataProvider")
    public Object[][] getExcelLoopData() {
        Map<String, String> dataInfo = ExcelReader.getDataInfo();
        int startRow = 1;
        int endRow = Integer.MAX_VALUE;

        try {
            if (dataInfo.containsKey("Start Data") && !dataInfo.get("Start Data").trim().isEmpty()) {
                startRow = Integer.parseInt(dataInfo.get("Start Data").trim());
            }
            if (dataInfo.containsKey("End Data") && !dataInfo.get("End Data").trim().isEmpty()) {
                endRow = Integer.parseInt(dataInfo.get("End Data").trim());
            }
        } catch (NumberFormatException ignored) {}

        System.out.println("[KeywordLoopTest] Filtering Datatable rows from NO " + startRow + " to " + endRow);

        List<Map<String, String>> allRows = ExcelReader.getDatatableRows();
        List<Map<String, String>> selectedRows = new ArrayList<>();

        for (Map<String, String> row : allRows) {
            try {
                int no = Integer.parseInt(row.get("NO").trim());
                if (no >= startRow && no <= endRow) {
                    selectedRows.add(row);
                }
            } catch (NumberFormatException ignored) {}
        }

        if (selectedRows.isEmpty()) {
            return new Object[0][0];
        }

        Object[][] data = new Object[selectedRows.size()][1];
        for (int i = 0; i < selectedRows.size(); i++) {
            data[i][0] = selectedRows.get(i);
        }
        return data;
    }

    @Test(dataProvider = "excelLoopDataProvider")
    public void testForDataBySheetLoopMatching(Map<String, String> dataRow) {
        String actionSheet = dataRow.get("ACTION");
        if (actionSheet == null || actionSheet.trim().isEmpty()) {
            actionSheet = dataRow.get("Sheet");
        }
        if (actionSheet == null || actionSheet.trim().isEmpty()) {
            actionSheet = dataRow.get("FEATURE");
        }
        if (actionSheet == null || actionSheet.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama sheet (ACTION/Sheet/FEATURE) tidak ditemukan pada Datatable row: " + dataRow);
        }

        String noStr = dataRow.getOrDefault("NO", "");
        System.out.println("--- Running KeywordLoopTest dynamically for active sheet: " + actionSheet + " | NO: " + noStr + " ---");

        KeywordEngine engine = new KeywordEngine();
        engine.resetScreenshotCounter(actionSheet);
        try {
            engine.executeTestSuiteFromExcel(actionSheet, dataRow);
            Assert.assertTrue(true, "Dynamic execution from Excel sheet completed successfully.");
        } catch (Exception e) {
            Assert.fail("Execution failed for row NO " + noStr + ": " + e.getMessage(), e);
        }
    }
}
