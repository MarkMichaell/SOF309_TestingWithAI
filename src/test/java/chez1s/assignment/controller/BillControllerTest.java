package chez1s.assignment.controller;

import chez1s.assignment.entity.Bill;
import chez1s.assignment.entity.BillStatus;
import chez1s.assignment.entity.User;
import chez1s.assignment.service.BillService;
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

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * BILL-01 .. BILL-21 – BillController role / validation branches.
 */
@ExtendWith(MockitoExtension.class)
class BillControllerTest {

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
        u.setRole(true);
        return u;
    }

    private User staff() {
        User u = new User();
        u.setId(2);
        u.setRole(false);
        return u;
    }

    private void stubLoggedIn(User user) {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(user);
    }

    @Test
    @DisplayName("BILL-01: manager GET uses searchBills")
    void get_manager_listsAll() throws Exception {
        stubLoggedIn(manager());
        when(request.getParameter("query")).thenReturn(null);
        when(request.getParameter("status")).thenReturn(null);
        when(request.getParameter("id")).thenReturn(null);
        when(request.getRequestDispatcher("/views/bills/list.jsp")).thenReturn(dispatcher);
        List<Bill> bills = List.of(new Bill());

        try (MockedConstruction<BillService> svc = mockConstruction(BillService.class,
                (mock, ctx) -> when(mock.searchBills(null, null)).thenReturn(bills))) {
            new BillController().doGet(request, response);
            verify(svc.constructed().get(0)).searchBills(null, null);
            verify(svc.constructed().get(0), never()).searchUserBills(anyInt(), any(), any());
            verify(request).setAttribute("bills", bills);
            verify(dispatcher).forward(request, response);
        }
    }

    @Test
    @DisplayName("BILL-02: staff GET uses searchUserBills")
    void get_staff_listsOwn() throws Exception {
        stubLoggedIn(staff());
        when(request.getParameter("query")).thenReturn(null);
        when(request.getParameter("status")).thenReturn(null);
        when(request.getParameter("id")).thenReturn(null);
        when(request.getRequestDispatcher("/views/bills/list.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<BillService> svc = mockConstruction(BillService.class,
                (mock, ctx) -> when(mock.searchUserBills(2, null, null)).thenReturn(Collections.emptyList()))) {
            new BillController().doGet(request, response);
            verify(svc.constructed().get(0)).searchUserBills(2, null, null);
            verify(svc.constructed().get(0), never()).searchBills(any(), any());
        }
    }

    @Test
    @DisplayName("BILL-06: manager detail uses getBillById")
    void get_manager_detail() throws Exception {
        stubLoggedIn(manager());
        when(request.getParameter("query")).thenReturn(null);
        when(request.getParameter("status")).thenReturn(null);
        when(request.getParameter("id")).thenReturn("10");
        when(request.getRequestDispatcher("/views/bills/list.jsp")).thenReturn(dispatcher);
        Bill bill = new Bill();
        bill.setId(10);

        try (MockedConstruction<BillService> svc = mockConstruction(BillService.class,
                (mock, ctx) -> {
                    when(mock.searchBills(null, null)).thenReturn(List.of(bill));
                    when(mock.getBillById(10)).thenReturn(bill);
                })) {
            new BillController().doGet(request, response);
            verify(svc.constructed().get(0)).getBillById(10);
            verify(request).setAttribute("bill", bill);
        }
    }

    @Test
    @DisplayName("BILL-07/08: staff detail uses getBill(id, userId)")
    void get_staff_detailScoped() throws Exception {
        stubLoggedIn(staff());
        when(request.getParameter("query")).thenReturn(null);
        when(request.getParameter("status")).thenReturn(null);
        when(request.getParameter("id")).thenReturn("10");
        when(request.getRequestDispatcher("/views/bills/list.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<BillService> svc = mockConstruction(BillService.class,
                (mock, ctx) -> {
                    when(mock.searchUserBills(2, null, null)).thenReturn(Collections.emptyList());
                    when(mock.getBill(10, 2)).thenReturn(null);
                })) {
            new BillController().doGet(request, response);
            verify(svc.constructed().get(0)).getBill(10, 2);
            verify(svc.constructed().get(0), never()).getBillById(anyInt());
            verify(request).setAttribute("bill", null);
        }
    }

    @Test
    @DisplayName("BILL-09/10: id <= 0 or invalid → no bill attribute load")
    void get_invalidDetailId_skipsBill() throws Exception {
        stubLoggedIn(manager());
        when(request.getParameter("query")).thenReturn(null);
        when(request.getParameter("status")).thenReturn(null);
        when(request.getParameter("id")).thenReturn("0");
        when(request.getRequestDispatcher("/views/bills/list.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<BillService> svc = mockConstruction(BillService.class,
                (mock, ctx) -> when(mock.searchBills(null, null)).thenReturn(Collections.emptyList()))) {
            new BillController().doGet(request, response);
            verify(svc.constructed().get(0), never()).getBillById(anyInt());
            verify(request, never()).setAttribute(eq("bill"), any());
        }
    }

    @Test
    @DisplayName("BILL-15: staff POST → 403 Forbidden")
    void post_staff_forbidden() throws Exception {
        stubLoggedIn(staff());

        try (MockedConstruction<BillService> svc = mockConstruction(BillService.class)) {
            new BillController().doPost(request, response);
            verify(response).sendError(HttpServletResponse.SC_FORBIDDEN);
            verify(svc.constructed().get(0), never()).updateStatus(anyInt(), anyString());
            verify(response, never()).sendRedirect(anyString());
        }
    }

    @Test
    @DisplayName("BILL-13: manager POST valid status calls updateStatus and redirects")
    void post_manager_validStatus() throws Exception {
        stubLoggedIn(manager());
        when(request.getParameter("billId")).thenReturn("5");
        when(request.getParameter("status")).thenReturn(BillStatus.FINISHED.name());
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<BillService> svc = mockConstruction(BillService.class)) {
            new BillController().doPost(request, response);
            verify(svc.constructed().get(0)).updateStatus(5, "FINISHED");
            verify(response).sendRedirect("/Assignment/manager/bills?id=5");
        }
    }

    @Test
    @DisplayName("BILL-16/17/18: billId<=0 or blank/null status skips updateStatus")
    void post_manager_skipsInvalid() throws Exception {
        stubLoggedIn(manager());
        when(request.getContextPath()).thenReturn("/Assignment");

        // billId = 0
        when(request.getParameter("billId")).thenReturn("0");
        when(request.getParameter("status")).thenReturn("FINISHED");
        try (MockedConstruction<BillService> svc = mockConstruction(BillService.class)) {
            new BillController().doPost(request, response);
            verify(svc.constructed().get(0), never()).updateStatus(anyInt(), anyString());
            verify(response).sendRedirect("/Assignment/manager/bills?id=0");
        }

        // status null
        reset(response);
        when(request.getParameter("billId")).thenReturn("5");
        when(request.getParameter("status")).thenReturn(null);
        try (MockedConstruction<BillService> svc = mockConstruction(BillService.class)) {
            new BillController().doPost(request, response);
            verify(svc.constructed().get(0), never()).updateStatus(anyInt(), anyString());
        }

        // status empty
        reset(response);
        when(request.getParameter("status")).thenReturn("");
        try (MockedConstruction<BillService> svc = mockConstruction(BillService.class)) {
            new BillController().doPost(request, response);
            verify(svc.constructed().get(0), never()).updateStatus(anyInt(), anyString());
        }
    }
}
