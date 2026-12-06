package nye.progtech.persistence.ranking;

import nye.progtech.model.ranking.PlayerWins;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

//A JdbcPlayerWinRepository egységtesztjei.

 // A repó a beágyazott H2 adatbázison tárolja a játékosgyőzelmeket.
 // A player_key a kis- és nagybetűktől független azonosító, a rangsor
 // a wins csökkenő, a név szerinti növekvő sorrendben jelenik meg.

class JdbcPlayerWinRepositoryTest {

    @TempDir
    Path temporaryDirectory;

    private JdbcPlayerWinRepository repository() {
        return new JdbcPlayerWinRepository(temporaryDirectory.resolve("players"));
    }

    // Az első recordWin beszúr egy sort, a következő ugyanahhoz a névhez
    // (kis- és nagybetőtől függetlenül) növeli a számlálót.

    @Test
    void recordsAndAccumulatesWinsPerPlayer() throws SQLException {
        JdbcPlayerWinRepository repository = repository();

        repository.recordWin("Anna");
        repository.recordWin("anna");
        repository.recordWin("Béla");

        List<PlayerWins> ranking = repository.ranking();

        // "Anna" és "anna" ugyanaz a játékos: egy sor, 2 győzelem.
        assertEquals(2, ranking.size());
        PlayerWins first = ranking.get(0);
        assertEquals(2, first.wins());
        assertTrue(List.of("Anna", "anna").contains(first.playerName()));
        assertEquals("Béla", ranking.get(1).playerName());
        assertEquals(1, ranking.get(1).wins());
    }

    // A rangsor a győzelmek csökkenő sorrendjében van; egyenlő wins esetén
    // a játékosnév szerinti növekvő sorrend a döntő. (ASCII neveket
    // használunk, hogy a rendezés ne függjön az adatbázis kollációjától.)

    @Test
    void ranksByWinsDescendingThenNameAscending() throws SQLException {
        JdbcPlayerWinRepository repository = repository();

        repository.recordWin("Cili");
        repository.recordWin("Adam");
        repository.recordWin("Bence");
        repository.recordWin("Adam");
        repository.recordWin("Cili");

        List<PlayerWins> ranking = repository.ranking();

        assertEquals(List.of("Adam", "Cili", "Bence"),
                ranking.stream().map(PlayerWins::playerName).toList());
        assertEquals(List.of(2, 2, 1),
                ranking.stream().map(PlayerWins::wins).toList());
    }

    // Az üres név, a csak szóközből álló név és a 255 karakternél hosszabb
    // név elutasításra kerül, adatbázis-hozzáférés nélkül.

    @Test
    void rejectsInvalidPlayerNames() {
        JdbcPlayerWinRepository repository = repository();

        assertThrows(IllegalArgumentException.class, () -> repository.recordWin(null));
        assertThrows(IllegalArgumentException.class, () -> repository.recordWin(""));
        assertThrows(IllegalArgumentException.class, () -> repository.recordWin("   "));
        assertThrows(IllegalArgumentException.class,
                () -> repository.recordWin("x".repeat(256)));
    }

    // A név körüli szóközöket levágja a tárolás előtt, így a " Anna " és
    // az "Anna" ugyanahhoz a sorhoz tartozik.

    @Test
    void trimsPlayerNameBeforeStoring() throws SQLException {
        JdbcPlayerWinRepository repository = repository();

        repository.recordWin("  Anna  ");

        PlayerWins entry = repository.ranking().getFirst();
        assertEquals("Anna", entry.playerName());
        assertEquals(1, entry.wins());
    }

    // A frissen létrehozott adatbázis üres rangsorral indul.

    @Test
    void returnsEmptyRankingOnFreshDatabase() throws SQLException {
        assertTrue(repository().ranking().isEmpty());
    }

    // Az adatok a repó új példányán keresztül is megmaradnak: a fájl
    // alapú H2 adatbázis perzisztens.

    @Test
    void persistsWinsAcrossRepositoryInstances() throws SQLException {
        repository().recordWin("Teca");
        repository().recordWin("Teca");

        JdbcPlayerWinRepository reopened = repository();
        List<PlayerWins> ranking = reopened.ranking();

        assertEquals(1, ranking.size());
        assertEquals("Teca", ranking.getFirst().playerName());
        assertEquals(2, ranking.getFirst().wins());
    }

    // A null adatbázisútvonal NullPointerException-t vált ki.

    @Test
    void rejectsNullDatabaseFile() {
        assertThrows(NullPointerException.class,
                () -> new JdbcPlayerWinRepository(null));
    }
}
