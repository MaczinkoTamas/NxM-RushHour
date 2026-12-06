# NxM-RushHour
Második beadandó 2026. 12. 08. 

Ebben a beadandóban a Nyíregyházi Egyetem Programozási Technológiák [BPI1116] című kurzus záró projektje készült el.

-A játék menete: Az NxM-RushHour egy logikai játék, amelyben célunk egy már meghatározott autóval (jelen esetben a miénk R betűvel jelölve) a kijárathoz eljutni, akadályokat és más járműveket kikerülve.

-Nehézségi szintek: A játék tartalmaz 3 nehézségi szintet [Könnyű, Közepes, Nehéz] 6-6 egyéni pályával, amelyekhez más-más pályadesign és név tartozik. Nehézségi szintenként változik a térkép mérete és az elhelyezett autók és akadályok száma is. Továbbá egyre nehezebb és elgondolkodtatóbb logikával szembesülnek a játékosok, minél több pályát teljesítenek. Egy nehézségi szint kizárólag akkor számítható kijátszottnak, ha mind a hat pályát sikerül teljesíteni előtte.

-Játékmódok: A játék tartalmaz egyszemélyes és kétszemélyes játékmódot. Az egyszemélyes játékhoz a gép bekéri a játékos nevét, majd AI botokkal kell versenyezni a kijáratig. A kétszemélyes játékhoz megkérheted a melletted lévő partneredet is egy körre.

-Mentés/betöltési séma: A játék mentési lehetőséget garantál a játékosok számára menetközben is.

Release notes: 

v1.0 (2026. 11. 07.) Released

v1.1 (2026. 11. 10.) More complex logic

v1.2 (2026. 11. 22.) Clean code, Hygiene

v1.3 (2026. 11. 28.) Board border and coordinate alignment

v1.4 (2026. 11. 30.) Updated Maven dependencies and build plugins; moved game rules, level parsing, and console UI into their respective packages; centralized vehicle cell handling; removed unused menu code; fixed the board-coordinate output test; removed generated build output from version control; switched to SLF4J with file-based Logback logging; made left and right exits symmetric and prevented undo after a win.

main branch (2026. 12. 06) Splitted complex methods into smaller simpler ones (ConsoleGame.run/processTurn, GameCommandHandler.handle delegates to moveVehicle/undoMoves/saveGame); enforced via Checkstyle MethodLength (≤80) and FileLength (≤400) rules. Added CommandHandler and PlayerWinRepository interfaces for flexibility. Added a welcome message in Hungarian (Üdvözöljük a NxM-RushHour játékban!). Added Hungarian command aliases (mozgat, visszavon, mentés, segítség, kilépés, következő) alongside the English ones. Fixed the table display timing: the board is now rendered after each move is applied, so the effect of the last move appears immediately. Fixed the last Checkstyle violation (missing trailing newline in CommandHandler.java); the build now passes with 0 violations and 90 tests green.
Known gaps: MainMenu labels and help/usage strings still lead with English text; GameSession remains a large class with dense move/moveSteps methods.

main branch (2026. 12. 06, continued) Hungarian-first UI: the main menu now shows Főmenü / Játék / Mentés betöltése / Beállítások / Ranglista / Kilépés, and the help, prompts and status hints document the Hungarian commands (mozgat, visszavon, mentés, következő, kilépés, segítség); the English aliases still work. Fixed a real bug in the mentés command: the save name was cut with the fixed length of "save", which corrupted names typed via the Hungarian alias — the name is now taken after the first whitespace regardless of the alias. Split GameSession.move() by extracting the exit-coordinate handling into moveTowardOwnExit(), and moved the save-restore logic into the new SaveRestorer class. Introduced the AiPlayer interface (with AiMove promoted to a top-level record) so GameTurnManager and LevelRunner depend on the contract, not on RandomAiPlayer. Extracted the gameplay loop from ConsoleGame into the new LevelRunner class (ConsoleGame is now ~320 lines), and GameSession's movement validation lives in the new MoveRules class. The board is now rendered once before the first prompt, so players always see the current state when typing a command. Build: mvn clean install → BUILD SUCCESS, 165 tests green, 0 Checkstyle violations.
