package com.automation.utils;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;

public class DriverManager {

    private static final ThreadLocal<AppiumDriver> driver = new ThreadLocal<>();

    public static AppiumDriver getDriver() {
        return driver.get();
    }

    public static void initializeDriver(String platformName) {
        AppiumDriver appiumDriver = null;
        try {
            String useCloudStr = ConfigReader.getProperty("katalon.useCloud");
            boolean useKatalonCloud = useCloudStr != null && Boolean.parseBoolean(useCloudStr.trim());
            URL url = new URL(useKatalonCloud ? ConfigReader.getProperty("katalon.appiumServerUrl") : ConfigReader.getProperty("appiumServerUrl"));
            System.out.println("Connecting to Appium Server at: " + url.toString());
            System.out.println("Use Katalon Cloud: " + useKatalonCloud);
            
            if (platformName.equalsIgnoreCase("Android")) {
                UiAutomator2Options options = new UiAutomator2Options();
                if (useKatalonCloud) {
                    options.setDeviceName(ConfigReader.getProperty("katalon.deviceName"));
                    options.setPlatformVersion(ConfigReader.getProperty("katalon.platformVersion"));
                    options.setApp(ConfigReader.getProperty("katalon.appId"));
                    
                    java.util.Map<String, Object> katalonOptions = new java.util.HashMap<>();
                    katalonOptions.put("apiKey", ConfigReader.getProperty("katalon.apiKey"));
                    options.setCapability("katalon:options", katalonOptions);
                } else {
                    options.setDeviceName(ConfigReader.getProperty("android.deviceName"));
                    options.setApp(System.getProperty("user.dir") + "/" + ConfigReader.getProperty("android.app"));
                }
                options.setAutomationName(ConfigReader.getProperty("android.automationName"));
                
                appiumDriver = new AndroidDriver(url, options);
            } else if (platformName.equalsIgnoreCase("iOS")) {
                XCUITestOptions options = new XCUITestOptions();
                if (useKatalonCloud) {
                    options.setDeviceName(ConfigReader.getProperty("katalon.deviceName"));
                    options.setPlatformVersion(ConfigReader.getProperty("katalon.platformVersion"));
                    options.setApp(ConfigReader.getProperty("katalon.appId"));
                    
                    java.util.Map<String, Object> katalonOptions = new java.util.HashMap<>();
                    katalonOptions.put("apiKey", ConfigReader.getProperty("katalon.apiKey"));
                    options.setCapability("katalon:options", katalonOptions);
                } else {
                    options.setDeviceName(ConfigReader.getProperty("ios.deviceName"));
                    options.setPlatformVersion(ConfigReader.getProperty("ios.platformVersion"));
                    options.setApp(System.getProperty("user.dir") + "/" + ConfigReader.getProperty("ios.app"));
                }
                options.setAutomationName(ConfigReader.getProperty("ios.automationName"));
                
                appiumDriver = new IOSDriver(url, options);
            } else {
                throw new IllegalArgumentException("Invalid platform name: " + platformName);
            }
            
            driver.set(appiumDriver);
            getDriver().manage().timeouts().implicitlyWait(Duration.ofSeconds(Long.parseLong(ConfigReader.getProperty("implicitWait"))));

        } catch (MalformedURLException e) {
            e.printStackTrace();
            throw new RuntimeException("Appium server URL is invalid.");
        }
    }

    public static void quitDriver() {
        if (driver.get() != null) {
            driver.get().quit();
            driver.remove();
        }
    }
}
