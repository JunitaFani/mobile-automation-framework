package com.automation.engine;

import com.automation.utils.DriverManager;
import com.automation.utils.EvidenceManager;
import com.automation.utils.ExcelReader;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import com.automation.utils.ConfigReader;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KeywordEngine {

    private WebDriver driver;
    private WebDriverWait wait;
    public static Map<String, String> mapSaveData = new HashMap();

    private static final ThreadLocal<Integer> screenshotCounter = ThreadLocal.withInitial(() -> 1);
    private static final ThreadLocal<String> currentExecutingSheet = ThreadLocal.withInitial(() -> "Lelang");

    public KeywordEngine() {
        this.driver = DriverManager.getDriver();
        if (this.driver != null) {
            this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        }
    }

    public void resetScreenshotCounter(String sheetName) {
        screenshotCounter.set(1);
        currentExecutingSheet.set(sheetName != null && !sheetName.trim().isEmpty() ? sheetName.trim() : "Lelang");
    }

    public String getNextScreenshotName() {
        int count = screenshotCounter.get();
        screenshotCounter.set(count + 1);
        return String.format("%s_%03d", currentExecutingSheet.get(), count);
    }

    public void executeStep(String keyword, String pageName, String objectName, String objectType, String rawValue) {
        executeStep(keyword, pageName, objectName, objectType, rawValue, null);
    }

    public void executeStep(String keyword, String pageName, String objectName, String objectType, String rawValue,
            Map<String, String> dataRow) {
        if (driver == null) {
            driver = DriverManager.getDriver();
            if (driver != null) {
                this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
            }
        }

        if (keyword == null || keyword.trim().isEmpty()) {
            return;
        }

        String value = resolveDataValue(rawValue, dataRow);
        String kw = keyword.trim().toUpperCase();
        System.out.println("[KeywordEngine] Executing -> Keyword: " + kw + " | Page: " + pageName + " | ObjectName: "
                + objectName + " | Value: " + value);

        switch (kw) {
            case "START_BROWSER":
                if (this.driver != null || DriverManager.getDriver() != null) {
                    System.out.println("[KeywordEngine] Closing previous browser window before START_BROWSER...");
                    try {
                        if (this.driver != null)
                            this.driver.quit();
                    } catch (Exception ignored) {
                    }
                    DriverManager.quitDriver();
                    this.driver = null;
                }

                Map<String, String> dataInfo = ExcelReader.getDataInfo();
                String browserConfig = dataInfo.getOrDefault("Browser", "Chrome");
                String targetBrowser = "chrome";
                String deviceType = "desktop";

                if (browserConfig != null && !browserConfig.trim().isEmpty()) {
                    String cfgLower = browserConfig.toLowerCase().trim();
                    if (cfgLower.contains("firefox") || cfgLower.contains("ff")) {
                        targetBrowser = "firefox";
                    } else if (cfgLower.contains("chrome")) {
                        targetBrowser = "chrome";
                    }
                    if (cfgLower.contains("mobile")) {
                        deviceType = "mobile";
                    }
                }

                System.out.println("[KeywordEngine] START_BROWSER reading DATA_INFO -> Browser: " + browserConfig
                        + " (" + targetBrowser + ", " + deviceType + ")");
                DriverManager.initializeDriver(targetBrowser, deviceType);
                this.driver = DriverManager.getDriver();
                this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
                break;

            case "GOTOURL":
                boolean boolTry = true;
                int retryCount = 0;
                String url = value.trim();
                do {
                    try {
                        driver.get(url);
                        boolTry = false;
                        waitForPageToLoad();
                    } catch (Exception t) {
                        retryCount++;
                        System.out.println("Exception trying to open " + url + " (" + retryCount + "/5)");
                        if (retryCount >= 5) {
                            Assert.fail("Failed to open URL after 5 retries: " + url);
                        }
                    }
                } while (boolTry && retryCount < 5);
                break;

            case "DEBUG":
                System.out.println("==================================================");
                System.out.println("[KeywordEngine] >>> DEBUG / PAUSE KEYWORD EXECUTED <<<");
                long pauseMs = 5000; // Default pause 5 seconds
                if (value != null && !value.trim().isEmpty()) {
                    try {
                        pauseMs = Long.parseLong(value.trim());
                    } catch (NumberFormatException e) {
                        System.out.println("[KeywordEngine] DEBUG Message: " + value);
                    }
                }
                System.out.println("[KeywordEngine] Pausing test execution for " + pauseMs + " ms for debugging...");
                try {
                    Thread.sleep(pauseMs);
                } catch (InterruptedException ignored) {
                }
                System.out.println("[KeywordEngine] >>> RESUMING EXECUTION AFTER DEBUG <<<");
                System.out.println("==================================================");
                break;

            case "WAIT_UNTIL_WEB_ELEMENT_EXIST":
                try {
                    By locator = ExcelReader.getByXPath(objectName);
                    String waitTimeStr = ConfigReader.getProperty("WaitTimeLoadElement");
                    long waitTime = 10;
                    if (waitTimeStr != null && !waitTimeStr.trim().isEmpty()) {
                        try {
                            waitTime = Long.parseLong(waitTimeStr.trim());
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    WebDriverWait webDriverWait = new WebDriverWait(driver, Duration.ofSeconds(waitTime));
                    webDriverWait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(locator));
                } catch (Exception e) {
                    String errorMsg = "[KeywordEngine] Wait until element exist failed for object '" + objectName
                            + "': " + e.getMessage();
                    System.err.println(errorMsg);
                    Assert.fail(errorMsg);
                }
                break;

            case "CLICK_BY_VALUE":
                executeScrollToElementDropdown(objectName, value);
                executeClickByValue(value, objectName);
                break;

            case "SELECT_JENIS_ASET":
                executeSelectJenisAset(value);
                break;

            case "SELECT_TIPE_PROPERTI":
                executeSelectTipeProperti(value);
                break;

            case "CLICK":
                executeClick(objectName);
                break;

            case "SETTEXT":
                executeSetText(objectName, value);
                break;

            case "SCREENSHOT":
                String stepName = (value != null && !value.trim().isEmpty()) ? value.trim() : "Step_Screenshot";
                String dataNo = (dataRow != null && dataRow.containsKey("NO")) ? dataRow.get("NO")
                        : EvidenceManager.getCurrentDataNo();
                String valUpper = value != null ? value.trim().toUpperCase() : "";

                if (valUpper.contains("FULL")) {
                    EvidenceManager.takeFullPageScreenshot(driver, EvidenceManager.getCurrentTestName(), stepName,
                            dataNo);
                } else if (valUpper.contains("PART")) {
                    EvidenceManager.takeScrollPartScreenshots(driver, EvidenceManager.getCurrentTestName(), stepName,
                            dataNo);
                } else {
                    EvidenceManager.takeScreenshot(driver, EvidenceManager.getCurrentTestName(), stepName, dataNo);
                }
                break;

            case "WAIT_LOAD":
                waitForPageToLoad();
                break;

            case "SCROLL_TO_ELEMENT":
                executeScrollToElementDropdown(objectName, value);
                break;

            case "SCROLL_BOTTOM":
                scrollToBottom();
                break;

            case "VERIFY_FILTER":
                verifyFilterApplied(objectName, value);
                break;

            case "VERIFY_NO_ERROR":
                verifyNoTechnicalError();
                break;

            case "GET_TEXT":
                String extractedText = executeGetText(objectName);
                if (value != null && !value.trim().isEmpty()) {
                    mapSaveData.put(value.trim(), extractedText);
                }
                break;

            case "VERIF_DATA":
                String expectedVal = value != null ? value.trim() : "";
                String actualVal = mapSaveData.getOrDefault(objectName, executeGetText(objectName));
                Assert.assertTrue(actualVal.contains(expectedVal),
                        "Verification failed! Expected: '" + expectedVal + "' but got: '" + actualVal + "'");
                break;

            case "FOR_DATA_BY_SHEET":
                executeForDataBySheet(value, dataRow);
                break;

            case "END_DATA_BY_SHEET":
                executeEndDataBySheet(value);
                break;

            default:
                System.out.println("[KeywordEngine] Unhandled keyword: " + kw);
                break;
        }
    }

    private String resolveDataValue(String rawValue, Map<String, String> dataRow) {
        if (rawValue == null || rawValue.trim().isEmpty())
            return "";
        String result = rawValue.trim();

        if (dataRow != null) {
            for (Map.Entry<String, String> entry : dataRow.entrySet()) {
                String placeholder = "#" + entry.getKey() + "#";
                if (result.contains(placeholder)) {
                    result = result.replace(placeholder, entry.getValue() != null ? entry.getValue() : "");
                }
            }
        }
        return result;
    }

    public void executeSelectJenisAset(String jenisAset) {
        if (jenisAset == null || jenisAset.trim().isEmpty())
            return;
        String nameLower = jenisAset.toLowerCase();

        handleMobileToggleIfPresent();

        String subMenuObj;
        String optConditionObj;

        if (nameLower.contains("lelang")) {
            subMenuObj = "subMenuPropertiLelang";
            optConditionObj = "optJenisAsetLelang";
        } else if (nameLower.contains("sukarela")) {
            subMenuObj = "subMenuPropertiSukarela";
            optConditionObj = "optJenisAsetSukarela";
        } else if (nameLower.contains("ayda")) {
            subMenuObj = "subMenuPropertiAYDA";
            optConditionObj = "optJenisAsetAYDA";
        } else {
            subMenuObj = "subMenuPropertiLelang";
            optConditionObj = "optJenisAsetLelang";
        }

        // Navigate via header menu or dropdown filter
        try {
            executeClick("menuJenisAset");
            executeClick(subMenuObj);
        } catch (Exception e) {
            executeClick("ddlJenisAsetFilter");
            executeClick(optConditionObj);
        }
    }

    public void executeSelectTipeProperti(String tipeProperti) {
        if (tipeProperti == null || tipeProperti.trim().isEmpty())
            return;
        executeClick("ddlTipePropertiFilter");

        String typeLower = tipeProperti.toLowerCase();
        String optObject = typeLower.equals("rumah") ? "optTipePropertiRumah" : "optTipePropertiRumah";
        executeClick(optObject);
    }

    public void executeClick(String objectName) {
        if (objectName == null || objectName.trim().isEmpty())
            return;

        By locator = ExcelReader.getByXPath(objectName);
        try {
            if (objectName.startsWith("subMenu") || objectName.equals("menuJenisAset")) {
                handleMobileToggleIfPresent();
            }

            List<WebElement> elements = driver.findElements(locator);
            if (!elements.isEmpty()) {
                WebElement elem = elements.get(0);
                scrollToElement(elem);
                try {
                    elem.click();
                } catch (Exception e) {
                    clickWithJS(elem);
                }
                waitForPageToLoad();
            } else {
                String errorMsg = "[KeywordEngine] Click failed: Object '" + objectName + "' not found with locator: "
                        + locator;
                System.err.println(errorMsg);
                Assert.fail(errorMsg);
            }
        } catch (Exception e) {
            String errorMsg = "[KeywordEngine] Click failed for object '" + objectName + "': " + e.getMessage();
            System.err.println(errorMsg);
            Assert.fail(errorMsg);
        }
    }

    public void executeSetText(String objectName, String value) {
        if (objectName == null || objectName.trim().isEmpty())
            return;
        if (value == null || value.trim().isEmpty())
            return;

        By locator = ExcelReader.getByXPath(objectName);
        try {
            WebElement elem = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
            elem.clear();
            elem.sendKeys(value);
        } catch (Exception e) {
            String errorMsg = "[KeywordEngine] SetText failed for object '" + objectName + "': " + e.getMessage();
            System.err.println(errorMsg);
            Assert.fail(errorMsg);
        }
    }

    public String executeGetText(String objectName) {
        if (objectName == null || objectName.trim().isEmpty()) {
            return "";
        }
        try {
            By locator = ExcelReader.getByXPath(objectName);
            List<WebElement> elements = driver.findElements(locator);
            if (!elements.isEmpty()) {
                WebElement elem = elements.get(0);
                String text = elem.getText();
                if (text == null || text.trim().isEmpty()) {
                    text = elem.getAttribute("value");
                }
                if (text == null || text.trim().isEmpty()) {
                    text = elem.getAttribute("textContent");
                }
                return text != null ? text.trim() : "";
            } else {
                String errorMsg = "[KeywordEngine] GetText failed: Object '" + objectName + "' not found with locator: "
                        + locator;
                System.err.println(errorMsg);
                Assert.fail(errorMsg);
            }
        } catch (Exception e) {
            String errorMsg = "[KeywordEngine] GetText failed for object '" + objectName + "': " + e.getMessage();
            System.err.println(errorMsg);
            Assert.fail(errorMsg);
        }
        return "";
    }

    public boolean verifyElementPresent(String objectName) {
        if (objectName == null || objectName.trim().isEmpty())
            return true;
        try {
            By locator = ExcelReader.getByXPath(objectName);
            List<WebElement> list = driver.findElements(locator);
            return !list.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public void verifyFilterApplied(String objectName, String expectedValue) {
        if (expectedValue == null || expectedValue.trim().isEmpty())
            return;
        try {
            if (objectName != null && !objectName.trim().isEmpty()) {
                By locator = ExcelReader.getByXPath(objectName);
                List<WebElement> elements = driver.findElements(locator);
                if (!elements.isEmpty()) {
                    String text = elements.get(0).getAttribute("textContent");
                    if (text == null || text.trim().isEmpty())
                        text = elements.get(0).getText();
                    if (text != null && text.toLowerCase().contains(expectedValue.toLowerCase())) {
                        return;
                    }
                }
            }
        } catch (Exception ignored) {
        }

        String url = driver.getCurrentUrl().toLowerCase();
        String source = driver.getPageSource().toLowerCase();
        boolean pass = url.contains(expectedValue.toLowerCase()) || source.contains(expectedValue.toLowerCase());
        Assert.assertTrue(pass, "Filter " + expectedValue + " should be applied!");
    }

    public void verifyNoTechnicalError() {
        if (driver == null)
            return;
        String pageSource = driver.getPageSource().toLowerCase();
        String pageTitle = driver.getTitle().toLowerCase();

        boolean hasErrorText = pageSource.contains("fatal error") ||
                pageSource.contains("stack trace") ||
                pageSource.contains("uncaught exception") ||
                pageTitle.contains("500 internal server error") ||
                pageTitle.contains("404 not found");

        Assert.assertFalse(hasErrorText, "Application displayed a technical error!");
    }

    public void handleMobileToggleIfPresent() {
        try {
            By toggleLoc = ExcelReader.getByXPath("btnMenuToggle");
            List<WebElement> toggles = driver.findElements(toggleLoc);
            if (!toggles.isEmpty() && toggles.get(0).isDisplayed()) {
                try {
                    toggles.get(0).click();
                } catch (Exception e) {
                    clickWithJS(toggles.get(0));
                }
                try {
                    Thread.sleep(500);
                } catch (InterruptedException ignored) {
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void waitForPageToLoad() {
        if (driver == null)
            return;
        try {
            wait.until(driver1 -> ((JavascriptExecutor) driver1).executeScript("return document.readyState")
                    .equals("complete"));
        } catch (Exception ignored) {
        }
    }

    public void scrollToElement(WebElement element) {
        if (driver == null || element == null)
            return;
        try {
            ((JavascriptExecutor) driver)
                    .executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", element);
        } catch (Exception ignored) {
        }
    }

    public void scrollToBottom() {
        if (driver == null)
            return;
        try {
            By footerLoc = ExcelReader.getByXPath("footerElementDetail");
            List<WebElement> footers = driver.findElements(footerLoc);
            if (!footers.isEmpty() && footers.get(0).isDisplayed()) {
                scrollToElement(footers.get(0));
            } else {
                ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, document.body.scrollHeight);");
            }
            Thread.sleep(1000);
        } catch (Exception ignored) {
        }
    }

    private void clickWithJS(WebElement element) {
        try {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
        } catch (Exception ignored) {
        }
    }

    public void executeTestSuiteFromExcel(String sheetName, Map<String, String> dataRow) {
        if (dataRow != null && dataRow.containsKey("NO")) {
            EvidenceManager.setCurrentDataNo(dataRow.get("NO"));
        }
        System.out.println("[KeywordEngine] Running Feature Sheet: " + sheetName + " | DataRow NO: "
                + (dataRow != null ? dataRow.get("NO") : "N/A") + " | JENIS_ASET: "
                + (dataRow != null ? dataRow.get("JENIS_ASET") : "N/A"));
        List<Map<String, String>> steps = ExcelReader.getTestSteps(sheetName);
        executeStepsList(steps, dataRow);
    }

    public void executeStepsList(List<Map<String, String>> steps, Map<String, String> dataRow) {
        if (steps == null || steps.isEmpty()) {
            return;
        }

        int i = 0;
        while (i < steps.size()) {
            Map<String, String> step = steps.get(i);
            String keyword = step.get("Keyword");
            if (keyword == null || keyword.trim().isEmpty()) {
                i++;
                continue;
            }

            String kw = keyword.trim().toUpperCase();

            if ("FOR_DATA_BY_SHEET".equals(kw)) {
                String rawValue = step.get("Value");
                if (rawValue == null || rawValue.trim().isEmpty()) {
                    rawValue = step.get("ObjectName");
                }

                String valResolved = resolveDataValue(rawValue, dataRow);
                String targetSheetName = "";
                String loopTag = "";

                if (valResolved.contains(";")) {
                    String[] parts = valResolved.split(";");
                    targetSheetName = parts[0].trim();
                    loopTag = parts[1].trim();
                } else {
                    targetSheetName = valResolved.trim();
                    loopTag = targetSheetName;
                }

                System.out.println("[KeywordEngine] FOR_DATA_BY_SHEET block start -> Target Sheet: '"
                        + targetSheetName + "' | Loop Tag: '" + loopTag + "'");

                int endIndex = -1;
                int nestedDepth = 0;

                for (int j = i + 1; j < steps.size(); j++) {
                    Map<String, String> candidateStep = steps.get(j);
                    String candidateKw = candidateStep.get("Keyword");
                    if (candidateKw != null) {
                        String upperKw = candidateKw.trim().toUpperCase();
                        if ("FOR_DATA_BY_SHEET".equals(upperKw)) {
                            nestedDepth++;
                        } else if ("END_DATA_BY_SHEET".equals(upperKw)) {
                            String endValRaw = candidateStep.get("Value");
                            if (endValRaw == null || endValRaw.trim().isEmpty()) {
                                endValRaw = candidateStep.get("ObjectName");
                            }
                            String endValResolved = resolveDataValue(endValRaw, dataRow).trim();

                            if (!loopTag.isEmpty() && endValResolved.equalsIgnoreCase(loopTag)) {
                                endIndex = j;
                                break;
                            } else if (nestedDepth == 0) {
                                endIndex = j;
                                break;
                            } else {
                                nestedDepth--;
                            }
                        }
                    }
                }

                if (endIndex == -1) {
                    System.err.println("[KeywordEngine] Error: Matching END_DATA_BY_SHEET not found for loop tag '"
                            + loopTag + "' starting at step index " + i);
                    i++;
                    continue;
                }

                List<Map<String, String>> blockSteps = steps.subList(i + 1, endIndex);
                String currentNo = (dataRow != null && dataRow.containsKey("NO")) ? dataRow.get("NO") : null;

                List<Map<String, String>> subSheetRows = ExcelReader.getDataBySheet(targetSheetName, currentNo);
                System.out.println("[KeywordEngine] Found " + subSheetRows.size()
                        + " row(s) in sheet '" + targetSheetName + "' matching NO: " + currentNo);

                int iteration = 1;
                for (Map<String, String> subRow : subSheetRows) {
                    System.out.println("[KeywordEngine] Executing FOR_DATA_BY_SHEET iteration #" + iteration
                            + " for sheet '" + targetSheetName + "' [NO=" + currentNo + "] with subRow: " + subRow);

                    Map<String, String> mergedRow = new HashMap<>();
                    if (dataRow != null) {
                        mergedRow.putAll(dataRow);
                    }
                    mergedRow.putAll(subRow);

                    executeStepsList(blockSteps, mergedRow);
                    iteration++;
                }

                i = endIndex + 1;

            } else if ("END_DATA_BY_SHEET".equals(kw)) {
                i++;
            } else {
                String pageName = step.get("Pagename");
                String objectName = step.get("ObjectName");
                String objectType = step.get("ObjectType");
                String rawValue = step.get("Value");

                executeStep(keyword, pageName, objectName, objectType, rawValue, dataRow);
                i++;
            }
        }
    }

    public void executeForDataBySheet(String value, Map<String, String> dataRow) {
        String targetSheetName = (value != null && value.contains(";")) ? value.split(";")[0].trim()
                : (value != null ? value.trim() : "");
        String loopTag = (value != null && value.contains(";")) ? value.split(";")[1].trim() : targetSheetName;
        System.out.println("[KeywordEngine] Executing FOR_DATA_BY_SHEET -> Target Sheet: '" + targetSheetName
                + "' | Loop Tag: '" + loopTag + "'");
    }

    public void executeEndDataBySheet(String value) {
        String loopTag = value != null ? value.trim() : "";
        System.out.println("[KeywordEngine] Executing END_DATA_BY_SHEET -> Loop Tag: '" + loopTag + "'");
    }

    private String replace_xpath(String value, String strObjectName) {
        String locator = ExcelReader.getByXPath(strObjectName).toString();
        String replaceObjectName = locator.replace("%", String.valueOf(value));
        return replaceObjectName.replace("By.xpath: ", "");
    }

    public void executeClickByValue(String value, String objectname) {
        try {
            By locator = ExcelReader.getByXPath(objectname);
            String replaceObjName = replace_xpath(value, objectname);

            int sizeObj = driver.findElements(By.xpath(replaceObjName)).size();
            if (sizeObj > 0) {
                driver.findElement(By.xpath(replaceObjName)).click();
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ignored) {
                }
            } else {
                String strKeterangan = "Tidak ada data";
                EvidenceManager.takeScreenshot(driver, EvidenceManager.getCurrentTestName(), "ClickByValue_Failed");
                Assert.fail(strKeterangan);
            }

            System.out.println("click_by_value -> " + objectname + "-" + value);
        } catch (Exception e) {
            System.err
                    .println("[KeywordEngine] ClickByValue failed for object '" + objectname + "': " + e.getMessage());
        }
    }

    public void executeScrollToElementDropdown(String objectName, String value) {
        if (objectName == null || objectName.trim().isEmpty()) {
            return;
        }

        try {
            By locator;
            if (value != null && !value.trim().isEmpty() && ExcelReader.getXPathString(objectName).contains("%")) {
                String replaceObjName = replace_xpath(value, objectName);
                locator = By.xpath(replaceObjName);
            } else {
                locator = ExcelReader.getByXPath(objectName);
            }

            WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(10));
            WebElement element = shortWait.until(ExpectedConditions.presenceOfElementLocated(locator));

            JavascriptExecutor js = (JavascriptExecutor) driver;
            js.executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center', inline: 'nearest'});",
                    element);

            try {
                Thread.sleep(500);
            } catch (InterruptedException ignored) {
            }

            System.out.println("[KeywordEngine] SCROLL_TO_ELEMENT_DROPDOWN completed for object '" + objectName
                    + "' with value '" + value + "'");
        } catch (Exception e) {
            String errorMsg = "[KeywordEngine] SCROLL_TO_ELEMENT_DROPDOWN failed for object '" + objectName + "': "
                    + e.getMessage();
            System.err.println(errorMsg);
            Assert.fail(errorMsg);
        }
    }

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("   Starting Automation Framework via Main Runner   ");
        System.out.println("==================================================");

        // Always close any leftover browser session from previous failed/cancelled runs
        // first
        DriverManager.quitDriver();
        EvidenceManager.initNewRunFolder();
        Map<String, String> dataInfo = ExcelReader.getDataInfo();

        int startRow = 1;
        int endRow = Integer.MAX_VALUE;

        try {
            if (dataInfo.containsKey("Start Data") && !dataInfo.get("Start Data").trim().isEmpty()) {
                startRow = Integer.parseInt(dataInfo.get("Start Data").trim());
            }
            if (dataInfo.containsKey("End Data") && !dataInfo.get("End Data").trim().isEmpty()) {
                endRow = Integer.parseInt(dataInfo.get("End Data").trim());
            }
        } catch (NumberFormatException ignored) {
        }

        List<Map<String, String>> allRows = ExcelReader.getDatatableRows();
        System.out.println("[MainRunner] Found " + allRows.size()
                + " total row(s) in Datatable. Processing rows from NO " + startRow + " to " + endRow);

        for (Map<String, String> dataRow : allRows) {
            int no = -1;
            try {
                String noStr = dataRow.getOrDefault("NO", "").trim();
                if (noStr.isEmpty())
                    continue;
                no = Integer.parseInt(noStr);

                if (no >= startRow && no <= endRow) {
                    String actionSheet = dataRow.get("ACTION");
                    if (actionSheet == null || actionSheet.trim().isEmpty()) {
                        actionSheet = dataRow.get("Sheet");
                    }
                    if (actionSheet == null || actionSheet.trim().isEmpty()) {
                        actionSheet = dataRow.get("FEATURE");
                    }
                    if (actionSheet == null || actionSheet.trim().isEmpty()) {
                        actionSheet = "Lelang";
                    }

                    System.out.println("\n--------------------------------------------------");
                    System.out.println("Executing Datatable Row NO " + no + " | Feature Sheet: " + actionSheet);
                    System.out.println("--------------------------------------------------");

                    String scenarioName = "Scenario_Row" + no + "_"
                            + (dataRow.containsKey("JENIS_ASET") ? dataRow.get("JENIS_ASET").replaceAll("\\s+", "_")
                                    : "Run");
                    EvidenceManager.setCurrentTestName(scenarioName);

                    KeywordEngine engine = new KeywordEngine();
                    engine.executeTestSuiteFromExcel(actionSheet, dataRow);
                    ExcelReader.setRowStatus(no, "PASSED", "Flow completed successfully");
                }
            } catch (Throwable t) {
                String errMsg = t.getMessage() != null ? t.getMessage() : t.toString();
                System.err.println("Execution failed for data row " + (no != -1 ? no : "") + ": " + errMsg);
                if (no != -1) {
                    ExcelReader.setRowStatus(no, "FAILED", errMsg);
                }
                try {
                    if (DriverManager.getDriver() != null) {
                        EvidenceManager.takeScreenshot(DriverManager.getDriver(), EvidenceManager.getCurrentTestName(),
                                "Run_Failure");
                        DriverManager.quitDriver();
                    }
                } catch (Exception ignored) {
                }
            } finally {
                DriverManager.quitDriver();
            }
        }

        System.out.println("\n==================================================");
        System.out.println("   Generating Excel Report & Flushing Datatable    ");
        System.out.println("==================================================");
        EvidenceManager.generateExcelReport();
        ExcelReader.flushDatatableStatusToExcel();
        DriverManager.quitDriver();
    }

}
