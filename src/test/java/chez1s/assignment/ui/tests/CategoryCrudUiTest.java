package chez1s.assignment.ui.tests;

import chez1s.assignment.ui.base.BaseTest;
import chez1s.assignment.ui.pages.CategoryPage;
import chez1s.assignment.ui.pages.LoginPage;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

public class CategoryCrudUiTest extends BaseTest {

    @Test(groups = "smoke", description = "Create, list, update and delete a uniquely named category")
    public void categoryCrudCanBeRepeatedWithoutLeavingTestData() {
        String suffix = Long.toString(System.currentTimeMillis());
        String initialName = "Selenium Category " + suffix;
        String updatedName = "Selenium Category Updated " + suffix;

        String email = credential("ui.manager.email", "UI_MANAGER_EMAIL");
        String password = credential("ui.manager.password", "UI_MANAGER_PASSWORD");
        new LoginPage(driver, wait, baseUrl).open().login(email, password);
        wait.until(d -> d.getCurrentUrl().contains("/employee/pos") || d.getCurrentUrl().contains("/manager/"));

        CategoryPage categories = new CategoryPage(driver, wait, baseUrl).open();
        try {
            categories.create(initialName);
            Assert.assertTrue(categories.contains(initialName), "Created category should appear in the list");

            categories.update(initialName, updatedName);
            Assert.assertTrue(categories.contains(updatedName), "Updated category name should appear in the list");

            categories.delete(updatedName);
            Assert.assertFalse(categories.contains(updatedName), "Deleted category should disappear from the list");
        } finally {
            // If an assertion or UI action fails, remove whichever version was persisted.
            try {
                categories.open();
                if (!categories.tryDelete(updatedName)) categories.tryDelete(initialName);
            } catch (RuntimeException cleanupFailure) {
                System.err.println("UI category cleanup failed for " + initialName + ": " + cleanupFailure.getMessage());
            }
        }
    }
}
