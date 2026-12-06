package nye.progtech.model.highscore;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.map.Level;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

//Nehézségi kategóriánként nyomon követi a játékos által teljesített pályákat és az ezekért járó pontszámokat.
public final class DifficultyProgress {

    // Egy teljesített pálya maximális alappontja.
    private static final int POINTS_PER_LEVEL = 1_000;

    // Egy felhasznált lépésenként ennyi pontot von le az alappontból.
    private static final int POINTS_PER_MOVE = 10;

    //Nehézségenként tárolja az elért legjobb pontszámokat.

    private final Map<Difficulty, Map<Integer, Integer>> completedLevels =
            new EnumMap<>(Difficulty.class);

    //Egy pálya teljesítését rögzíti a megfelelő nehézségi kategóriában.

    public Optional<CompletedRun> complete(Level level, int steps) {
        Objects.requireNonNull(level, "level");
        if (steps < 0) {
            throw new IllegalArgumentException("A lépésszám nem lehet negatív.");
        }

        // Lekéri az adott nehézségi szint ponthasználati táblázatát;
        // ha ez az első teljesítés ezen a nehézségen, létrehozza.
        Map<Integer, Integer> levelScores = completedLevels.computeIfAbsent(
                level.difficulty(), ignored -> new HashMap<>());
        int score = scoreForSteps(steps);
        Integer previousScore = levelScores.get(level.id());

        // Ismételt teljesítésnél csak a jobb eredményt tartja meg.
        if (previousScore == null || score > previousScore) {
            levelScores.put(level.id(), score);
        }

        // Ha még nem teljesítette a 6 különböző pályát, nem zár le.
        if (levelScores.size() < Difficulty.LEVELS_PER_DIFFICULTY) {
            return Optional.empty();
        }

        // Összesíti a kategóriában elért legjobb pontszámokat.
        int totalScore = 0;
        for (int levelScore : levelScores.values()) {
            totalScore += levelScore;
        }
        // Eltávolítja a kategória állapotát — újrajátszható lesz.
        completedLevels.remove(level.difficulty());
        return Optional.of(new CompletedRun(level.difficulty(), totalScore));
    }

    //Visszaadja, hány különböző pályát teljesített eddig a játékos a megadott nehézségi szinten.

    public int completedCount(Difficulty difficulty) {
        return completedLevels.getOrDefault(difficulty, Map.of()).size();
    }

    //Kiszámítja egy pálya pontszámát a lépések száma alapján.

    private int scoreForSteps(int steps) {
        return Math.max(0, POINTS_PER_LEVEL - steps * POINTS_PER_MOVE);
    }

    //Egy lezárt nehézségi kategória teljesítési eredményét tároló immutable értékobjektum.

    public record CompletedRun(Difficulty difficulty, int score) {
    }
}
