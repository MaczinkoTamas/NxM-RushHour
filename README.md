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


