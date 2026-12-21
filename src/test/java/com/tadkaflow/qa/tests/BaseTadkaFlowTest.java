package com.tadkaflow.qa.tests;

import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Properties;

/**
 * Shared TestNG base class for TadkaFlow Restaurant SaaS QA automation.
 * Launches Chrome once per class, reads config.properties, provides portal login,
 * resilient scroll/click helpers, and PNG screenshot evidence capture.
 */
public class BaseTadkaFlowTest {

    protected static String BASE_URL;
    protected static String ADMIN_EMAIL;
    protected static String ADMIN_PASSWORD;
    protected static String SUPER_EMAIL;
    protected static String SUPER_PASSWORD;

    protected WebDriver driver;
    protected WebDriverWait wait;

    static {
        Properties props = new Properties();
        try (InputStream is = BaseTadkaFlowTest.class.getClassLoader()
                .getResourceAsStream("config.properties")) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException ignored) {
        }
        BASE_URL = System.getProperty("tadkaflow.url",
                props.getProperty("base.url", "http://localhost:4000"));
        ADMIN_EMAIL = props.getProperty("admin.email", "owner@qserve.local");
        ADMIN_PASSWORD = props.getProperty("admin.password", "QServe123!");
        SUPER_EMAIL = props.getProperty("super.email", "super@qserve.local");
        SUPER_PASSWORD = props.getProperty("super.password", "SuperQServe123!");
    }

    @BeforeClass
    public void setupBrowser() {
        ChromeOptions options = new ChromeOptions();
        options.setAcceptInsecureCerts(true);
        if (Boolean.parseBoolean(System.getProperty("headless", "false"))) {
            options.addArguments("--headless=new", "--window-size=1440,900");
        }
        driver = new ChromeDriver(options);
        driver.manage().window().setSize(new Dimension(1440, 900));
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(2));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        wait = new WebDriverWait(driver, Duration.ofSeconds(12));
    }

    protected By byButtonContainsIgnoreCase(String text) {
        String lower = text.toLowerCase();
        return By.xpath("//button[contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), '"
                + lower + "')]");
    }

    protected By byLinkContainsIgnoreCase(String text) {
        String lower = text.toLowerCase();
        return By.xpath("//a[contains(translate(normalize-space(.), 'ABCDEFGHIJKLMNOPQRSTUVWXYZ', 'abcdefghijklmnopqrstuvwxyz'), '"
                + lower + "')]");
    }

    protected void clearAuthSession() {
        driver.get(BASE_URL + "/auth");
        ((JavascriptExecutor) driver).executeScript(
                "fetch('/api/auth/logout', { method: 'POST' }).catch(() => {});"
                        + "localStorage.clear(); sessionStorage.clear();");
        driver.get(BASE_URL + "/auth");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("portal-role")));
    }

    protected void loginPortal(String roleValue, String email, String password, String expectedUrlFragment) {
        clearAuthSession();
        new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("portal-role"))))
                .selectByValue(roleValue);
        WebElement emailInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("auth-email")));
        emailInput.clear();
        emailInput.sendKeys(email);

        WebElement passwordInput = driver.findElement(By.id("auth-password"));
        passwordInput.clear();
        passwordInput.sendKeys(password);

        scrollAndClick(By.cssSelector("form button[type='submit']"));
        if (expectedUrlFragment != null && !expectedUrlFragment.isBlank()) {
            wait.until(ExpectedConditions.urlContains(expectedUrlFragment));
        }
    }

    protected void scrollToElement(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'});",
                element);
    }

    protected void scrollAndClick(By locator) {
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(locator));
        scrollAndClickElement(element);
    }

    protected void scrollAndClickElement(WebElement element) {
        scrollToElement(element);
        try {
            element.click();
        } catch (Exception e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
        }
    }

    protected void saveScreenshot(String fileName) {
        try {
            Path dir = Paths.get("screenshots");
            Files.createDirectories(dir);
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Files.write(dir.resolve(fileName), png);
        } catch (Exception ignored) {
        }
    }

    protected void sleepMillis(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }

    @AfterClass(alwaysRun = true)
    public void tearDownBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }
}
