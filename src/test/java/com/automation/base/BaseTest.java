package com.automation.base;

import com.automation.utils.DriverManager;
import com.automation.utils.EvidenceManager;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Parameters;
import org.testng.annotations.Optional;
import java.lang.reflect.Method;

public class BaseTest {

    @Parameters({"platformName"})
    @BeforeMethod
    public void setUp(@Optional("Android") String platformName, Method method) {
        EvidenceManager.setCurrentTestName(method.getName());
        DriverManager.initializeDriver(platformName);
        EvidenceManager.startRecording(DriverManager.getDriver());
    }

    @AfterMethod
    public void tearDown(ITestResult result) {
        String status = result.getStatus() == ITestResult.SUCCESS ? "PASS" : "FAIL";
        String scenarioName = result.getMethod().getMethodName() + "_" + status;
        
        // Take final screenshot and stop recording before quitting the driver
        EvidenceManager.takeScreenshot(DriverManager.getDriver(), scenarioName, "End_Of_Test");
        EvidenceManager.stopRecordingAndSave(DriverManager.getDriver(), scenarioName);
        
        DriverManager.quitDriver();
    }
    
    @AfterSuite
    public void generateReport() {
        EvidenceManager.generateExcelReport();
    }
}
