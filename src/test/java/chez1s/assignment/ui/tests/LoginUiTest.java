package chez1s.assignment.ui.tests;

import chez1s.assignment.ui.base.BaseTest;
import chez1s.assignment.ui.pages.LoginPage;
import chez1s.assignment.ui.pages.PosOrDashboardPage;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

public class LoginUiTest extends BaseTest {

    @Test(groups = "smoke", description = "Manager can authenticate and reach the employee POS/dashboard")
    public void managerLoginSucceeds() {
        loginWithCredentials("ui.manager.email", "UI_MANAGER_EMAIL", "ui.manager.password", "UI_MANAGER_PASSWORD");
        Assert.assertTrue(new PosOrDashboardPage(driver, wait).isLoaded(), "Manager should reach an authenticated page");
    }

    @Test(groups = "smoke", description = "Employee can authenticate and reach POS")
    public void employeeLoginSucceeds() {
        loginWithCredentials("ui.employee.email", "UI_EMPLOYEE_EMAIL", "ui.employee.password", "UI_EMPLOYEE_PASSWORD");
        Assert.assertTrue(new PosOrDashboardPage(driver, wait).isLoaded(), "Employee should reach an authenticated page");
    }

    @Test(groups = "regression", description = "Invalid credentials keep the user on login and show an error")
    public void invalidCredentialsShowError() {
        LoginPage login = new LoginPage(driver, wait, baseUrl).open();
        login.login("invalid-" + System.currentTimeMillis() + "@example.invalid", "wrong-password");
        Assert.assertTrue(login.hasLoginError(), "Expected the login error banner");
        Assert.assertTrue(login.isLoginPage(), "Invalid credentials should not authenticate");
    }

    @Test(groups = "smoke", description = "Authenticated user can logout")
    public void authenticatedUserCanLogout() {
        loginWithCredentials("ui.manager.email", "UI_MANAGER_EMAIL", "ui.manager.password", "UI_MANAGER_PASSWORD");
        PosOrDashboardPage authenticatedPage = new PosOrDashboardPage(driver, wait);
        Assert.assertTrue(authenticatedPage.isLoaded());
        authenticatedPage.logout();
        Assert.assertTrue(new LoginPage(driver, wait, baseUrl).isLoginPage(), "Logout should return to login");
    }

    private void loginWithCredentials(String emailProperty, String emailEnv, String passwordProperty, String passwordEnv) {
        String email = credential(emailProperty, emailEnv);
        String password;
        try {
            password = credential(passwordProperty, passwordEnv);
        } catch (SkipException skipped) {
            throw skipped;
        }
        LoginPage login = new LoginPage(driver, wait, baseUrl).open();
        login.login(email, password);
        String loginError = login.waitForLoginOutcome();
        Assert.assertNull(loginError,
                "Login failed for " + email + ". Check the account and active status in the DB used by "
                        + baseUrl + ". Login page message: " + loginError);
    }
}
