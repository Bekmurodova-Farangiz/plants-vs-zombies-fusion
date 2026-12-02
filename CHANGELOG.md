# Changelog

All notable changes to this project are listed in this file.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the
project uses [Semantic Versioning](https://semver.org/) (MAJOR.MINOR.PATCH).
The numbers in brackets, like (#8), are the pull requests on GitHub.

## [Unreleased]

### Added
- Requirements document `docs/requirements.md` with use case diagrams (PlantUML)
  in `docs/diagrams/`.
- Design document `docs/design.md` with UML context, package, component, class,
  object, sequence, state machine, activity and deployment diagrams.

## [1.0.0] - 2026-12-02

First release: the game can be downloaded and played without installing Java or Maven.

### Added
- Downloads for Windows, macOS (Apple Silicon) and Linux on the GitHub Releases page.
  Each one is a stand-alone app with its own Java runtime inside, made with `jpackage`.
- Release pipeline `.github/workflows/release.yml`: pushing a version tag builds, tests
  and packages the game on the three operating systems and publishes the Release.
- Runnable jar with JavaFX inside: `mvn package` builds
  `target/plantz-vs-zombiie-fusion-1.0.0-all.jar` (start it with `java -jar`).
- 77 JUnit 5 tests for the game rules that run without a window, and a JaCoCo
  coverage report (#7).
- Maven build, JUnit 5 tests and continuous integration with GitHub Actions (#1).
- This changelog.

### Changed
- `GameApp` split into `MatchController`, `GameWindow`, `ScreenNavigator` and
  `GameScreenBuilder` (#8).
- Model / view separation: the game model uses no JavaFX; `BoardRenderer` and one
  sprite per entity draw it (#6).
- One fixed-step game loop, `GameBoard.update(seconds)` every 50 ms, drives zombies,
  plants, waves and production instead of many separate timers (#5).
- `GameBoard` is a facade over `SpawnController`, `CombatSystem`, `PlacementService`,
  `AbilityManager` and `CollectibleSystem` (#4).
- Code split into packages (`pvz.model.*`, `pvz.ui`, `pvz.level`, `pvz.shop`, ...);
  concrete plants, zombies and upgrades are package-private (#3).

### Removed
- String-based duplicate methods, debug code and dead code (#2).

### Fixed
- Plant cooldowns, the cage cooldown, traps and the ice slow now count game time,
  so they no longer run on while the game is paused (#7).
- Peas leave the plant from the game loop instead of an animation, so shots stay in
  step with the game after a pause (#5).

## [0.2] - 2026-04-04

Git tag `v0.2-menu-system`: main menu, settings page and switching between screens.
