package nye.progtech.model.ranking;

// Egy játékos győzelmi statisztikáját tároló immutable értékobjektum.
// A JdbcPlayerWinRepository a rangsor-lekérdezésből, a PlayerRankingConsole
// a megjelenítéshez kapja.

public record PlayerWins(
        // A játékos neve; nem lehet üres vagy csak szóköz.
        String playerName,
        // A győzelmek száma; nem lehet negatív.
        int wins
) {
    // Validálja, hogy a név nem üres és a győzelmek száma nem negatív.
    public PlayerWins {
        if (playerName == null || playerName.isBlank()) {
            throw new IllegalArgumentException("Player name must not be blank");
        }
        if (wins < 0) {
            throw new IllegalArgumentException("Wins must not be negative");
        }
    }
}
