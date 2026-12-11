package chez1s.assignment.service;

import chez1s.assignment.dto.CheckoutRequest;
import chez1s.assignment.entity.*;
import chez1s.assignment.repository.BillRepository;
import chez1s.assignment.util.JpaUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * BILL service – checkout/cancel/search + EM-backed addDrink/updateQuantity/updateStatus/checkoutGuest.
 */
@ExtendWith(MockitoExtension.class)
class BillServiceTest {

    @Mock
    private BillRepository billRepo;
    @Mock
    private EntityManager em;
    @Mock
    private EntityTransaction tx;

    private BillService billService;

    private Bill waitingBill;
    private Bill finishedBill;
    private Bill cancelledBill;
    private User staff;
    private Drink latte;

    @BeforeEach
    void setUp() {
        billService = new BillService(billRepo);

        staff = new User();
        staff.setId(1);
        staff.setRole(false);

        latte = new Drink();
        latte.setId(10);
        latte.setName("Latte");
        latte.setPrice(35000);
        latte.setActive(true);

        BillDetail detail = new BillDetail();
        detail.setId(1);
        detail.setDrink(latte);
        detail.setQuantity(2);
        detail.setPrice(35000);

        waitingBill = new Bill();
        waitingBill.setId(1);
        waitingBill.setCode("BILL-1000");
        waitingBill.setStatus(BillStatus.WAITING);
        waitingBill.setTotal(70000);
        waitingBill.setUser(staff);
        waitingBill.setCreatedAt(new Date());
        waitingBill.setBillDetails(new ArrayList<>(List.of(detail)));

        finishedBill = new Bill();
        finishedBill.setId(2);
        finishedBill.setStatus(BillStatus.FINISHED);
        finishedBill.setTotal(50000);

        cancelledBill = new Bill();
        cancelledBill.setId(3);
        cancelledBill.setStatus(BillStatus.CANCELLED);
    }

    private MockedStatic<JpaUtil> mockJpa() {
        MockedStatic<JpaUtil> jpa = mockStatic(JpaUtil.class);
        jpa.when(JpaUtil::getEntityManager).thenReturn(em);
        when(em.getTransaction()).thenReturn(tx);
        return jpa;
    }

    @Test
    @DisplayName("checkout WAITING → FINISHED")
    void checkout_waiting() {
        when(billRepo.findById(1)).thenReturn(waitingBill);
        billService.checkout(1);
        assertEquals(BillStatus.FINISHED, waitingBill.getStatus());
        verify(billRepo).update(waitingBill);
    }

    @Test
    @DisplayName("checkout non-WAITING / missing → no update")
    void checkout_guard() {
        when(billRepo.findById(2)).thenReturn(finishedBill);
        when(billRepo.findById(999)).thenReturn(null);
        billService.checkout(2);
        billService.checkout(999);
        verify(billRepo, never()).update(any());
    }

    @Test
    @DisplayName("cancel WAITING → CANCELLED")
    void cancel_waiting() {
        when(billRepo.findById(1)).thenReturn(waitingBill);
        billService.cancel(1);
        assertEquals(BillStatus.CANCELLED, waitingBill.getStatus());
        verify(billRepo).update(waitingBill);
    }

    @Test
    @DisplayName("cancel non-WAITING → no update")
    void cancel_guard() {
        when(billRepo.findById(3)).thenReturn(cancelledBill);
        billService.cancel(3);
        verify(billRepo, never()).update(any());
    }

    @Test
    @DisplayName("search / ownership delegates")
    void searchAndOwnership() {
        when(billRepo.searchBills("BILL", "WAITING")).thenReturn(List.of(waitingBill));
        when(billRepo.searchUserBills(1, null, null)).thenReturn(List.of(waitingBill));
        when(billRepo.findByIdAndUserId(1, 1)).thenReturn(waitingBill);
        when(billRepo.findByIdAndUserId(1, 99)).thenReturn(null);

        assertEquals(1, billService.searchBills("BILL", "WAITING").size());
        assertEquals(1, billService.searchUserBills(1, null, null).size());
        assertNotNull(billService.getBill(1, 1));
        assertNull(billService.getBill(1, 99));
    }

    @Test
    @DisplayName("BILL-13 service: updateStatus valid enum")
    void updateStatus_valid() {
        try (MockedStatic<JpaUtil> ignored = mockJpa()) {
            when(em.find(Bill.class, 1)).thenReturn(waitingBill);
            billService.updateStatus(1, "FINISHED");
            assertEquals(BillStatus.FINISHED, waitingBill.getStatus());
            verify(em).merge(waitingBill);
            verify(tx).commit();
            verify(em).close();
        }
    }

    @Test
    @DisplayName("BILL-19: updateStatus invalid enum throws and rolls back")
    void updateStatus_invalidEnum() {
        try (MockedStatic<JpaUtil> ignored = mockJpa()) {
            when(em.find(Bill.class, 1)).thenReturn(waitingBill);
            when(tx.isActive()).thenReturn(true);

            assertThrows(IllegalArgumentException.class,
                    () -> billService.updateStatus(1, "ABC"));
            verify(tx).rollback();
            verify(em).close();
            assertEquals(BillStatus.WAITING, waitingBill.getStatus());
        }
    }

