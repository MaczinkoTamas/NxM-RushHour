package nye.progtech.persistence.ranking;

import nye.progtech.model.ranking.PlayerWins;

import java.sql.SQLException;
import java.util.List;

// A játékosgyőzelmek tárolásának absztrakciója. A PlayerRankingConsole
// és a ConsoleGame ezen a típuson keresztül éri el a rangsort, így a
// perzisztencia implementációja (pl. JdbcPlayerWinRepository) cserélhető.

public interface PlayerWinRepository {

    // Rögzíti a játékos győzelmét: beszúr egy új sort, vagy növeli a meglévő
    // számlálót. A névillesztés a repó implementációjától függ (a JDBC verzió
    // kis- és nagybető-független).
    void recordWin(String playerName) throws SQLException;

    // A játékosokat győzelmek szerint rendezve adja vissza; az élő lista
    // nem módosítható.
    List<PlayerWins> ranking() throws SQLException;
}
