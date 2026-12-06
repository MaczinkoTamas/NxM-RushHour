package nye.progtech.model.mainmenu.play;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.map.Level;
import nye.progtech.persistence.LevelLoader;
import nye.progtech.ui.MainMenu;
import nye.progtech.ui.PlayMenu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

//A PlayMenu osztály egységtesztjei.

 // A PlayMenu amely a pályaválasztó menü állapotát tárolja:
 // a betöltött pályák listáját és az
 // éppen kiválasztott nehézségi szintet. A menü a kiválasztott
 // nehézség pályáit tudja listázni (levelNames(), difficultyLevels()).

class PlayMenuTest {

     // Teszteli, hogy a menü megnyitásakor az alapértelmezett EASY
     // nehézség van kiválasztva, és az ehhez tartozó 6 pálya jelenik meg.

    @Test
    void showsLevelsForSelectedDifficulty() throws IOException {
        var levels = LevelLoader.loadLevels();
        PlayMenu menu = new MainMenu().openPlayMenu(levels);

        assertEquals(3, menu.difficultyNames().size());
        assertEquals(Difficulty.EASY, menu.selectedDifficulty());
        assertEquals(6, menu.levelNames().size());
        assertEquals("Nyitott garázs", menu.levelNames().getFirst());
    }

    //Teszteli, hogy másik nehézségre váltás után csak az ahhoz tartozó pályák jelennek meg.

    @Test
    void selectsAnotherDifficultyAndShowsOnlyItsLevels() throws IOException {
        var levels = LevelLoader.loadLevels();
        PlayMenu menu = new MainMenu().openPlayMenu(levels)
                .selectDifficulty(Difficulty.MEDIUM);

        assertEquals(Difficulty.MEDIUM, menu.selectedDifficulty());
        assertEquals(Difficulty.LEVELS_PER_DIFFICULTY, menu.levelNames().size());
        assertEquals("Rakparti torlódás", menu.levelNames().getFirst());
    }

    // Teszteli, hogy mindhárom nehézségi szint (Könnyű, Közepes, Nehéz)
    // kiválasztható, és mindegyikhez pontosan LEVELS_PER_DIFFICULTY
    // pálya tartozik a megfelelő sorrendben.

    @Test
    void listsLevelsForAllDifficulties() throws IOException {
        var levels = LevelLoader.loadLevels();
        PlayMenu menu = new MainMenu().openPlayMenu(levels);

        assertEquals(List.of("Könnyű", "Közepes", "Nehéz"), menu.difficultyNames());

        var expectedFirstLevels = List.of(
                List.of("Nyitott garázs", "Kettős torlasz", "Átjáró",
                        "Sarokzár", "Kanyargó út", "Utolsó manőver"),
                List.of("Rakparti torlódás", "Konténerudvar", "Függőleges zsilipek",
                        "Szűk parkolórács", "Híd alatti csomó", "Kettős felüljáró"),
                List.of("Szűk átjáró", "Kanyargós körút", "Raktárnegyed",
                        "Kettős zsákutca", "Forgalmi labirintus", "Végső torlódás"));
        var difficulties = List.of(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD);

        for (int i = 0; i < difficulties.size(); i++) {
            PlayMenu selected = menu.selectDifficulty(difficulties.get(i));

            assertEquals(difficulties.get(i), selected.selectedDifficulty());
            assertEquals(Difficulty.LEVELS_PER_DIFFICULTY, selected.levelNames().size());
            assertEquals(expectedFirstLevels.get(i), selected.levelNames());
        }
    }

    // Teszteli, hogy a difficultyLevels() a kiválasztott nehézséghez tartozó
    // Level objektumokat adja vissza, mindegyik a megfelelő difficulty-jal.

    @Test
    void difficultyLevelsMatchSelectedDifficulty() throws IOException {
        var levels = LevelLoader.loadLevels();
        PlayMenu menu = new MainMenu().openPlayMenu(levels);

        for (Difficulty difficulty : Difficulty.values()) {
            List<Level> difficultyLevels = menu.selectDifficulty(difficulty).difficultyLevels();

            assertEquals(Difficulty.LEVELS_PER_DIFFICULTY, difficultyLevels.size());
            assertTrue(difficultyLevels.stream()
                    .allMatch(level -> level.difficulty() == difficulty));
        }
    }

    // Teszteli, hogy a nehézségek váltása visszafordítható: EASY -> MEDIUM -> HARD -> EASY
    // sorrendben végigmenve mindig a helyes pályák jelennek meg.

    @Test
    void switchesBetweenDifficultiesAndBack() throws IOException {
        var levels = LevelLoader.loadLevels();
        PlayMenu menu = new MainMenu().openPlayMenu(levels);

        menu = menu.selectDifficulty(Difficulty.MEDIUM);
        assertEquals("Rakparti torlódás", menu.levelNames().getFirst());

        menu = menu.selectDifficulty(Difficulty.HARD);
        assertEquals(Difficulty.HARD, menu.selectedDifficulty());
        assertEquals("Szűk átjáró", menu.levelNames().getFirst());
        assertEquals("Végső torlódás", menu.levelNames().getLast());

        menu = menu.selectDifficulty(Difficulty.EASY);
        assertEquals(Difficulty.EASY, menu.selectedDifficulty());
        assertEquals("Nyitott garázs", menu.levelNames().getFirst());
        assertEquals("Utolsó manőver", menu.levelNames().getLast());
    }

    // Teszteli, hogy a selectDifficulty új PlayMenu példányt ad vissza,
    // és az eredeti menü kiválasztott nehézsége nem változik.

    @Test
    void selectDifficultyDoesNotMutateOriginalMenu() throws IOException {
        var levels = LevelLoader.loadLevels();
        PlayMenu menu = new MainMenu().openPlayMenu(levels);
        PlayMenu hardMenu = menu.selectDifficulty(Difficulty.HARD);

        assertEquals(Difficulty.EASY, menu.selectedDifficulty());
        assertEquals("Nyitott garázs", menu.levelNames().getFirst());
        assertEquals(Difficulty.HARD, hardMenu.selectedDifficulty());
    }
}
