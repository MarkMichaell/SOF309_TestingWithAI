package chez1s.assignment.service;

import chez1s.assignment.entity.Category;
import chez1s.assignment.entity.Drink;
import chez1s.assignment.repository.DrinkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * DRK service layer – CRUD delegation (validation lives in controller/UI).
 */
@ExtendWith(MockitoExtension.class)
class DrinkServiceTest {

    @Mock
    private DrinkRepository drinkRepo;

    @InjectMocks
    private DrinkService drinkService;

    private Drink activeDrink;
    private Drink inactiveDrink;

    @BeforeEach
    void setUp() {
        Category cat = new Category();
        cat.setId(1);
        cat.setName("Coffee");

        activeDrink = new Drink();
        activeDrink.setId(1);
        activeDrink.setName("Latte");
        activeDrink.setPrice(35000);
        activeDrink.setActive(true);
        activeDrink.setCategory(cat);

        inactiveDrink = new Drink();
        inactiveDrink.setId(2);
        inactiveDrink.setName("Old Drink");
        inactiveDrink.setPrice(20000);
        inactiveDrink.setActive(false);
        inactiveDrink.setCategory(cat);
    }

    @Test
    @DisplayName("DRK-01 service: getAllDrinks includes inactive")
    void getAllDrinks() {
        when(drinkRepo.findAll()).thenReturn(List.of(activeDrink, inactiveDrink));
        assertEquals(2, drinkService.getAllDrinks().size());
    }

    @Test
    @DisplayName("getActiveDrinks filters active=true")
    void getActiveDrinks() {
        when(drinkRepo.findByActive(true)).thenReturn(List.of(activeDrink));
        List<Drink> result = drinkService.getActiveDrinks();
        assertEquals(1, result.size());
        assertTrue(result.get(0).isActive());
    }

    @Test
    @DisplayName("DRK-04: createDrink delegates to repository")
    void createDrink() {
        drinkService.createDrink(activeDrink);
        verify(drinkRepo).create(activeDrink);
    }

    @Test
    @DisplayName("DRK-27/28: updateDrink delegates to repository")
    void updateDrink() {
        drinkService.updateDrink(activeDrink);
        verify(drinkRepo).update(activeDrink);
    }

    @Test
    @DisplayName("DRK-35: deleteDrink delegates to repository")
    void deleteDrink() {
        drinkService.deleteDrink(1);
        verify(drinkRepo).delete(1);
    }

    @Test
    @DisplayName("getDrinkById found / missing")
    void getDrinkById() {
        when(drinkRepo.findById(1)).thenReturn(activeDrink);
        when(drinkRepo.findById(999)).thenReturn(null);
        assertEquals("Latte", drinkService.getDrinkById(1).getName());
        assertNull(drinkService.getDrinkById(999));
    }

    @Test
    @DisplayName("DRK-07/08: service does not validate price <= 0")
    void createDrink_noPriceGuard() {
        Drink bad = new Drink();
        bad.setName("Bad");
        bad.setPrice(-100);
        drinkService.createDrink(bad);
        verify(drinkRepo).create(argThat(d -> d.getPrice() == -100));
    }
}
