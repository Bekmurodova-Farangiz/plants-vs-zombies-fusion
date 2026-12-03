# Plants vs Zombies Fusion

[![CI](https://github.com/Bekmurodova-Farangiz/plants-vs-zombies-fusion/actions/workflows/ci.yml/badge.svg)](https://github.com/Bekmurodova-Farangiz/plants-vs-zombies-fusion/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/Bekmurodova-Farangiz/plants-vs-zombies-fusion)](https://github.com/Bekmurodova-Farangiz/plants-vs-zombies-fusion/releases/latest)

A JavaFX tower-defense game inspired by the classic Plants vs Zombies, developed using Object-Oriented Programming principles.

## Overview

This project was created as a university Object-Oriented Programming project.  
It demonstrates software engineering concepts through a fully interactive real-time strategy game with custom mechanics, multiple enemy types, resource systems, and scalable architecture.

## Technologies Used

- Java
- JavaFX
- Object-Oriented Programming (OOP)
- Maven (build automation)
- JUnit 5 (unit tests) + JaCoCo (test coverage)
- GitHub Actions (continuous integration and release pipeline)
- jpackage (stand-alone apps for Windows, macOS and Linux)
- Git / GitHub

## Main Features

- Real-time gameplay driven by one fixed-step game loop (a 50 ms tick)
- Multiple plant classes with unique abilities
- Multiple zombie enemy types
- Day Mode and Night Mode
- Easy / Medium / Hard difficulty settings
- Fusion mechanic for upgraded plants
- Parasite Zombie special behavior
- Cage trap mechanic
- Resource system (Sun + Water)
- Win / Lose screens
- Settings menu
- "Choose your plants" screen before every level (up to 10 plants; the choice is remembered)
- Campaign: 10 levels (Day 1-5, Night 1-5) unlocked one by one, loaded from text files in `src/main/resources/assets/levels`
- Save / load of progress, best scores, coins, upgrades and settings (`~/.plantz-vs-zombiie-fusion/progress.properties`)
- Background autosave thread
- Coins and a shop with two tabs: upgrades (Sharp Peas, Cheap Sunflowers, Strong Cage, Morning Sun, Deep Freeze)
- Mini games bought with coins in the shop, played from the "Mini Games" menu: Whack-a-Zombie, Sun Catcher
- New plant: Ice Plant (slows zombies, with its own shooting animation), plus a Shovel to dig up plants
- New zombies: Jumper Zombie (jumps over the first plant) and Healer Zombie (heals nearby zombies)
- Sound effects (Kenney.nl, CC0) with a volume setting and a mute switch
- Almanac page describing every plant and zombie

## OOP Concepts Demonstrated

- Encapsulation
- Inheritance
- Polymorphism
- Abstraction
- Composition
- Modularity
- Reuse
- Subtyping
- Interfaces + abstract classes (`Purchasable`, `Upgrade`, `AbstractUpgrade`, `MiniGame`)
- Template Method pattern (`MiniGame.launch`)
- Own generic class with a bounded type parameter (`Registry<K extends Enum<K>, T>`)
- Observer pattern (`GameEventListener`: score, sound and campaign listen to `GameBoard`)
- Custom checked exception (`InvalidLevelFileException`)
- File I/O with try-with-resources (`LevelLoader`, `SaveManager`)
- Threads (`AutoSaver` + `Platform.runLater`, sound worker thread)
- Unit tests with JUnit 5 (`src/test/java`, run with `mvn test`)

## Project Architecture

- GameApp – composition root: creates the services, pages and controllers, wires the menu buttons
- MatchController – runs one match: creates the board, start / restart / pause / resume, rewards, HUD refresh
- GameWindow / ScreenNavigator / GameScreenBuilder – the scaled window, switching screens, building the battle screen
- GameBoard – facade of a match (model); delegates to SpawnController, CombatSystem, PlacementService, AbilityManager, CollectibleSystem
- GameLoop + BoardRenderer + sprites – drive the match every 50 ms and draw it (view)
- GameBoardView – the clickable grid with the graves
- Plant / Zombie – parent classes for all plants and zombies (model only, no JavaFX)
- PlantFactory / ZombieFactory – use the generic `Registry`
- LevelLoader / LevelCatalog – read and order the campaign levels
- SaveManager / GameProgress / AutoSaver – saved progress and autosave
- Shop / Upgrade – coins and upgrades
- SoundManager – sound effects (listener of the board)

## Screenshots

### Main Menu
<img src="https://raw.githubusercontent.com/Bekmurodova-Farangiz/plants-vs-zombies-fusion/main/screenshots/menu-page.jpg" width="800">

### Gameplay
<img src="https://raw.githubusercontent.com/Bekmurodova-Farangiz/plants-vs-zombies-fusion/main/screenshots/day-mode.jpg" width="800">

### Night Mode
<img src="https://raw.githubusercontent.com/Bekmurodova-Farangiz/plants-vs-zombies-fusion/main/screenshots/night-mode.jpg" width="800">

### Difficulty Settings
<img src="https://raw.githubusercontent.com/Bekmurodova-Farangiz/plants-vs-zombies-fusion/main/screenshots/difficulty-page.jpg" width="800">

### Victory Screen
<img src="https://raw.githubusercontent.com/Bekmurodova-Farangiz/plants-vs-zombies-fusion/main/screenshots/victory.jpg" width="800">

## Download and Play

No Java or Maven needed: open the
[latest release](https://github.com/Bekmurodova-Farangiz/plants-vs-zombies-fusion/releases/latest)
and download the file for your computer.

| Computer | File | How to start |
|---|---|---|
| Windows | `PlantzVsZombiieFusion-<version>-windows-x64.zip` | unzip, open the folder, double-click `PlantzVsZombiieFusion.exe` |
| Mac with Apple chip (M1 or newer) | `PlantzVsZombiieFusion-<version>-macos-arm64.zip` | unzip, move `PlantzVsZombiieFusion.app` to Applications, open it (see the note below) |
| Linux | `PlantzVsZombiieFusion-<version>-linux-x64.tar.gz` | `tar -xzf` it, then run `PlantzVsZombiieFusion/bin/PlantzVsZombiieFusion` |

The apps are not signed with a paid Apple or Microsoft certificate, so the first start shows a warning:

- **macOS:** if it says the app "cannot be opened" or "is damaged", run this once in Terminal:
  `xattr -dr com.apple.quarantine /Applications/PlantzVsZombiieFusion.app`
  (or allow it in System Settings → Privacy & Security → "Open Anyway").
- **Windows:** in the SmartScreen window click "More info" → "Run anyway".

Your progress is saved in `~/.plantz-vs-zombiie-fusion/` in your home folder,
so it is kept when you install a newer version.

## How to Run from the Source Code

Requirements: **JDK 21** and **Maven** (on macOS: `brew install maven`).
Maven downloads JavaFX and JUnit by itself, so no JavaFX SDK is needed.

```sh
mvn javafx:run    # start the game
mvn test          # run all unit tests
mvn verify        # full build + tests (the same check the CI runs)
mvn package       # also builds target/plantz-vs-zombiie-fusion-<version>-all.jar
java -jar target/plantz-vs-zombiie-fusion-1.0.0-all.jar   # start the game without Maven
```

The `-all` jar contains JavaFX for the operating system it was built on.

### Project layout (standard Maven layout)

```
pom.xml                         build configuration and dependencies
src/main/java/pvz/              game source code, one package per responsibility (see below)
src/main/resources/assets/      images, sounds and level files
src/test/java/pvz/              JUnit 5 tests (same packages as the classes they test)
.github/workflows/ci.yml        continuous integration pipeline
.github/workflows/release.yml   release pipeline (builds the downloads)
CHANGELOG.md                    what changed in every version
docs/                           software engineering documents (requirements, design, UML diagrams)
```

### Packages

| Package | Responsibility |
|---|---|
| `pvz` | `Main` (entry point), `GameApp` (composition root, menu wiring), `MatchController` (one match) |
| `pvz.model.entity` | shared interfaces (`Movable`, `Damageable`, `Attackable`, `ResourceProducer`), bullets, suns, water drops |
| `pvz.model.plant` | `Plant` hierarchy, `PlantType`, `PlantFactory` |
| `pvz.model.zombie` | `Zombie` hierarchy, `ZombieType`, `ZombieFactory` |
| `pvz.model.game` | `GameBoard` (facade) and its helpers: waves, combat, placement, abilities, suns & water, collisions, difficulty, game events |
| `pvz.level` | levels, level catalog, level-file loader |
| `pvz.shop` | shop, `Purchasable`, upgrades, match modifiers |
| `pvz.persistence` | `GameProgress`, `SaveManager`, `AutoSaver` |
| `pvz.audio` | sound effects |
| `pvz.minigame` | `MiniGame` (abstract) and the mini games |
| `pvz.ui` | JavaFX pages, HUD, `GameWindow`, `ScreenNavigator`, `GameScreenBuilder`, board grid, `GameLoop` |
| `pvz.ui.board` | the match picture: `BoardRenderer` + one sprite per plant / zombie / pea / sun / water drop |
| `pvz.util` | generic `Registry`, image loading, logging, polymorphism helpers |

The concrete plants, zombies and upgrades are **package-private**: other packages
only use the abstractions (`Plant`, `Zombie`, `Upgrade`) and the factories / shop.

**Model / view (MVC):** the `pvz.model` packages contain only data and game rules and
use no JavaFX. `GameBoard.update(seconds)` moves a match forward; the UI's `GameLoop`
calls it every 50 ms and then `BoardRenderer` draws the result. Because the model has
no JavaFX, it can be tested without opening a window.

## Continuous Integration

Every push and pull request starts the GitHub Actions workflow in
`.github/workflows/ci.yml`. It checks out the code on a fresh Ubuntu machine,
installs JDK 21, and runs `mvn -B verify` (compile + all JUnit tests).
The badge at the top of this page shows the result of the latest run, and the
test reports are kept as a downloadable artifact of every run.

## Releases and Deployment

Versions follow [Semantic Versioning](https://semver.org/): MAJOR.MINOR.PATCH
(PATCH = bug fixes, MINOR = new features, MAJOR = incompatible changes, for example a
save file the old version cannot read). Every version is described in
[CHANGELOG.md](CHANGELOG.md).

**How a release is made**

1. On a branch: set the new `<version>` in `pom.xml` and add its section to `CHANGELOG.md`.
2. Pull request → review by the other team member → merge into `main` (CI must be green).
3. Tag the merged commit and push the tag:
   ```sh
   git switch main && git pull
   git tag -a v1.0.0 -m "Plantz Vs Zombiie Fusion 1.0.0"
   git push origin v1.0.0
   ```
4. The tag starts `.github/workflows/release.yml`. It checks that the tag matches
   `pom.xml`, then on three machines (Windows, macOS, Linux) runs all tests, builds the
   `-all` jar, and turns it into a stand-alone app with `jpackage` (only the Java
   modules the game needs, found with `jdeps`). The last job publishes the GitHub
   Release with the three downloads and the notes from `CHANGELOG.md`.

**Deployment**: where each part runs.

```mermaid
flowchart LR
    subgraph DEV["Developer Mac (Farangiz / Durbek)"]
        SRC["source code<br/>+ Maven + JDK 21"]
    end
    subgraph GH["GitHub"]
        REPO["repository<br/>(main, branches, tags)"]
        subgraph ACT["GitHub Actions runners"]
            CI["ci.yml<br/>ubuntu: mvn verify"]
            REL["release.yml<br/>windows / macos / ubuntu:<br/>mvn verify + jpackage"]
        end
        RELEASE["GitHub Release<br/>3 downloads"]
    end
    subgraph PLAYER["Player's computer"]
        APP["PlantzVsZombiieFusion app<br/>(game.jar + Java runtime + JavaFX)"]
        SAVE[("~/.plantz-vs-zombiie-fusion/<br/>progress.properties")]
    end
    SRC -- "git push / pull request" --> REPO
    REPO -- "every push" --> CI
    REPO -- "tag v*" --> REL
    REL -- "publishes" --> RELEASE
    RELEASE -- "download" --> APP
    APP -- "load / autosave" --> SAVE
```

## Tests

`mvn test` runs **77 JUnit 5 tests**. Because the game model has no JavaFX, the tests
drive a real match by hand with `board.update(seconds)` (no window, no waiting):

| Test class | What it checks |
|---|---|
| `PlacementTest` | cost and cooldown, occupied cells, graves, seed choice, fusion, shovel, events |
| `CombatTest` | shooting only with a zombie in the lane, pea damage, eating, blocking, parasite, ice slow, bomb 3x3, losing, Jumper, Healer, Summon Captain |
| `WaveAndMatchTest` | 12 s preparation, spawn timetable, wave breaks, winning, pause, difficulty |
| `AbilityTest` | cage cost / trap time / cooldown, one tool at a time |
| `CollisionSystemTest` | hitbox geometry (rows, thin parasite, big captain) |
| older tests | shop, save / load, level files, registry, resources, waves, `Damageable` |

`mvn verify` also writes a **coverage report** (JaCoCo) to `target/site/jacoco/index.html`;
the CI keeps it as a downloadable artifact of every run.

## Documentation

| Document | Contents |
|---|---|
| [Requirements](docs/requirements.md) | feasibility, user and system requirements, use case diagrams and descriptions, non-functional requirements, validation and traceability to the tests |
| [Design](docs/design.md) | architecture (layers, MVC), UML package, component, class, object, sequence, state, activity and deployment diagrams, design patterns, SE principles, known limitations |
| [Changelog](CHANGELOG.md) | what changed in every version |

The diagrams are written in PlantUML (`docs/diagrams/*.puml`); the `.svg` / `.png`
files next to them are the rendered pictures (`plantuml -tsvg docs/diagrams/*.puml`).

## Future Improvements

- Endless survival mode
- Leaderboard system
- Multiplayer support

## Authors

Developed by Farangiz Bekmurodova and Durbek Turaev.
