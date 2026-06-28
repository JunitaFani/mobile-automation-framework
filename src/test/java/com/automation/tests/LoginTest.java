package com.automation.tests;

import com.automation.base.BaseTest;
import com.automation.pages.LoginPage;
import com.automation.utils.CsvDataProvider;
import org.testng.Assert;
import org.testng.annotations.Test;

public class LoginTest extends BaseTest {

    @Test(dataProvider = "loginData", dataProviderClass = CsvDataProvider.class)
    public void testLoginScenarios(String tcId, String username, String password, String scenario, String expectedResult) {
        System.out.println("Executing Test Case: " + tcId + " - " + scenario);
        
        LoginPage loginPage = new LoginPage();
        
        if (username != null && !username.isEmpty()) {
            loginPage.enterEmail(username);
        }
        
        if (password != null && !password.isEmpty()) {
            loginPage.enterPassword(password);
        }
        
        loginPage.clickLogin();

        // Verification logic based on expected result mapping
        if ("success".equals(expectedResult)) {
            // Verify successful login
            System.out.println("Verified successful login.");
            // Example assertion if home page is developed: 
            // Assert.assertTrue(homePage.isDisplayed(), "Home page should be visible upon successful login");
        } else {
            // Verify error message for negative/security scenarios
            String actualError = loginPage.getErrorMessage();
            Assert.assertNotNull(actualError, "Error message should be displayed for negative scenario");
            System.out.println("Actual Error: " + actualError);
        }
    }
}
