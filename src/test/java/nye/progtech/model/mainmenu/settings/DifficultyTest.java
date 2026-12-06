package nye.progtech.model.mainmenu.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

//A Difficulty enum egységtesztjei.

class DifficultyTest {

    //Teszteli, hogy mindhárom nehézség helyes járműszámot és megjelenítendő nevet ad vissza,
    //és a LEVELS_PER_DIFFICULTY konstans értéke 6.

    @Test
    void definesVehicleCountsAndDisplayNames() {
        assertEquals(6, Difficulty.EASY.vehicleCount());
        assertEquals("Könnyű", Difficulty.EASY.displayName());
        assertEquals(14, Difficulty.MEDIUM.vehicleCount());
        assertEquals("Közepes", Difficulty.MEDIUM.displayName());
        assertEquals(18, Difficulty.HARD.vehicleCount());
        assertEquals("Nehéz", Difficulty.HARD.displayName());
        assertEquals(6, Difficulty.LEVELS_PER_DIFFICULTY);
    }
}
