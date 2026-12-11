package chez1s.assignment.service;

import chez1s.assignment.entity.User;
import chez1s.assignment.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * UT-09 / AUTH decision table – AuthService.login branches.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthService authService;

    private User activeManager;
    private User activeStaff;
    private User inactiveUser;

    @BeforeEach
    void setUp() {
        activeManager = new User();
        activeManager.setId(1);
        activeManager.setEmail("admin@test.com");
        activeManager.setPassword("Pass123");
        activeManager.setFullName("Admin");
        activeManager.setRole(true);
        activeManager.setActive(true);

        activeStaff = new User();
        activeStaff.setId(2);
        activeStaff.setEmail("staff@test.com");
        activeStaff.setPassword("staff123");
        activeStaff.setFullName("Staff");
        activeStaff.setRole(false);
        activeStaff.setActive(true);

        inactiveUser = new User();
        inactiveUser.setId(3);
        inactiveUser.setEmail("inactive@test.com");
        inactiveUser.setPassword("pass123");
        inactiveUser.setActive(false);
        inactiveUser.setRole(false);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @CsvSource({
            "user_missing, nobody@test.com, any, false",
            "inactive, inactive@test.com, pass123, false",
            "wrong_password, admin@test.com, wrong, false",
            "success_manager, admin@test.com, Pass123, true"
    })
    @DisplayName("UT-09: decision table – login 4 main branches")
    void login_decisionTable(String caseId, String email, String password, boolean expectSuccess) {
        switch (caseId) {
            case "user_missing" -> when(userRepository.findByEmail(email)).thenReturn(null);
            case "inactive" -> when(userRepository.findByEmail(email)).thenReturn(inactiveUser);
            case "wrong_password", "success_manager" ->
                    when(userRepository.findByEmail(email)).thenReturn(activeManager);
            default -> fail("Unexpected case: " + caseId);
        }

        User result = authService.login(email, password);
        if (expectSuccess) {
            assertNotNull(result, caseId);
            assertEquals(1, result.getId());
            assertTrue(result.isRole());
        } else {
            assertNull(result, caseId);
        }
    }

    @Test
    @DisplayName("AUTH-04 / role=false: valid staff credentials")
    void login_validStaff_returnsUser() {
        when(userRepository.findByEmail("staff@test.com")).thenReturn(activeStaff);
        User result = authService.login("staff@test.com", "staff123");
        assertNotNull(result);
        assertFalse(result.isRole());
    }

    @Test
    @DisplayName("AUTH-09: password is case-sensitive")
    void login_passwordCaseSensitive() {
        when(userRepository.findByEmail("admin@test.com")).thenReturn(activeManager);
        assertNull(authService.login("admin@test.com", "pass123"));
        assertNotNull(authService.login("admin@test.com", "Pass123"));
    }

    @Test
    @DisplayName("AUTH-10: empty email/password → null")
    void login_emptyCredentials() {
        when(userRepository.findByEmail("")).thenReturn(null);
        assertNull(authService.login("", ""));
        when(userRepository.findByEmail("admin@test.com")).thenReturn(activeManager);
        assertNull(authService.login("admin@test.com", ""));
    }

    @Test
    @DisplayName("AUTH-13: SQL injection strings do not authenticate")
    void login_sqlInjection() {
        when(userRepository.findByEmail("' OR 1=1 --")).thenReturn(null);
        assertNull(authService.login("' OR 1=1 --", "anything"));
        when(userRepository.findByEmail("admin@test.com")).thenReturn(activeManager);
        assertNull(authService.login("admin@test.com", "' OR 1=1 --"));
    }
}
