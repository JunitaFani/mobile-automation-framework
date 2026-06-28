package com.automation.tests;

import com.automation.base.BaseTest;
import com.automation.pages.SampleAppPage;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SampleTest extends BaseTest {

    @Test
    public void testSuccessfulLogin() {
        SampleAppPage samplePage = new SampleAppPage();
        
        samplePage.navigateToLogin();
        samplePage.login("alice", "mypassword");
        
        String message = samplePage.getSuccessMessage();
        Assert.assertTrue(message.contains("Success") || message.contains("logged in"), "Login was not successful!");
    }
}
