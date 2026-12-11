package chez1s.assignment.controller;

import chez1s.assignment.entity.Category;
import chez1s.assignment.entity.Drink;
import chez1s.assignment.service.CategoryService;
import chez1s.assignment.service.DrinkService;
import chez1s.assignment.util.FileUtil;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * DRK-01 .. DRK-34 – DrinkController list/form/save/image/active branches.
 */
@ExtendWith(MockitoExtension.class)
class DrinkControllerTest {

    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private HttpSession session;
    @Mock
    private RequestDispatcher dispatcher;

    private Category category() {
        Category c = new Category();
        c.setId(1);
        c.setName("Coffee");
        c.setActive(true);
        return c;
    }

    private Drink existingDrink() {
        Drink d = new Drink();
        d.setId(1);
        d.setName("Latte");
        d.setPrice(35000);
        d.setActive(true);
        d.setImage("old.png");
        d.setCategory(category());
        return d;
    }

    @Test
    @DisplayName("DRK-01: GET list sets drinks + categories")
    void get_list() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/manager/drinks");
        when(request.getRequestDispatcher("/views/drink/manager-list.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<DrinkService> drinks = mockConstruction(DrinkService.class,
                (mock, ctx) -> when(mock.getAllDrinks()).thenReturn(List.of(existingDrink())));
             MockedConstruction<CategoryService> cats = mockConstruction(CategoryService.class,
                     (mock, ctx) -> when(mock.getAllCategories()).thenReturn(List.of(category())))) {
            new DrinkController().doGet(request, response);
            verify(request).setAttribute(eq("drinks"), any());
            verify(request).setAttribute(eq("categories"), any());
            verify(dispatcher).forward(request, response);
        }
    }

    @Test
    @DisplayName("DRK-02: GET form create vs edit")
    void get_form() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/manager/drinks/form");
        when(request.getParameter("id")).thenReturn(null);
        when(request.getRequestDispatcher("/views/drink/drink-form.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<DrinkService> drinks = mockConstruction(DrinkService.class);
             MockedConstruction<CategoryService> cats = mockConstruction(CategoryService.class,
                     (mock, ctx) -> when(mock.getAllCategories()).thenReturn(List.of(category())))) {
            new DrinkController().doGet(request, response);
            verify(drinks.constructed().get(0), never()).getDrinkById(anyInt());
            verify(dispatcher).forward(request, response);
        }

        when(request.getParameter("id")).thenReturn("1");
        Drink drink = existingDrink();
        try (MockedConstruction<DrinkService> drinks = mockConstruction(DrinkService.class,
                (mock, ctx) -> when(mock.getDrinkById(1)).thenReturn(drink));
             MockedConstruction<CategoryService> cats = mockConstruction(CategoryService.class,
                     (mock, ctx) -> when(mock.getAllCategories()).thenReturn(List.of(category())))) {
            new DrinkController().doGet(request, response);
            verify(request).setAttribute("drink", drink);
        }
    }

    @Test
    @DisplayName("DRK-04/05/12: create with active=1, optional image, sets message")
    void post_create_activeTrue() throws Exception {
        when(request.getParameter("id")).thenReturn("0");
        when(request.getParameter("name")).thenReturn("Latte");
        when(request.getParameter("description")).thenReturn("Ngon");
        when(request.getParameter("price")).thenReturn("45000");
        when(request.getParameter("active")).thenReturn("1");
        when(request.getParameter("categoryId")).thenReturn("1");
        when(request.getSession()).thenReturn(session);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<DrinkService> drinks = mockConstruction(DrinkService.class);
             MockedConstruction<CategoryService> cats = mockConstruction(CategoryService.class,
                     (mock, ctx) -> when(mock.getCategoryById(1)).thenReturn(category()));
             MockedStatic<FileUtil> files = mockStatic(FileUtil.class)) {
            files.when(() -> FileUtil.upload(request, "image")).thenReturn("latte.png");

            new DrinkController().doPost(request, response);

            verify(drinks.constructed().get(0)).createDrink(argThat(d ->
                    d.getName().equals("Latte")
                            && d.getPrice() == 45000
                            && d.isActive()
                            && "latte.png".equals(d.getImage())));
            verify(session).setAttribute("message", "Product saved successfully!");
            verify(response).sendRedirect("/Assignment/employee/pos?tab=drinks");
        }
    }

    @Test
    @DisplayName("DRK-13/14: active != 1 → active=false")
    void post_activeNotOne() throws Exception {
        when(request.getParameter("id")).thenReturn("0");
        when(request.getParameter("name")).thenReturn("X");
        when(request.getParameter("description")).thenReturn("");
        when(request.getParameter("price")).thenReturn("1000");
        when(request.getParameter("active")).thenReturn("0");
        when(request.getParameter("categoryId")).thenReturn("1");
        when(request.getSession()).thenReturn(session);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<DrinkService> drinks = mockConstruction(DrinkService.class);
             MockedConstruction<CategoryService> cats = mockConstruction(CategoryService.class,
                     (mock, ctx) -> when(mock.getCategoryById(1)).thenReturn(category()));
             MockedStatic<FileUtil> files = mockStatic(FileUtil.class)) {
            files.when(() -> FileUtil.upload(request, "image")).thenReturn("");

            new DrinkController().doPost(request, response);
            verify(drinks.constructed().get(0)).createDrink(argThat(d -> !d.isActive()));
        }
    }

    @Test
    @DisplayName("DRK-27: update without new image keeps old image, no delete")
    void post_update_keepImage() throws Exception {
        Drink drink = existingDrink();
        when(request.getParameter("id")).thenReturn("1");
        when(request.getParameter("name")).thenReturn("Latte New");
        when(request.getParameter("description")).thenReturn("desc");
        when(request.getParameter("price")).thenReturn("40000");
        when(request.getParameter("active")).thenReturn("1");
        when(request.getParameter("categoryId")).thenReturn("1");
        when(request.getSession()).thenReturn(session);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<DrinkService> drinks = mockConstruction(DrinkService.class,
                (mock, ctx) -> when(mock.getDrinkById(1)).thenReturn(drink));
             MockedConstruction<CategoryService> cats = mockConstruction(CategoryService.class,
                     (mock, ctx) -> when(mock.getCategoryById(1)).thenReturn(category()));
             MockedStatic<FileUtil> files = mockStatic(FileUtil.class)) {
            files.when(() -> FileUtil.upload(request, "image")).thenReturn("");

            new DrinkController().doPost(request, response);

            assertEquals("old.png", drink.getImage());
            files.verify(() -> FileUtil.delete(any(), anyString()), never());
            verify(drinks.constructed().get(0)).updateDrink(drink);
            verify(session).setAttribute("message", "Product saved successfully!");
        }
    }

    @Test
    @DisplayName("DRK-28: update with new image deletes old then sets new")
    void post_update_replaceImage() throws Exception {
        Drink drink = existingDrink();
        when(request.getParameter("id")).thenReturn("1");
        when(request.getParameter("name")).thenReturn("Latte");
        when(request.getParameter("description")).thenReturn("desc");
        when(request.getParameter("price")).thenReturn("35000");
        when(request.getParameter("active")).thenReturn("1");
        when(request.getParameter("categoryId")).thenReturn("1");
        when(request.getSession()).thenReturn(session);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<DrinkService> drinks = mockConstruction(DrinkService.class,
                (mock, ctx) -> when(mock.getDrinkById(1)).thenReturn(drink));
             MockedConstruction<CategoryService> cats = mockConstruction(CategoryService.class,
                     (mock, ctx) -> when(mock.getCategoryById(1)).thenReturn(category()));
             MockedStatic<FileUtil> files = mockStatic(FileUtil.class)) {
            files.when(() -> FileUtil.upload(request, "image")).thenReturn("new.png");
            files.when(() -> FileUtil.delete(request, "old.png")).thenReturn(true);

            new DrinkController().doPost(request, response);

            files.verify(() -> FileUtil.delete(request, "old.png"));
            assertEquals("new.png", drink.getImage());
            verify(drinks.constructed().get(0)).updateDrink(drink);
        }
    }

    @Test
    @DisplayName("DRK-29: update image when drink had no image → no delete")
    void post_update_newImage_noOld() throws Exception {
        Drink drink = existingDrink();
        drink.setImage(null);
        when(request.getParameter("id")).thenReturn("1");
        when(request.getParameter("name")).thenReturn("Latte");
        when(request.getParameter("description")).thenReturn("");
        when(request.getParameter("price")).thenReturn("35000");
        when(request.getParameter("active")).thenReturn("1");
        when(request.getParameter("categoryId")).thenReturn("1");
        when(request.getSession()).thenReturn(session);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<DrinkService> drinks = mockConstruction(DrinkService.class,
                (mock, ctx) -> when(mock.getDrinkById(1)).thenReturn(drink));
             MockedConstruction<CategoryService> cats = mockConstruction(CategoryService.class,
                     (mock, ctx) -> when(mock.getCategoryById(1)).thenReturn(category()));
             MockedStatic<FileUtil> files = mockStatic(FileUtil.class)) {
            files.when(() -> FileUtil.upload(request, "image")).thenReturn("new.png");

            new DrinkController().doPost(request, response);
            files.verify(() -> FileUtil.delete(any(), anyString()), never());
            assertEquals("new.png", drink.getImage());
        }
    }

    @Test
    @DisplayName("DRK save failure sets session error")
    void post_serviceThrows_setsError() throws Exception {
        when(request.getParameter("id")).thenReturn("0");
        when(request.getParameter("name")).thenReturn("X");
        when(request.getParameter("description")).thenReturn("");
        when(request.getParameter("price")).thenReturn("1");
        when(request.getParameter("active")).thenReturn("1");
        when(request.getParameter("categoryId")).thenReturn("1");
        when(request.getSession()).thenReturn(session);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<DrinkService> drinks = mockConstruction(DrinkService.class,
                (mock, ctx) -> doThrow(new RuntimeException("FK fail")).when(mock).createDrink(any()));
             MockedConstruction<CategoryService> cats = mockConstruction(CategoryService.class,
                     (mock, ctx) -> when(mock.getCategoryById(1)).thenReturn(category()));
             MockedStatic<FileUtil> files = mockStatic(FileUtil.class)) {
            files.when(() -> FileUtil.upload(request, "image")).thenReturn("");

            new DrinkController().doPost(request, response);
            verify(session).setAttribute(eq("error"), contains("Error saving product:"));
            verify(session, never()).setAttribute(eq("message"), anyString());
            verify(response).sendRedirect("/Assignment/employee/pos?tab=drinks");
        }
    }

    @Test
    @DisplayName("DRK-35: GET delete calls deleteDrink and redirects")
    void get_delete() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/manager/drinks/delete");
        when(request.getParameter("id")).thenReturn("2");
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<DrinkService> drinks = mockConstruction(DrinkService.class);
             MockedConstruction<CategoryService> cats = mockConstruction(CategoryService.class)) {
            new DrinkController().doGet(request, response);
            verify(drinks.constructed().get(0)).deleteDrink(2);
            verify(response).sendRedirect("/Assignment/employee/pos?tab=drinks");
        }
    }
}
