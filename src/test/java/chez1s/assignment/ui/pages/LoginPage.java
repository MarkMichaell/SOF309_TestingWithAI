package chez1s.assignment.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.WebElement;

public class LoginPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final String baseUrl;
    private final By email = By.name("email");
    private final By password = By.name("password");
    private final By submit = By.cssSelector("form[action$='/auth/login'] button[type='submit']");
    private final By error = By.cssSelector("[class*='bg-red-500/10']");

    public LoginPage(WebDriver driver, WebDriverWait wait, String baseUrl) {
        this.driver = driver;
        this.wait = wait;
        this.baseUrl = baseUrl;
    }

    public LoginPage open() {
        driver.get(baseUrl + "/auth/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(email));
        return this;
    }

    public void login(String userEmail, String userPassword) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(email)).clear();
        driver.findElement(email).sendKeys(userEmail);
        driver.findElement(password).clear();
        driver.findElement(password).sendKeys(userPassword);
        driver.findElement(submit).click();
    }

    public boolean hasLoginError() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(error)).isDisplayed();
    }

    /** Wait for either a successful redirect or the login JSP's visible error banner. */
    public String waitForLoginOutcome() {
        wait.until(d -> !d.getCurrentUrl().contains("/auth/login")
                || d.findElements(error).stream().anyMatch(WebElement::isDisplayed));
        if (!isLoginPage()) return null;

        return driver.findElements(error).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .findFirst()
                .orElse("Login was rejected, but the login error banner was not found.");
    }

    public boolean isLoginPage() {
        return driver.getCurrentUrl().contains("/auth/login");
    }
}
