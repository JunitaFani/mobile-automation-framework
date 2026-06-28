package com.automation.pages;

import com.automation.base.BasePage;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import org.openqa.selenium.WebElement;

import com.automation.locators.LoginLocators;

public class LoginPage extends BasePage {

    @AndroidFindBy(id = LoginLocators.ANDROID_EMAIL)
    @iOSXCUITFindBy(accessibility = LoginLocators.IOS_EMAIL)
    private WebElement emailInput;

    @AndroidFindBy(id = LoginLocators.ANDROID_PASSWORD)
    @iOSXCUITFindBy(accessibility = LoginLocators.IOS_PASSWORD)
    private WebElement passwordInput;

    @AndroidFindBy(id = LoginLocators.ANDROID_LOGIN_BUTTON)
    @iOSXCUITFindBy(accessibility = LoginLocators.IOS_LOGIN_BUTTON)
    private WebElement loginButton;

    @AndroidFindBy(id = LoginLocators.ANDROID_FORGOT_PASSWORD)
    @iOSXCUITFindBy(accessibility = LoginLocators.IOS_FORGOT_PASSWORD)
    private WebElement forgotPasswordLink;
    
    @AndroidFindBy(id = LoginLocators.ANDROID_ERROR_MESSAGE)
    @iOSXCUITFindBy(accessibility = LoginLocators.IOS_ERROR_MESSAGE)
    private WebElement errorMessage;

    public LoginPage() {
        super();
    }

    public LoginPage enterEmail(String email) {
        sendKeys(emailInput, email);
        return this;
    }

    public LoginPage enterPassword(String password) {
        sendKeys(passwordInput, password);
        return this;
    }

    public void clickLogin() {
        click(loginButton);
    }

    public void clickForgotPassword() {
        click(forgotPasswordLink);
    }
    
    public String getErrorMessage() {
        return getText(errorMessage);
    }
}
