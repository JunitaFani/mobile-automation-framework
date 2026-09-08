package com.automation.base;

import com.automation.utils.ConfigReader;
import com.automation.utils.DriverManager;
import com.automation.utils.EvidenceManager;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class BasePage {
    protected WebDriver driver;
    protected WebDriverWait wait;

    public BasePage() {
        this.driver = DriverManager.getDriver();
        PageFactory.initElements(driver, this);
        long explicitWaitSec = Long.parseLong(ConfigReader.getProperty("explicitWait"));
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(explicitWaitSec));
    }

    protected void click(WebElement element) {
        waitForElementToBeClickable(element);
        element.click();
    }

    protected void clickWithJS(WebElement element) {
        waitForVisibility(element);
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
    }

    protected void sendKeys(WebElement element, String text) {
        waitForVisibility(element);
        element.clear();
        element.sendKeys(text);
    }

    protected void waitForVisibility(WebElement element) {
        wait.until(ExpectedConditions.visibilityOf(element));
    }

    protected void waitForElementToBeClickable(WebElement element) {
        wait.until(ExpectedConditions.elementToBeClickable(element));
    }

    protected String getText(WebElement element) {
        waitForVisibility(element);
        return element.getText().trim();
    }

    public void waitForPageToLoad() {
        ExpectedCondition<Boolean> pageLoadCondition = driver1 ->
                ((JavascriptExecutor) driver1).executeScript("return document.readyState").equals("complete");
        wait.until(pageLoadCondition);
    }

    public void scrollToBottom() {
        ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, document.body.scrollHeight);");
    }

    public void scrollToElement(WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", element);
    }

    public void takeStepScreenshot(String stepName) {
        EvidenceManager.takeScreenshot(driver, EvidenceManager.getCurrentTestName(), stepName);
    }
}
