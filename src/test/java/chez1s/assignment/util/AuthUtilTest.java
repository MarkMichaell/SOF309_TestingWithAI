package chez1s.assignment.util;

import chez1s.assignment.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * UT-06 .. UT-08 – AuthUtil unit tests.
 */
@ExtendWith(MockitoExtension.class)
class AuthUtilTest {

    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpSession session;

    private User manager;
    private User staff;

    @BeforeEach
    void setUp() {
        manager = new User();
        manager.setId(1);
        manager.setRole(true);
        manager.setActive(true);

        staff = new User();
        staff.setId(2);
        staff.setRole(false);
        staff.setActive(true);
    }

    @Test
    @DisplayName("UT-06: getUser returns null and does not create session")
    void getUser_noSession_returnsNull() {
        when(request.getSession(false)).thenReturn(null);
        assertNull(AuthUtil.getUser(request));
        verify(request).getSession(false);
        verify(request, never()).getSession();
        verify(request, never()).getSession(true);
    }

    @Test
    @DisplayName("UT-07: setUser stores under key 'user'; isManager/isAuthenticated by role")
    void setUser_andRoleChecks() {
        when(request.getSession()).thenReturn(session);
        AuthUtil.setUser(request, manager);
        verify(session).setAttribute(AuthUtil.SESSION_USER, manager);
        assertEquals("user", AuthUtil.SESSION_USER);

        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(AuthUtil.SESSION_USER)).thenReturn(manager);
        assertTrue(AuthUtil.isAuthenticated(request));
        assertTrue(AuthUtil.isManager(request));

        when(session.getAttribute(AuthUtil.SESSION_USER)).thenReturn(staff);
        assertTrue(AuthUtil.isAuthenticated(request));
        assertFalse(AuthUtil.isManager(request));

        when(session.getAttribute(AuthUtil.SESSION_USER)).thenReturn(null);
        assertFalse(AuthUtil.isAuthenticated(request));
        assertFalse(AuthUtil.isManager(request));
    }

    @Test
    @DisplayName("UT-08: clear removes only user attribute; no-op without session")
    void clear_removesUserOnly() {
        when(request.getSession(false)).thenReturn(session);
        AuthUtil.clear(request);
        verify(session).removeAttribute(AuthUtil.SESSION_USER);
        verify(session, never()).invalidate();

        when(request.getSession(false)).thenReturn(null);
        assertDoesNotThrow(() -> AuthUtil.clear(request));
    }
}