    @Test
    @DisplayName("BILL-21: updateStatus missing bill is no-op")
    void updateStatus_missingBill() {
        try (MockedStatic<JpaUtil> ignored = mockJpa()) {
            when(em.find(Bill.class, 999)).thenReturn(null);
            billService.updateStatus(999, "FINISHED");
            verify(em, never()).merge(any());
            verify(tx).commit();
        }
    }

    @Test
    @DisplayName("addDrinkToBill: new bill when billId null/0")
    void addDrinkToBill_createNew() {
        try (MockedStatic<JpaUtil> ignored = mockJpa()) {
            when(em.find(Drink.class, 10)).thenReturn(latte);
            doAnswer(inv -> {
                Bill bill = inv.getArgument(0);
                bill.setId(100);
                return null;
            }).when(em).persist(any(Bill.class));

            Integer id = billService.addDrinkToBill(null, 1, 10, staff);
            assertEquals(100, id);
            verify(em).persist(any(Bill.class));
            verify(tx).commit();
        }
    }

    @Test
    @DisplayName("addDrinkToBill: existing non-WAITING returns 0")
    void addDrinkToBill_notWaiting() {
        try (MockedStatic<JpaUtil> ignored = mockJpa()) {
            when(em.find(Drink.class, 10)).thenReturn(latte);
            when(em.find(Bill.class, 2)).thenReturn(finishedBill);

            Integer id = billService.addDrinkToBill(2, 1, 10, staff);
            assertEquals(0, id);
            verify(tx, never()).commit();
        }
    }

    @Test
    @DisplayName("addDrinkToBill: increments quantity when drink already on WAITING bill")
    void addDrinkToBill_incrementExisting() {
        try (MockedStatic<JpaUtil> ignored = mockJpa()) {
            when(em.find(Drink.class, 10)).thenReturn(latte);
            when(em.find(Bill.class, 1)).thenReturn(waitingBill);

            Integer id = billService.addDrinkToBill(1, 1, 10, staff);
            assertEquals(1, id);
            assertEquals(3, waitingBill.getBillDetails().get(0).getQuantity());
            assertEquals(105000, waitingBill.getTotal());
            verify(em).merge(waitingBill);
            verify(tx).commit();
        }
    }

    @Test
    @DisplayName("updateQuantity: qty<=0 removes detail; else updates")
    void updateQuantity_branches() {
        try (MockedStatic<JpaUtil> ignored = mockJpa()) {
            when(em.find(Bill.class, 1)).thenReturn(waitingBill);
            billService.updateQuantity(1, 10, 5);
            assertEquals(5, waitingBill.getBillDetails().get(0).getQuantity());
            assertEquals(175000, waitingBill.getTotal());
        }

        try (MockedStatic<JpaUtil> ignored = mockJpa()) {
            when(em.find(Bill.class, 1)).thenReturn(waitingBill);
            billService.updateQuantity(1, 10, 0);
            assertTrue(waitingBill.getBillDetails().isEmpty());
            assertEquals(0, waitingBill.getTotal());
            verify(em).remove(any(BillDetail.class));
        }
    }

    @Test
    @DisplayName("updateQuantity: non-WAITING is no-op")
    void updateQuantity_notWaiting() {
        try (MockedStatic<JpaUtil> ignored = mockJpa()) {
            when(em.find(Bill.class, 2)).thenReturn(finishedBill);
            billService.updateQuantity(2, 10, 3);
            verify(em, never()).merge(any());
        }
    }

    @Test
    @DisplayName("checkoutGuestBill: creates WAITING bill, applies points")
    void checkoutGuestBill_basic() {
        Guest guest = new Guest();
        guest.setId(7);
        guest.setPoint(10);

        CheckoutRequest.CartItem item = new CheckoutRequest.CartItem();
        item.setDrinkId(10);
        item.setQuantity(2);
        item.setNote("ít đá");

        CheckoutRequest req = new CheckoutRequest();
        req.setGuestName("A");
        req.setGuestPhone("0900");
        req.setPaymentMethod("CASH");
        req.setItems(List.of(item));

        try (MockedStatic<JpaUtil> ignored = mockJpa()) {
            when(em.find(Drink.class, 10)).thenReturn(latte);
            doAnswer(inv -> {
                Bill bill = inv.getArgument(0);
                bill.setId(55);
                return null;
            }).when(em).persist(any(Bill.class));

            Bill result = billService.checkoutGuestBill(req, guest);
            assertEquals(55, result.getId());
            assertEquals(BillStatus.WAITING, result.getStatus());
            assertEquals(70000, result.getTotal());
            assertEquals(10 + 70, guest.getPoint()); // 70000/1000 = 70
            verify(em).merge(guest);
            verify(tx).commit();
        }
    }
}
