package com.automation.utils;

import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

public class TestListener implements ITestListener {

    @Override
    public void onTestStart(ITestResult result) {
        System.out.println("--- Starting Test: " + result.getMethod().getMethodName() + " ---");
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        System.out.println("--- Test PASSED: " + result.getMethod().getMethodName() + " ---");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        System.err.println("--- Test FAILED: " + result.getMethod().getMethodName() + " ---");
        System.err.println("Error details: " + result.getThrowable().getMessage());
        
        try {
            if (DriverManager.getDriver() != null) {
                String testName = EvidenceManager.getCurrentTestName();
                EvidenceManager.takeScreenshot(DriverManager.getDriver(), testName, "Failure_Screenshot");
            }
        } catch (Exception e) {
            System.err.println("Could not capture failure screenshot: " + e.getMessage());
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        System.out.println("--- Test SKIPPED: " + result.getMethod().getMethodName() + " ---");
    }

    @Override
    public void onTestFailedButWithinSuccessPercentage(ITestResult result) {}

    @Override
    public void onStart(ITestContext context) {}

    @Override
    public void onFinish(ITestContext context) {}
}
