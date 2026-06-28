package com.automation.pages;

import com.automation.base.BasePage;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import org.openqa.selenium.WebElement;

public class SampleAppPage extends BasePage {

    @AndroidFindBy(accessibility = "Login Screen")
    @iOSXCUITFindBy(accessibility = "Login Screen")
    private WebElement loginScreenMenu;

    @AndroidFindBy(accessibility = "username")
    @iOSXCUITFindBy(accessibility = "username")
    private WebElement usernameInput;

    @AndroidFindBy(accessibility = "password")
    @iOSXCUITFindBy(accessibility = "password")
    private WebElement passwordInput;

    @AndroidFindBy(accessibility = "loginBtn")
    @iOSXCUITFindBy(accessibility = "loginBtn")
    private WebElement loginButton;
    
    @AndroidFindBy(id = "android:id/message")
    @iOSXCUITFindBy(accessibility = "SuccessMessage")
    private WebElement successMessage;

    public void navigateToLogin() {
        click(loginScreenMenu);
    }

    public void login(String username, String password) {
        sendKeys(usernameInput, username);
        sendKeys(passwordInput, password);
        click(loginButton);
    }
    
    public String getSuccessMessage() {
        return getText(successMessage);
    }
}
