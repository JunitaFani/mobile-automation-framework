package com.automation.base;

import com.automation.utils.DriverManager;
import com.automation.utils.EvidenceManager;
import com.automation.utils.ExcelReader;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;

import org.testng.annotations.BeforeSuite;

import java.lang.reflect.Method;
import java.util.Map;

public class BaseTest {

    @BeforeSuite
    public void setupSuite() {
        EvidenceManager.initNewRunFolder();
    }

    @Parameters({"browserName", "deviceType"})

    @BeforeMethod
    public void setUp(@Optional("") String browserName, @Optional("") String deviceType, Method method) {
        if (browserName == null || browserName.trim().isEmpty()) {
            Map<String, String> dataInfo = ExcelReader.getDataInfo();
            String browserConfig = dataInfo.getOrDefault("Browser", "chrome");
            String cfgLower = browserConfig.toLowerCase().trim();
            browserName = (cfgLower.contains("firefox") || cfgLower.contains("ff")) ? "firefox" : "chrome";
            deviceType = cfgLower.contains("mobile") ? "mobile" : "desktop";
        }
        String testIdentifier = method.getName() + "_" + browserName + "_" + deviceType;
        EvidenceManager.setCurrentTestName(testIdentifier);
        DriverManager.initializeDriver(browserName, deviceType);
        EvidenceManager.startRecording(DriverManager.getDriver());
    }

    @AfterMethod
    public void tearDown(ITestResult result) {
        String status = result.getStatus() == ITestResult.SUCCESS ? "PASS" : "FAIL";
        String scenarioName = EvidenceManager.getCurrentTestName() + "_" + status;
        
        try {
            if (DriverManager.getDriver() != null) {
                EvidenceManager.takeScreenshot(DriverManager.getDriver(), scenarioName, "End_Of_Test");
                EvidenceManager.stopRecordingAndSave(DriverManager.getDriver(), scenarioName);
            }
        } catch (Exception e) {
            System.out.println("TearDown notice: " + e.getMessage());
        } finally {
            DriverManager.quitDriver();
        }
    }
    
    @AfterSuite
    public void generateReport() {
        EvidenceManager.generateExcelReport();
        ExcelReader.flushDatatableStatusToExcel();
    }
}
