package chez1s.assignment.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.List;

public class CategoryPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final String baseUrl;
    private final By nameInput = By.cssSelector("form[action$='/manager/categories/save'] input[name='name']");
    private final By saveButton = By.cssSelector("form[action$='/manager/categories/save'] button[type='submit']");

    public CategoryPage(WebDriver driver, WebDriverWait wait, String baseUrl) {
        this.driver = driver;
        this.wait = wait;
        this.baseUrl = baseUrl;
    }

    public CategoryPage open() {
        driver.get(baseUrl + "/manager/categories");
        wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput));
        return this;
    }

    public void create(String name) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput)).clear();
        driver.findElement(nameInput).sendKeys(name);
        driver.findElement(saveButton).click();
        wait.until(ExpectedConditions.urlContains("/employee/pos"));
        open();
    }

    public boolean contains(String name) {
        return driver.findElements(By.xpath("//tbody/tr[.//td[contains(normalize-space(.)," + xpathLiteral(name) + ")]]")).size() > 0;
    }

    public void update(String oldName, String newName) {
        WebElement row = row(oldName);
        row.findElement(By.cssSelector("a[href*='?id=']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput)).clear();
        driver.findElement(nameInput).sendKeys(newName);
        driver.findElement(saveButton).click();
        wait.until(ExpectedConditions.urlContains("/employee/pos"));
        open();
        wait.until(d -> contains(newName));
    }

    public void delete(String name) {
        WebElement row = row(name);
        row.findElement(By.cssSelector("a[href*='/manager/categories/delete?id=']")).click();
        wait.until(ExpectedConditions.alertIsPresent()).accept();
        wait.until(ExpectedConditions.urlContains("/employee/pos"));
        open();
    }

    public boolean tryDelete(String name) {
        List<WebElement> rows = driver.findElements(By.xpath("//tbody/tr[.//td[contains(normalize-space(.)," + xpathLiteral(name) + ")]]"));
        if (rows.isEmpty()) return false;
        delete(name);
        return true;
    }

    private WebElement row(String name) {
        return wait.until(d -> {
            List<WebElement> rows = d.findElements(By.xpath("//tbody/tr[.//td[contains(normalize-space(.)," + xpathLiteral(name) + ")]]"));
            return rows.isEmpty() ? null : rows.get(0);
        });
    }

    private static String xpathLiteral(String value) {
        if (!value.contains("'")) return "'" + value + "'";
        return "\"" + value.replace("\"", "") + "\"";
    }
}
