package nye.progtech.model.highscore;

import nye.progtech.model.mainmenu.settings.Difficulty;
import nye.progtech.model.map.Level;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
// Pontszámok kiosztása (szintenként 1000/ lépésenként 10)
// Nehézségi kategóriákonként nyomon követi a szintteljesítést és a pontokat.
// Hat különböző pálya teljesítése után lezárja a kategóriát és kiszámítja az összpontszámot.
public final class DifficultyProgress {
    // Egy teljesített pálya maximális alappontja.
    private static final int POINTS_PER_LEVEL = 1_000;
    // Egy felhasznált lépésért ennyi pontot von le a maximumból.
    private static final int POINTS_PER_MOVE = 10;

    // Nehézségenként tárolja az elért legjobb pontszámokat.
    // Kulcs: nehézségi szint, érték: pályaazonosító -> legjobb pontszám ezen a pályán.
    private final Map<Difficulty, Map<Integer, Integer>> completedLevels =
            new EnumMap<>(Difficulty.class);

    /**
     * Egy szint teljesítését rögzíti.
     *
     * @param level a teljesített pálya
     * @param steps a teljesítéshez felhasznált lépésszám
     * @return Optional.of(CompletedRun), ha a kategória lezárult (6 különböző pálya),
     *         Optional.empty() egyébként
     */
    public Optional<CompletedRun> complete(Level level, int steps) {
        Objects.requireNonNull(level, "level");
        if (steps < 0) {
            throw new IllegalArgumentException("A lépésszám nem lehet negatív.");
        }

        // Létrehozza vagy lekéri az adott nehézségi szint ponthasználati táblázatát.
        Map<Integer, Integer> levelScores = completedLevels.computeIfAbsent(
                level.difficulty(), ignored -> new HashMap<>());
        int score = scoreForSteps(steps);
        Integer previousScore = levelScores.get(level.id());

        // Ismételt teljesítésnél csak a jobb eredményt tartja meg.
        if (previousScore == null || score > previousScore) {
            levelScores.put(level.id(), score);
        }

        // Ha még nem teljesítette összes 6 különböző pályát, a kategória nem zárul le.
        if (levelScores.size() < Difficulty.LEVELS_PER_DIFFICULTY) {
            return Optional.empty();
        }

        // Összesíti a kategóriában elért pontokat és lezárja a kategóriát.
        int totalScore = 0;
        for (int levelScore : levelScores.values()) {
            totalScore += levelScore;
        }
        completedLevels.remove(level.difficulty());
        return Optional.of(new CompletedRun(level.difficulty(), totalScore));
    }

    /**
     * Visszaadja, hogy hány különböző pályát teljesített a játékos a megadott nehézségi szinten.
     *
     * @param difficulty a nehézségi szint
     * @return teljesített különböző pályák száma
     */
    public int completedCount(Difficulty difficulty) {
        return completedLevels.getOrDefault(difficulty, Map.of()).size();
    }

    /**
     * Kiszámítja a pontszámot a felhasznált lépések számának alapján.
     * Ha a lépésszám eléri vagy meghaladja a határt, akkor 0 pont jár.
     *
     * @param steps a felhasznált lépésszám
     * @return a lekért pontszám (legalább 0)
     */
    private int scoreForSteps(int steps) {
        if (steps >= POINTS_PER_LEVEL / POINTS_PER_MOVE) {
            return 0;
        }
        return Math.max(0, POINTS_PER_LEVEL - steps * POINTS_PER_MOVE);
    }

    /**
     * Egy lezárt kategória teljesítési adatait tárolja.
     *
     * @param difficulty a lezárt nehézségi szint
     * @param score a kategóriában elért összpontszám
     */
    public record CompletedRun(Difficulty difficulty, int score) {
    }
}
