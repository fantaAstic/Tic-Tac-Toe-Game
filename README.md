# Noughts & Crosses

A Java implementation of the classic two-player strategy game, originally written in September 2023 and modernised in 2026 into a responsive web application with a computer opponent.

The original object-oriented game engine remains at the centre of the application. The browser sends actions to a Java HTTP server; Java validates moves, calculates results and manages scores. No game rules are duplicated in JavaScript.

![Desktop game interface](docs/screenshots/desktop-light.png)

## Features

- Local two-player play and single-player play against the computer.
- Three AI difficulties: random legal moves, tactical heuristics, and minimax with alpha-beta pruning.
- Choose X or O against the computer and set player names.
- Live turn indicator, winning-line highlights, draw detection and a running match scoreboard.
- Rematches preserve the scoreboard; restarting an unfinished round clears the board without affecting the scoreboard. Starting a new match resets scores.
- Light/dark themes, keyboard-accessible controls, responsive mobile and desktop layouts.
- Original console mode, with named players, safer input handling and rematches.
- Automated JUnit, HTTP/console and browser regression tests; GitHub Actions CI.
- Optional Docker/Render configuration for a single-service web demo.

## Local setup

### Prerequisites

- **Java Development Kit (JDK) 21** — not just the Java Runtime Environment.
- **Apache Maven 3.9+** for the standard build. Maven downloads test and build dependencies on the first run.
- A modern browser. Node.js, npm, Python and a database are **not required to run the app**. Python/Playwright are optional for integration and browser tests.

Check your installation:

```bash
java -version
javac -version
mvn -version
```

Extract the project ZIP and open a terminal in the directory containing pom.xml.

### Quick start (bundled, tested release)

If you already have Java 21, use the included runnable JAR without installing Maven or compiling anything:

```bash
java -jar release/noughts-and-crosses-2.0.0.jar
```

Open **http://127.0.0.1:8080**. For the console version of the bundled release, run `java -cp release/noughts-and-crosses-2.0.0.jar game.NaughtsAndCrosses`. The release folder is ignored by Git; keep the source files in your repository and generate fresh artifacts from the build.

### 1. Build and run the web app from source

```bash
mvn clean verify
java -jar target/noughts-and-crosses-2.0.0.jar
```

Open **http://127.0.0.1:8080** in a web browser. The default server listens on loopback only. Click a square to play immediately, or use Game setup to choose names, mode, difficulty and your mark. Use **Start new match** to apply setup changes.

Stop the server with Ctrl+C. If port 8080 is occupied, set a different port before launching:

```bash
PORT=8081 java -jar target/noughts-and-crosses-2.0.0.jar
```

Windows PowerShell: `$env:PORT="8081"; java -jar target/noughts-and-crosses-2.0.0.jar`.

### 2. Original console mode

After the same Maven build, run:

```bash
java -cp target/noughts-and-crosses-2.0.0.jar game.NaughtsAndCrosses
```

Enter names (or press Enter for the defaults), then enter row and column coordinates from 0 to 2. The console mode remains a local two-player game, preserving the original main loop. Computer opponents are available through the web interface. Invalid input is re-prompted and EOF exits cleanly.

### 3. Run with just a JDK (no Maven)

This builds the application without external dependencies or JUnit. It is useful offline or when Maven is not installed.

macOS/Linux:

