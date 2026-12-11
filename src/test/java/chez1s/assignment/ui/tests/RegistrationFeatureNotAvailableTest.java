package chez1s.assignment.ui.tests;

import org.testng.annotations.Test;

/**
 * Registration is intentionally not automated: the application currently has no registration JSP,
 * servlet route, or controller action. Enable a UI registration test after that feature exists.
 */
public class RegistrationFeatureNotAvailableTest {
    @Test(enabled = false, description = "No registration page or endpoint exists in the current application")
    public void registrationFlowRequiresAnImplementedFeature() {
        // Deliberately disabled so the suite cannot report a false application failure.
    }
}
