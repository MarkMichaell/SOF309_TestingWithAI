package chez1s.assignment.service;

import chez1s.assignment.entity.Category;
import chez1s.assignment.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * UT-10 / UT-11 / CAT service branches – soft vs hard delete.
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepo;

    @InjectMocks
    private CategoryService categoryService;

    private Category existingCategory;

    @BeforeEach
    void setUp() {
        existingCategory = new Category();
        existingCategory.setId(1);
        existingCategory.setName("Coffee");
        existingCategory.setActive(true);
    }

    @Test
    @DisplayName("CAT-01 service: list all")
    void getAllCategories() {
        when(categoryRepo.findAll()).thenReturn(List.of(existingCategory));
        assertEquals(1, categoryService.getAllCategories().size());
    }

    @Test
    @DisplayName("CAT-05: create sets active=true")
    void createCategory() {
        categoryService.createCategory("Tea");
        verify(categoryRepo).create(argThat(c -> "Tea".equals(c.getName()) && c.isActive()));
    }

    @Test
    @DisplayName("CAT-06: update changes name only")
    void updateCategory() {
        when(categoryRepo.findById(1)).thenReturn(existingCategory);
        categoryService.updateCategory(1, "New Coffee");
        assertEquals("New Coffee", existingCategory.getName());
        assertTrue(existingCategory.isActive());
        verify(categoryRepo).update(existingCategory);
    }

    @Test
    @DisplayName("CAT-13: update missing id is no-op")
    void updateMissing_noOp() {
        when(categoryRepo.findById(999)).thenReturn(null);
        categoryService.updateCategory(999, "X");
        verify(categoryRepo, never()).update(any());
    }

    @Test
    @DisplayName("UT-10 / CAT-16: drinkCount > 0 → soft delete active=false")
    void delete_softWhenHasDrinks() {
        when(categoryRepo.countDrinksInCategory(1)).thenReturn(1L);
        when(categoryRepo.findById(1)).thenReturn(existingCategory);

        categoryService.deleteCategory(1);

        assertFalse(existingCategory.isActive());
        verify(categoryRepo).update(existingCategory);
        verify(categoryRepo, never()).delete(anyInt());
    }

    @Test
    @DisplayName("UT-11 / CAT-15: drinkCount == 0 → hard delete")
    void delete_hardWhenEmpty() {
        when(categoryRepo.countDrinksInCategory(2)).thenReturn(0L);
        categoryService.deleteCategory(2);
        verify(categoryRepo).delete(2);
        verify(categoryRepo, never()).update(any());
    }

    @Test
    @DisplayName("soft delete when category missing after count>0 is safe")
    void delete_softMissingCategory() {
        when(categoryRepo.countDrinksInCategory(9)).thenReturn(3L);
        when(categoryRepo.findById(9)).thenReturn(null);
        assertDoesNotThrow(() -> categoryService.deleteCategory(9));
        verify(categoryRepo, never()).update(any());
        verify(categoryRepo, never()).delete(anyInt());
    }
}
