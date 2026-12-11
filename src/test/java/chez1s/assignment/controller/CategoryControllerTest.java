package chez1s.assignment.controller;

import chez1s.assignment.entity.Category;
import chez1s.assignment.service.CategoryService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * CAT-01 .. CAT-16 – CategoryController create/update/delete routing.
 */
@ExtendWith(MockitoExtension.class)
class CategoryControllerTest {

    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private RequestDispatcher dispatcher;

    @Test
    @DisplayName("CAT-01: GET list forwards categories")
    void get_list() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/manager/categories");
        when(request.getParameter("id")).thenReturn(null);
        when(request.getRequestDispatcher("/views/categories/list.jsp")).thenReturn(dispatcher);
        List<Category> cats = List.of(new Category());

        try (MockedConstruction<CategoryService> svc = mockConstruction(CategoryService.class,
                (mock, ctx) -> when(mock.getAllCategories()).thenReturn(cats))) {
            new CategoryController().doGet(request, response);
            verify(request).setAttribute("categories", cats);
            verify(request, never()).setAttribute(eq("category"), any());
            verify(dispatcher).forward(request, response);
        }
    }

    @Test
    @DisplayName("CAT-02: GET with valid id sets category")
    void get_withId() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/manager/categories");
        when(request.getParameter("id")).thenReturn("3");
        when(request.getRequestDispatcher("/views/categories/list.jsp")).thenReturn(dispatcher);
        Category cat = new Category();
        cat.setId(3);

        try (MockedConstruction<CategoryService> svc = mockConstruction(CategoryService.class,
                (mock, ctx) -> {
                    when(mock.getAllCategories()).thenReturn(List.of(cat));
                    when(mock.getCategoryById(3)).thenReturn(cat);
                })) {
            new CategoryController().doGet(request, response);
            verify(request).setAttribute("category", cat);
        }
    }

    @Test
    @DisplayName("CAT-05: POST id=0 creates category")
    void post_create() throws Exception {
        when(request.getParameter("name")).thenReturn("Trà sữa");
        when(request.getParameter("id")).thenReturn("0");
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<CategoryService> svc = mockConstruction(CategoryService.class)) {
            new CategoryController().doPost(request, response);
            verify(svc.constructed().get(0)).createCategory("Trà sữa");
            verify(svc.constructed().get(0), never()).updateCategory(anyInt(), anyString());
            verify(response).sendRedirect("/Assignment/employee/pos?tab=categories");
        }
    }

    @Test
    @DisplayName("CAT-06: POST id>0 updates category")
    void post_update() throws Exception {
        when(request.getParameter("name")).thenReturn("Cà phê mới");
        when(request.getParameter("id")).thenReturn("1");
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<CategoryService> svc = mockConstruction(CategoryService.class)) {
            new CategoryController().doPost(request, response);
            verify(svc.constructed().get(0)).updateCategory(1, "Cà phê mới");
            verify(svc.constructed().get(0), never()).createCategory(anyString());
        }
    }

    @Test
    @DisplayName("CAT-08: name is trimmed via ParamUtil before create")
    void post_trimsName() throws Exception {
        when(request.getParameter("name")).thenReturn("  Trà  ");
        when(request.getParameter("id")).thenReturn(null);
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<CategoryService> svc = mockConstruction(CategoryService.class)) {
            new CategoryController().doPost(request, response);
            verify(svc.constructed().get(0)).createCategory("Trà");
        }
    }

    @Test
    @DisplayName("CAT-14: invalid id treated as create")
    void post_invalidId_creates() throws Exception {
        when(request.getParameter("name")).thenReturn("Test");
        when(request.getParameter("id")).thenReturn("abc");
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<CategoryService> svc = mockConstruction(CategoryService.class)) {
            new CategoryController().doPost(request, response);
            verify(svc.constructed().get(0)).createCategory("Test");
        }
    }

    @Test
    @DisplayName("CAT-15/16: GET delete calls deleteCategory and redirects")
    void get_delete() throws Exception {
        when(request.getRequestURI()).thenReturn("/Assignment/manager/categories/delete");
        when(request.getParameter("id")).thenReturn("7");
        when(request.getContextPath()).thenReturn("/Assignment");

        try (MockedConstruction<CategoryService> svc = mockConstruction(CategoryService.class)) {
            new CategoryController().doGet(request, response);
            verify(svc.constructed().get(0)).deleteCategory(7);
            verify(response).sendRedirect("/Assignment/employee/pos?tab=categories");
            verify(request, never()).getRequestDispatcher(anyString());
        }
    }
}
