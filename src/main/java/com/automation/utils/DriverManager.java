package com.automation.utils;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.firefox.FirefoxProfile;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

public class DriverManager {

    private static final ThreadLocal<WebDriver> driver = new ThreadLocal<>();

    public static WebDriver getDriver() {
        return driver.get();
    }

    public static void initializeDriver(String browserOrPlatform) {
        initializeDriver(browserOrPlatform, "desktop");
    }

    public static void initializeDriver(String browserOrPlatform, String deviceType) {
        if (driver.get() != null) {
            System.out.println("[DriverManager] Closing previous browser window before initializing new driver...");
            quitDriver();
        }

        WebDriver webDriver = null;
        String target = browserOrPlatform != null ? browserOrPlatform.toLowerCase() : "chrome";
        String mode = deviceType != null ? deviceType.toLowerCase() : "desktop";


        System.out.println("Initializing Driver -> Target: " + target + ", DeviceType: " + mode);

        if (target.contains("chrome")) {
            ChromeOptions options = new ChromeOptions();
            options.addArguments("--no-sandbox");
            options.addArguments("--disable-dev-shm-usage");
            options.addArguments("--disable-notifications");
            options.addArguments("--remote-allow-origins=*");

            if (mode.contains("mobile")) {
                Map<String, Object> mobileEmulation = new HashMap<>();
                mobileEmulation.put("deviceName", "iPhone 12 Pro");
                options.setExperimentalOption("mobileEmulation", mobileEmulation);
            } else {
                options.addArguments("--start-maximized");
            }

            webDriver = new ChromeDriver(options);
            if (!mode.contains("mobile")) {
                webDriver.manage().window().maximize();
            } else {
                webDriver.manage().window().setSize(new Dimension(375, 812));
            }

        } else if (target.contains("firefox")) {
            FirefoxOptions options = new FirefoxOptions();

            if (mode.contains("mobile")) {
                FirefoxProfile profile = new FirefoxProfile();
                profile.setPreference("general.useragent.override", 
                        "Mozilla/5.0 (iPhone; CPU iPhone OS 16_6 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.6 Mobile/15E148 Safari/604.1");
                options.setProfile(profile);
            }

            webDriver = new FirefoxDriver(options);

            if (mode.contains("mobile")) {
                webDriver.manage().window().setSize(new Dimension(375, 812));
            } else {
                webDriver.manage().window().maximize();
            }

        } else if (target.equalsIgnoreCase("android")) {
            try {
                URL url = new URL(ConfigReader.getProperty("appiumServerUrl"));
                UiAutomator2Options options = new UiAutomator2Options();
                options.setDeviceName(ConfigReader.getProperty("android.deviceName"));
                options.setApp(System.getProperty("user.dir") + "/" + ConfigReader.getProperty("android.app"));
                options.setAutomationName(ConfigReader.getProperty("android.automationName"));
                webDriver = new AndroidDriver(url, options);
            } catch (MalformedURLException e) {
                throw new RuntimeException("Appium server URL is invalid: " + e.getMessage());
            }
        } else if (target.equalsIgnoreCase("ios")) {
            try {
                URL url = new URL(ConfigReader.getProperty("appiumServerUrl"));
                XCUITestOptions options = new XCUITestOptions();
                options.setDeviceName(ConfigReader.getProperty("ios.deviceName"));
                options.setPlatformVersion(ConfigReader.getProperty("ios.platformVersion"));
                options.setApp(System.getProperty("user.dir") + "/" + ConfigReader.getProperty("ios.app"));
                options.setAutomationName(ConfigReader.getProperty("ios.automationName"));
                webDriver = new IOSDriver(url, options);
            } catch (MalformedURLException e) {
                throw new RuntimeException("Appium server URL is invalid: " + e.getMessage());
            }
        } else {
            throw new IllegalArgumentException("Invalid browser/platform name: " + target);
        }

        long implicitWait = Long.parseLong(ConfigReader.getProperty("implicitWait"));
        webDriver.manage().timeouts().implicitlyWait(Duration.ofSeconds(implicitWait));
        driver.set(webDriver);
    }

    public static void quitDriver() {
        if (driver.get() != null) {
            try {
                driver.get().quit();
            } catch (Exception e) {
                System.out.println("Error quitting driver: " + e.getMessage());
            } finally {
                driver.remove();
            }
        }
    }
}