```bash
mkdir -p out
javac --release 21 -d out src/main/java/game/*.java
cp -R src/main/resources/. out/
java -cp out game.WebServer
```

Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac --release 21 -d out (Get-ChildItem src/main/java/game/*.java).FullName
Copy-Item -Recurse -Force src/main/resources/* out/
java -cp out game.WebServer
```

For console mode, use `java -cp out game.NaughtsAndCrosses`.

## Architecture

```mermaid
flowchart TD
    W["Browser UI · HTML/CSS/JavaScript"] --> H["WebServer · JDK HttpServer"]
    C["Original console entry point"] --> M["Match · rounds and score"]
    H --> M
    M --> B["Board · original 3×3 Player array"]
    M --> AI["ComputerPlayer · search strategies"]
    AI --> B
    B --> P["Player / NamedPlayer"]
```

The lightweight Java HTTP server serves static resources and API endpoints on the same origin. The browser renders the returned state; it does not determine winners, choose AI moves or update scores independently.

Each browser gets a separate in-memory match via a random, HTTP-only, SameSite=Strict cookie. Revisions reject stale concurrent actions. There are no user accounts; use fictional names for a public demo. The board and score survive refreshes in the same browser session while the server remains running. The theme preference uses local storage. Match state expires after one hour of inactivity, can be evicted when the bounded session map reaches 1,000 entries, and resets on a server restart. This is intentionally a lightweight portfolio game, not online multiplayer between devices.

### Original code and modernisation

The exact five files from the original uploaded repository are preserved in [original/](original/) for comparison. Only the modern code under src/main/java/game/ is compiled. The historical entry point's spelling, NaughtsAndCrosses, is intentionally retained.

| Original class | Retained | Extended / refactored |
| --- | --- | --- |
| Board | Player[3][3], move counter, modulo-two turns, identity-based winner checks for rows/columns/diagonals, null-square full-board scan | Lower/upper bounds, occupied-square, invalid player, wrong turn and post-game checks; explicit move result, winning line coordinates, isolated copy |
| Player | Mark abstraction | Immutable X/O mark; name accessor |
| NamedPlayer | Inheritance from Player | Validated names, used in real gameplay |
| NaughtsAndCrosses | Console game loop and row/column gameplay | One scanner, iterative validation, names, rematches; display moved out of Board |

New classes are Match (game mode, score and round lifecycle), ComputerPlayer (opponent strategies), and WebServer (HTTP and presentation boundary).

## Computer opponent

| Difficulty | Algorithm |
| --- | --- |
| Easy | Uniform random selection from legal moves |
| Medium | Immediate winning move, avoid allowing an immediate opponent win when possible, prefer centre then corners |
| Hard | Full-depth minimax with alpha-beta pruning |

### Minimax

For each legal computer move, the algorithm copies the original Board and plays the move using the same validation logic as human players. It recursively evaluates subsequent alternating turns until a win, loss or draw. It maximises the computer's score and assumes the opponent minimises it.

- Win: 10 − depth
- Loss: depth − 10
- Draw: 0

Depth scoring prefers faster wins and delays unavoidable losses. Alpha-beta pruning discards branches that cannot improve the current decision without changing the minimax result. The search is deterministic for equal-scoring moves (first in row-major order). For branching factor b and maximum search depth d, the usual worst-case time complexity is O(b^d); pruning often reduces explored nodes. The recursion has at most nine remaining moves in this game, and each simulation copies a fixed-size board. No machine-learning model is trained.

Exhaustive opponent-response tests verify that hard mode cannot lose when playing either mark. With optimal opposition a draw is possible; hard mode does not guarantee a win.

![Computer mode in dark theme](docs/screenshots/desktop-dark.png)

## Project structure

```text
.
├── original/                       # Unmodified original Java project
├── src/main/java/game/
│   ├── Board.java                  # Core original game logic, refactored
│   ├── Player.java
│   ├── NamedPlayer.java
│   ├── NaughtsAndCrosses.java       # Console entry point
│   ├── Match.java
│   ├── ComputerPlayer.java
│   └── WebServer.java
├── src/main/resources/web/         # Browser UI and favicon
├── src/test/java/game/             # JUnit 5 tests
├── tests/                          # HTTP, console and Playwright checks
├── docs/screenshots/               # Screenshots from real local gameplay
├── .github/workflows/ci.yml
├── release/                        # Runnable JAR (ZIP only; ignored by Git)
├── Dockerfile
├── render.yaml
└── pom.xml
```

## Testing and quality

Run the engine tests:

```bash
mvn test
```

Run the HTTP API and console integration tests (Python 3 standard library) after building:

```bash
mvn package
python3 tests/integration.py target/noughts-and-crosses-2.0.0.jar
```

Run real browser tests using an isolated local Java server:

```bash
python3 -m venv .venv
source .venv/bin/activate
python -m pip install playwright
python -m playwright install chromium
python tests/browser.py target/noughts-and-crosses-2.0.0.jar
```

On Windows PowerShell activate the environment with `.venv\Scripts\Activate.ps1`. If Chromium system dependencies are missing on Linux, use `python -m playwright install --with-deps chromium` where you have installation permission.

The tests can also target out (the JDK-only build directory) instead of a JAR. Optional --screenshots docs/screenshots on the browser test captures actual screenshots; optional --browser /path/to/chromium uses an existing browser.

Covered: all eight winning lines, X/O wins, draw, negative/out-of-range coordinates, occupied positions, null/unknown players, out-of-turn moves, finished games, copied board isolation, name/mark validation, all difficulty levels, every legal opponent reply to minimax, score/rematch/restart, browser session isolation, bad API requests and stale revisions, console invalid input and EOF, live interaction, score persistence on refresh, themes and responsive layout.

See [TESTING.md](TESTING.md) for the actual validation results and any environment limitations. CI is configured to run the Maven build and all three test layers on Java 21. No external game API or credentials are needed.

## Optional hosting

A single Java service is sufficient: there is no separate frontend build, authentication system, database or cross-origin API requirement. The included Dockerfile is a multi-stage Maven build and unprivileged Java runtime. Locally, with Docker installed:

```bash
docker build -t noughts-and-crosses .
docker run --rm -p 8080:8080 noughts-and-crosses
```

The included render.yaml configures a free-plan Docker Blueprint for an optional Render deployment, with /health as the health-check endpoint. Review the hosting settings and costs before creating any resource. No deployment, cloud account or paid hosting is required to use the app locally. No hosting has been created in preparing this project.

| Environment variable | Default | Purpose |
| --- | --- | --- |
| HOST | 127.0.0.1 (Docker: 0.0.0.0) | Interface to bind |
| PORT | 8080 | Listening port |
| SECURE_COOKIE | false (Render Blueprint: true) | Mark session cookie Secure when behind HTTPS |

The backend uses same-origin requests, bounded request bodies, a strict cookie, output escaping, a Content Security Policy, and in-memory session limits. It is not a security-audited production service. Docker and actual cloud hosting must be validated separately.

## Author

**Fanta Kebe** — original Java project (2023), portfolio modernisation (2026).
