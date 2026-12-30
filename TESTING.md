# Validation results — portfolio modernisation

All tests used a fresh isolated local instance. No hosting or GitHub action was triggered.

| Test | Result |
| --- | --- |
| Java 21 compiler, all application files | Pass |
| JavaScript syntax check | Pass |
| JUnit 5.11.4 (JUnit Platform 1.11.4 console runner) | 16/16 passed |
| Minimax exhaustive opponent-response test | 73 terminal trajectories as X; 569 as O, all unbeaten |
| HTTP integration | Pass (assets, health, two independent sessions, trust header, invalid requests, stale revisions, all difficulties and both marks, wins/draws/score/rematches/restart) |
| Original console workflow | Pass (names, non-integer and negative coordinates, winner, EOF) |
| Real Chromium browser | Pass (two-player game, win highlights, scoreboard, refresh, rematch/restart, draw, all difficulty controls, both marks, theme persistence, 390 px mobile layout, no uncaught page errors) |
| Executable release JAR | Pass, repeated HTTP, console and Chromium checks against the actual packaged JAR |
| Original source archive | All 5 original files preserved byte-for-byte |

JUnit tests explicitly branch over every possible move of the human opponent, with the AI selecting its deterministic minimax move at each AI turn. Terminal counts describe paths against this policy, not all possible tic-tac-toe games.

Test environment: OpenJDK 21.0.13.1; Chromium 131 via a local executable and Playwright; Python 3 standard-library HTTP tests. Screenshots were captured in the tested UI, not generated mock-ups.

The application was compiled with the available JDK compiler module and packaged with the JDK JAR tool. The runnable release includes no third-party runtime dependencies. Maven's dependency downloads were blocked by the execution environment's network/certificate configuration; direct compilation and the JUnit console runner were used instead. Maven configuration and GitHub Actions are supplied but the hosted workflow and Docker/Render deployment have not been exercised.
