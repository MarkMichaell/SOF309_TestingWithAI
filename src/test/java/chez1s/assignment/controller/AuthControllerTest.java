package chez1s.assignment.controller;

import chez1s.assignment.entity.User;
import chez1s.assignment.repository.StatisticRepository;
import chez1s.assignment.service.AuthService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AUTH-01 .. AUTH-18 – AuthController with mocked servlet API + services.
 */
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private HttpSession session;
    @Mock
    private RequestDispatcher dispatcher;

    private User manager() {
        User u = new User();
        u.setId(1);
        u.setEmail("admin@test.com");
        u.setPassword("Pass123");
        u.setRole(true);
        u.setActive(true);
        return u;
    }

    private User staff() {
        User u = new User();
        u.setId(2);
        u.setEmail("staff@test.com");
        u.setPassword("staff123");
        u.setRole(false);
        u.setActive(true);
        return u;
    }

    @Test
    @DisplayName("AUTH-01: GET /auth/login forwards with stats attributes")
    void getLogin_forwardsWithStats() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/auth/login");
        when(request.getRequestDispatcher("/views/auth/login.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<AuthService> ignoredAuth = mockConstruction(AuthService.class);
             MockedConstruction<StatisticRepository> stats = mockConstruction(StatisticRepository.class,
                     (mock, ctx) -> {
                         when(mock.getTotalFinishedCount(null, null)).thenReturn(5L);
                         when(mock.getTotalRevenue(null, null)).thenReturn(1000L);
                     })) {
            AuthController controller = new AuthController();
            controller.doGet(request, response);

            verify(request).setAttribute("totalBills", 5L);
            verify(request).setAttribute("totalRevenue", 1000L);
            verify(dispatcher).forward(request, response);
        }
    }

    @Test
    @DisplayName("AUTH-03: manager login without REDIRECT_URL → /employee/pos?tab=stats")
    void postLogin_manager_defaultRedirect() throws Exception {
        User mgr = manager();
        when(request.getParameter("email")).thenReturn("admin@test.com");
        when(request.getParameter("password")).thenReturn("Pass123");
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("REDIRECT_URL")).thenReturn(null);
        when(request.getContextPath()).thenReturn("/Assignment");
        try (MockedConstruction<AuthService> auth = mockConstruction(AuthService.class,
                (mock, ctx) -> when(mock.login("admin@test.com", "Pass123")).thenReturn(mgr));
             MockedConstruction<StatisticRepository> ignored = mockConstruction(StatisticRepository.class)) {
            AuthController controller = new AuthController();
            controller.doPost(request, response);

            verify(session).setAttribute("user", mgr);
            verify(session).removeAttribute("REDIRECT_URL");
            verify(response).sendRedirect("/Assignment/employee/pos?tab=stats");
        }
    }

    @Test
    @DisplayName("AUTH-04: staff login → /employee/pos")
    void postLogin_staff_defaultRedirect() throws Exception {
        User emp = staff();
        when(request.getParameter("email")).thenReturn("staff@test.com");
        when(request.getParameter("password")).thenReturn("staff123");
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("REDIRECT_URL")).thenReturn(null);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<AuthService> auth = mockConstruction(AuthService.class,
                (mock, ctx) -> when(mock.login("staff@test.com", "staff123")).thenReturn(emp));
             MockedConstruction<StatisticRepository> ignored = mockConstruction(StatisticRepository.class)) {
            new AuthController().doPost(request, response);
            verify(response).sendRedirect("/Assignment/employee/pos");
        }
    }

    @Test
    @DisplayName("AUTH-05: login honors REDIRECT_URL then clears it")
    void postLogin_withRedirectUrl() throws Exception {
        User mgr = manager();
        when(request.getParameter("email")).thenReturn("admin@test.com");
        when(request.getParameter("password")).thenReturn("Pass123");
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("REDIRECT_URL")).thenReturn("/Assignment/manager/bills");

        try (MockedConstruction<AuthService> auth = mockConstruction(AuthService.class,
                (mock, ctx) -> when(mock.login(anyString(), anyString())).thenReturn(mgr));
             MockedConstruction<StatisticRepository> ignored = mockConstruction(StatisticRepository.class)) {
            new AuthController().doPost(request, response);
            verify(response).sendRedirect("/Assignment/manager/bills");
            verify(session).removeAttribute("REDIRECT_URL");
        }
    }

    @Test
    @DisplayName("AUTH-06/07/08/09: failed login forwards with errorKey")
    void postLogin_failure_forwardsError() throws Exception {
        when(request.getParameter("email")).thenReturn("admin@test.com");
        when(request.getParameter("password")).thenReturn("wrong");
        when(request.getRequestDispatcher("/views/auth/login.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<AuthService> auth = mockConstruction(AuthService.class,
                (mock, ctx) -> when(mock.login(anyString(), anyString())).thenReturn(null));
             MockedConstruction<StatisticRepository> ignored = mockConstruction(StatisticRepository.class)) {
            new AuthController().doPost(request, response);
            verify(request).setAttribute("errorKey", "login.error");
            verify(dispatcher).forward(request, response);
            verify(response, never()).sendRedirect(anyString());
        }
    }

    @Test
    @DisplayName("AUTH-15: logout clears user and redirects to login")
    void getLogout_clearsAndRedirects() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/auth/logout");
        when(request.getSession(false)).thenReturn(session);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<AuthService> ignoredAuth = mockConstruction(AuthService.class);
             MockedConstruction<StatisticRepository> ignored = mockConstruction(StatisticRepository.class)) {
            new AuthController().doGet(request, response);
            verify(session).removeAttribute("user");
            verify(response).sendRedirect("/Assignment/auth/login");
        }
    }

    @Test
    @DisplayName("AUTH-16: logout without session does not NPE")
    void getLogout_noSession() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/auth/logout");
        when(request.getSession(false)).thenReturn(null);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<AuthService> ignoredAuth = mockConstruction(AuthService.class);
             MockedConstruction<StatisticRepository> ignored = mockConstruction(StatisticRepository.class)) {
            new AuthController().doGet(request, response);
            verify(response).sendRedirect("/Assignment/auth/login");
        }
    }

    @Test
    @DisplayName("AUTH-17: profile when authenticated forwards profile.jsp")
    void getProfile_authenticated() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/auth/profile");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(staff());
        when(request.getRequestDispatcher("/views/auth/profile.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<AuthService> ignoredAuth = mockConstruction(AuthService.class);
             MockedConstruction<StatisticRepository> ignored = mockConstruction(StatisticRepository.class)) {
            new AuthController().doGet(request, response);
            verify(dispatcher).forward(request, response);
        }
    }

    @Test
    @DisplayName("AUTH-18: profile when not authenticated redirects to login")
    void getProfile_unauthenticated() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/auth/profile");
        when(request.getSession(false)).thenReturn(null);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<AuthService> ignoredAuth = mockConstruction(AuthService.class);
             MockedConstruction<StatisticRepository> ignored = mockConstruction(StatisticRepository.class)) {
            new AuthController().doGet(request, response);
            verify(response).sendRedirect("/Assignment/auth/login");
        }
    }
}
