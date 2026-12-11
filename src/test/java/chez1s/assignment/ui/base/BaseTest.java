package chez1s.assignment.ui.base;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.events.EventFiringDecorator;
import org.openqa.selenium.support.events.WebDriverListener;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public abstract class BaseTest {
    protected WebDriver driver;
    protected WebDriverWait wait;
    protected String baseUrl;
    private boolean headless;
    private int slowMoMs;

    @BeforeMethod(alwaysRun = true)
    public void startBrowser() {
        baseUrl = setting("ui.baseUrl", "UI_BASE_URL", "http://localhost:8087/Assignment");
        headless = Boolean.parseBoolean(setting("ui.headless", "UI_HEADLESS", "false"));
        slowMoMs = nonNegativeIntSetting("ui.slowMoMs", "UI_SLOW_MO_MS", 0);
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1440,1000", "--disable-notifications");
        if (headless) {
            options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage");
        }
        WebDriverListener slowMotion = new WebDriverListener() {
            @Override
            public void afterGet(WebDriver webDriver, String url) {
                pauseForDemo();
            }

            @Override
            public void afterClick(WebElement element) {
                pauseForDemo();
            }

            @Override
            public void afterSendKeys(WebElement element, CharSequence... keysToSend) {
                pauseForDemo();
            }

            @Override
            public void afterClear(WebElement element) {
                pauseForDemo();
            }
        };
        WebDriver chrome = new org.openqa.selenium.chrome.ChromeDriver(options); // Selenium Manager resolves the driver.
        driver = new EventFiringDecorator<>(slowMotion).decorate(chrome);
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        wait = new WebDriverWait(driver, Duration.ofSeconds(12));
    }

    protected String credential(String property, String envName) {
        String value = setting(property, envName, "");
        if (value.isBlank()) {
            throw new SkipException("Set -D" + property + " or environment variable " + envName + " to run this UI test.");
        }
        return value;
    }

    private static String setting(String property, String envName, String fallback) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) value = System.getenv(envName);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static int nonNegativeIntSetting(String property, String envName, int fallback) {
        String value = setting(property, envName, Integer.toString(fallback));
        try {
            return Math.max(0, Integer.parseInt(value));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static void pause(int milliseconds) {
        if (milliseconds <= 0) return;
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void pauseForDemo() {
        if (!headless) pause(slowMoMs);
    }

    @AfterMethod(alwaysRun = true)
    public void stopBrowser(ITestResult result) {
        if (driver == null) return;
        if (!result.isSuccess()) captureScreenshot(result);
        try {
            // Let a demo viewer see the final state; CI/headless runs remain unblocked.
            pauseForDemo();
        } finally {
            driver.quit();
        }
    }

    private void captureScreenshot(ITestResult result) {
        try {
            Path directory = Path.of("target", "ui-screenshots");
            Files.createDirectories(directory);
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));
            String filename = result.getTestClass().getRealClass().getSimpleName() + "-"
                    + result.getMethod().getMethodName() + "-" + timestamp + ".png";
            Files.write(directory.resolve(filename), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
        } catch (IOException | RuntimeException ignored) {
            // Screenshot failure must not mask the original UI test failure.
        }
    }
}
