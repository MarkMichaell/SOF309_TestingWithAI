package chez1s.assignment.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class PosOrDashboardPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public PosOrDashboardPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public boolean isLoaded() {
        return wait.until(ExpectedConditions.or(
                ExpectedConditions.urlContains("/employee/pos"),
                ExpectedConditions.urlContains("/manager/")));
    }

    public void logout() {
        // POS renders its own header: it has no #userMenuWrapper. Managers also have a
        // hidden logout link, so target the visible header/sidebar link only.
        By logoutLink = By.cssSelector("a[href$='/auth/logout']:not(.hidden)");
        wait.until(ExpectedConditions.elementToBeClickable(logoutLink)).click();
        wait.until(ExpectedConditions.urlContains("/auth/login"));
    }
}
