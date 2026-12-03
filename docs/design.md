# Design Document - Plantz Vs Zombiie Fusion

| | |
|---|---|
| **Course** | Software Engineering - Prof. Salvatore Distefano, University of Messina |
| **Authors** | Farangiz Bekmurodova (562019), Durbek Turaev (571904) |
| **Describes** | release 1.0.0 (125 Java files, about 11,000 lines) |
| **Requirements** | see [requirements.md](requirements.md) |

This document explains **how** the game is built. It uses the four perspectives of
system modeling (lecture 7) and the UML diagrams of lecture 8. All diagrams are
PlantUML files in [`diagrams/`](diagrams); the `.svg` files are the rendered pictures.

| Perspective / UML view | Diagrams in this document |
|---|---|
| External (context) | [context model](#2-context-model) |
| User view | use case diagrams (in [requirements.md](requirements.md#52-use-case-diagrams)) |
| Structural view | [package](#31-layers-and-packages), [class](#4-structural-model-class-and-object-diagrams), [object](#46-object-diagram) |
| Implementation view | [component](#32-components) |
| Interaction (behavioral view) | [sequence diagrams](#5-interaction-model-sequence-diagrams) |
| Behavioral view | [state machines](#6-behavioral-model-state-machines-and-activities), [activity diagrams](#63-activity-diagrams) |
| Environment view | [deployment](#7-deployment) |

---

## 1. Design goals

The design follows the non-functional requirements:

1. **Testable rules (NFR-07):** the game rules must run without a window, so the
   tests can play a whole match in milliseconds.
2. **Easy to change (NFR-06):** a new plant, zombie, upgrade, mini game or level
   should touch as few classes as possible.
3. **Robust (NFR-03):** bad files or missing pictures must never crash the game.
4. **Portable (NFR-04):** only Java and JavaFX, no native code of our own.

---

## 2. Context model

![Context model](diagrams/context.svg)

The game is a closed desktop program. Outside it are only the player (through the
operating system's window, mouse and keyboard), the audio output, one save file in
the user's home folder, and GitHub Releases, where the player downloads it. There is
no network, no database and no other program (constraint C-03).

---

## 3. Architecture

### 3.1 Layers and packages

![Package diagram](diagrams/package.svg)

The code is split into **layers**. Each layer may use the layers below it:

| Layer | Packages | Job |
|---|---|---|
| Application | `pvz` | `Main`, `GameApp` (composition root), `MatchController` |
| View | `pvz.ui`, `pvz.ui.board`, `pvz.minigame` | JavaFX pages, HUD, drawing the board, mini games |
| Model | `pvz.model.game`, `.plant`, `.zombie`, `.entity` | the game rules: the board, plants, zombies, waves, combat |
| Services | `pvz.level`, `pvz.shop`, `pvz.persistence`, `pvz.audio` | level files, shop and upgrades, saving, sound |
| Utilities | `pvz.util` | logging, the generic `Registry`, image loading |

The architecture is **Model-View-Controller**:

- **Model:** the `pvz.model` packages. They contain only data and rules and **never
  import JavaFX**. `GameBoard.update(seconds)` moves a match forward.
- **View:** `BoardRenderer` and the sprites *read* the model after every step and draw
  it. The model never calls the view.
- **Controller:** `MatchController` and `GameLoop` create the match, drive it every
  50 ms and connect the HUD buttons to the model.

### 3.2 Components

![Component diagram](diagrams/component.svg)

The running game has three main interfaces between its parts:

| Interface | Who implements it | Who uses it | Why |
|---|---|---|---|
| `update(seconds)` | `GameBoard` | `GameLoop`, the JUnit tests | the only way time passes in a match, so a test can "fast-forward" a match |
| `GameEventListener` | `ScoreTracker`, `SoundManager`, the rewards listener | `GameBoard` notifies them | the model tells others about events without knowing them (Observer) |
| `Purchasable` | every `Upgrade` and every `MiniGame` | `Shop.buy(...)` | one buy method for different kinds of items |

### 3.3 Composition root and dependency injection

`GameApp.start()` creates every long-lived object once: the save file manager, the
progress, the autosave thread, the sound, the shop, the level catalog, the window,
the pages and the `MatchController`. It then connects the buttons. No other class
creates services, so the wiring is in one place.

`MatchController.createGameBoard(...)` creates the `ResourceManager`, the
`WaveManager` and the `CageAbility` with the values for the chosen difficulty and the
owned upgrades, and **injects** them into the `GameBoard` constructor. Tests use the
same constructor with their own values (see `Boards.java` in the tests).

---

## 4. Structural model: class and object diagrams

### 4.1 Plants

![Class diagram - plants](diagrams/class-plants.svg)

- `Plant` is abstract and implements `Damageable`. The six concrete plants are
  **package-private**: other packages only see `Plant`, `PlantType` and `PlantFactory`
  (information hiding).
- `Plant.update(board, seconds)` is `final` and is a **Template Method**. It counts
  down a shot that is winding up, releases it (`releaseShot`), then calls the hook
  `onUpdate(...)`. A Pea Shooter fills in `act` and `releaseShot`, a Sunflower
  `onUpdate`, a Bomb Plant `onUpdate` and `onInfected`.
- Small interfaces (**interface segregation**): only the producers implement
  `ResourceProducer`, and only the Bomb Plant implements `Explosive`. The view asks
  "is it `Explosive`?" instead of "is it a `BombPlant`?".
- `PlantFactory` keeps one creator per `PlantType` in a generic
  `Registry<K extends Enum<K>, T>`. Adding a plant = new subclass + enum constant +
  one `registerPlant(...)` line.

### 4.2 Zombies and bullets

![Class diagram - zombies](diagrams/class-zombies.svg)

- `Zombie` implements three interfaces: `Movable`, `Attackable`, `Damageable`.
- **Polymorphism instead of `instanceof`:** when a zombie touches a plant,
  `CombatSystem` calls `zombie.onPlantContact(plant)`. The default eats the plant and
  returns `true` (blocked); `ParasiteZombie` infects it and returns `false`;
  `JumperZombie` jumps over its first plant.
- Each zombie type overrides `getScoreValue()` (dynamic binding), and the
  `ScoreTracker` simply adds the value.
- `IceBullet` extends `Bullet` and overrides `hit(zombie)` to also slow the zombie.

### 4.3 The match: `GameBoard`

![Class diagram - GameBoard](diagrams/class-gameboard.svg)

`GameBoard` is the **facade** of one match: the view, the controller and the tests
use only it. Inside, the work is split into five package-private helpers, each with
one job (high cohesion):

| Helper | Job |
|---|---|
| `SpawnController` | wave countdowns, choosing and placing new zombies, winning |
| `CombatSystem` | zombies walking and eating, plants shooting, bullets hitting, the bomb's blast |
| `PlacementService` | selected card, placing, fusing, digging up, removing plants |
| `AbilityManager` | the cage and the shovel |
| `CollectibleSystem` | suns and water drops |

The helpers share the lists in `BoardState`, but **never call each other**. When a
helper needs something from another, it asks `GameBoard` (**mediator**). For example,
`CombatSystem` calls `board.removePlant(plant)` and does not know `PlacementService`.

`GameBoard` is also the **subject** of the Observer pattern. It keeps a list of
`GameEventListener`s and notifies them of seven events. The interface has `default`
methods, so a listener overrides only what it needs: `ScoreTracker` uses only
`onZombieKilled`.

### 4.4 Application and view

![Class diagram - view](diagrams/class-view.svg)

- `GameWindow` builds the scene in a fixed design size of 1600 x 900 and scales it to
  the window (keeping proportions). `ScreenNavigator` changes the page and the
  background. `GameScreenBuilder` builds the battle screen and returns a
  `GameScreen` record (layout + renderer).
- `GameLoop` is **the only timer of a match**: a JavaFX `Timeline` that, every 50 ms,
  calls `board.update(0.05)` and then `renderer.render(...)`.
- `BoardRenderer` has five `SpriteLayer<T>`s (plants, zombies, bullets, suns, water
  drops). `SpriteLayer<T>` is a **generic class**. Its `sync(list)` compares the
  model list with its sprites (an `IdentityHashMap` from model object to sprite):
  - a new object gets a new sprite
  - a removed object loses its sprite
  - then every sprite reads its object again
- `Sprite<T>` is a generic abstract class; `PlantSprite.update` is again a Template
  Method (`currentImage(...)` is the hook). `PlantSprites` is a factory with a
  `Registry`, like `PlantFactory`.

### 4.5 Shop, mini games, levels and saving

![Class diagram - services](diagrams/class-services.svg)

- `Purchasable` is the common interface of things that can be bought.
  - `Upgrade` extends it with `apply(MatchModifiers)`.
  - `AbstractUpgrade` holds the shared fields of the 5 upgrades.
  - `MiniGame` also implements `Purchasable`, so `Shop.buy(Purchasable, progress)`
    sells both kinds with one method (**subtyping**).
- Before every match `Shop.createModifiers(progress)` lets each owned upgrade change a
  `MatchModifiers` object. The model reads only `MatchModifiers` and does not know
  which upgrades exist (low coupling).
- `MiniGame.launch(...)` is a Template Method: `buildScreen()` then `startGame()`.
  A mini game sees only a small `MiniGameContext` (sound, best score, finish, exit),
  never `GameApp`.
- `LevelLoader` parses a level file. Its checked `InvalidLevelFileException` carries
  the file name and line number. `LevelCatalog` catches it, keeps the error and
  loads the other levels (robustness).
- `GameProgress` is shared by the JavaFX thread and the `AutoSaver` thread, so its
  methods are `synchronized`. A *dirty flag* says if anything changed since the last
  save. `SaveManager.save` writes a temporary file and then moves it over the old one.

### 4.6 Object diagram

![Object diagram](diagrams/object-match.svg)

A snapshot of the objects during Day 1, wave 2. It shows that one `GameBoard` owns
its `BoardState`, uses the injected `ResourceManager` and `WaveManager`, and has three
listeners. The `PeaShooter` shoots because a zombie is in its row (2); the
`FastZombie` in row 4 is ignored by it.

---

## 5. Interaction model: sequence diagrams

### 5.1 One tick of the game loop

![Sequence - game step](diagrams/sequence-game-step.svg)

Every 50 ms the `Timeline` fires.

1. `GameBoard.update(0.05)` runs one `step()`. The order of the step is **always the
   same**:
   1. cooldowns
   2. the cage
   3. waves
   4. zombies
   5. plants
   6. bullets
   7. suns and water
   8. the win check
2. Because the order is fixed and only game time is used, a match is
   **deterministic** for the same input, apart from the random choices (zombie types,
   rows, graves).
   This is what makes the tests reliable.
3. While the match is paused, won or lost, `update` does nothing.
4. Then the renderer reads the model and syncs the sprites.

### 5.2 Placing a plant

![Sequence - place a plant](diagrams/sequence-place-plant.svg)

The view only forwards the click (`placePlantAt(row, col)`). All the checks are in
the model, in `PlacementService`:

- the grave
- the occupied cell
- the chosen plants
- the cooldown
- the price

That is why the tests can check every rule of UC-03 without a window. The new plant
appears on screen at the next tick, when `BoardRenderer` finds it in the model.

### 5.3 Starting a level

![Sequence - start a match](diagrams/sequence-start-match.svg)

`MatchController.startMatch` first disposes of the old match, so an old board can
never keep running. It then creates and injects the services, registers the three
listeners, prepares the HUD, builds the screen and starts the loop.

---

## 6. Behavioral model: state machines and activities

### 6.1 A match

![State machine - match](diagrams/state-match.svg)

`GameState` has four values: `RUNNING`, `PAUSED`, `WON`, `LOST`. *Paused* needs no
special code: every timer in the model counts game time inside `update(...)`, so when
`update` does nothing, everything stops (this fixed the old bug where cooldowns kept
running during a pause, FR-20). `dispose()` ends a match for good.

### 6.2 A zombie and the Bomb Plant

![State machine - zombie](diagrams/state-zombie.svg)

The zombie has two **parallel regions**: movement (walking / eating / trapped) and
speed (normal / slowed). A zombie can be eating and slowed at the same time.

![State machine - bomb plant](diagrams/state-bomb-plant.svg)

### 6.3 Activity diagrams

![Activity - play a level](diagrams/activity-play-level.svg)

The campaign flow with two swimlanes (Player, Game). The *fork* shows that the waves
and the player's actions happen at the same time.

![Activity - wave cycle](diagrams/activity-wave-cycle.svg)

How `SpawnController` and `WaveManager` run the waves of a level file.

---

## 7. Deployment

![Deployment diagram](diagrams/deployment.svg)

- Developers work on their Macs with JDK 21 and Maven and push to GitHub.
- GitHub Actions runs `ci.yml` on every push and pull request (Ubuntu).
- On a version tag, `release.yml` runs on three virtual machines (Ubuntu, Windows,
  macOS). It builds a jar with JavaFX inside and uses `jpackage` to wrap it with a
  small Java runtime (only the modules `jdeps` finds). The three packages are then
  published as a GitHub Release.
- On the player's computer the app needs nothing else. It writes only its save file.

---

## 8. Design patterns used

| Pattern | Where | Why |
|---|---|---|
| Model-View-Controller | `pvz.model` / `BoardRenderer` + sprites / `MatchController` + `GameLoop` | rules testable without a window; the view can change without touching the rules |
| Facade | `GameBoard` | one simple entry point to a match for the UI and the tests |
| Mediator | `GameBoard` between its five helpers | the helpers do not depend on each other |
| Observer | `GameBoard` -> `GameEventListener` (`ScoreTracker`, `SoundManager`, rewards) | score, sound and rewards react to events; the model does not know them |
| Template Method | `Plant.update`, `PlantSprite.update`, `MiniGame.launch` | the fixed part is written once; subclasses fill in the hooks |
| Factory + Registry | `PlantFactory`, `ZombieFactory`, `PlantSprites` with `Registry<K, T>` | creation by enum key; adding a type is one line |
| Dependency injection / composition root | `GameApp`, `MatchController.createGameBoard`, `GameBoard` constructor | wiring in one place; tests inject their own objects |
| Game loop with fixed time step | `GameLoop` + `GameBoard.update` | one timer instead of many; deterministic, pausable, testable |

---

## 9. Software engineering principles applied

The seven principles of lecture 3, with where each one shows in the design:

| Principle | How it shows in the design |
|---|---|
| **Rigor and formality** | Requirements with IDs and exact numbers; every rule has a test; UML models of the important behavior (state machines). |
| **Separation of concerns** | Rules (model), drawing (view), timing (`GameLoop`), saving (persistence) and wiring (`GameApp`) are separate. Inside the model each helper has one concern. |
| **Modularity** (high cohesion, low coupling) | 13 packages with one job each (`package-info.java` explains it). Concrete classes are package-private, so other packages depend only on abstractions. |
| **Abstraction** | `Plant`, `Zombie`, `Purchasable`, `Upgrade`, `GameEventListener`, `Sprite<T>`: code is written against these, not the concrete classes. |
| **Anticipation of change** | Levels are text files; a new plant, zombie or upgrade is a new class plus one registration line; `GameEventListener` has `default` methods, so a new event does not break old listeners. |
| **Generality** | The generic `Registry<K, T>` is used by three factories; the generic `SpriteLayer<T>` draws five different kinds of objects; `Shop.buy(Purchasable)` sells any item. |
| **Incrementality** | The game grew in increments (core, menus, night, campaign, shop, mini games), then the engineering increments of pull requests #1-#9, each one reviewed, tested and working. |

---

## 10. Known limitations (design debt)

We know these weak points of the 1.0.0 design. They are candidates for future work:

1. **Package cycles.** Plants and zombies receive the `GameBoard` in `act(board)`, so
   `pvz.model.plant`/`zombie` and `pvz.model.game` depend on each other. The same holds
   for `pvz.level` <-> `pvz.model.game` (`Wave`) and `pvz.shop` <-> `pvz.minigame`. A
   narrower interface (for example a `BoardActions` interface with only `fireBullet`,
   `spawnSun`, ...) would break the first cycle.
2. **`GameBoard` has a large public interface** (59 public methods), the price of
   being a facade.
3. **`GameHud` is big** (about 560 lines): counters, cards, buttons and overlays could be
   split into smaller view classes.
4. **Some view information is in the model:** `Zombie.getAnimationFrame()`,
   `getLiftHeight()`, `getHealGlow()`. These are plain numbers (no JavaFX), but they
   exist only for the sprites.
5. **`pvz.util` mixes** plain helpers (`Registry`, `GameLogger`) with a JavaFX one
   (`ImageAssets`).
6. **Static factories** keep their registries in static fields: simple, but a test
   cannot replace them.
7. **No catch-up in `GameLoop`:** each key frame advances exactly one step, so on a
   very slow computer the game may run slower than real time. The rules stay correct,
   because they only count game time.

---

## 11. Keeping the diagrams up to date

The diagrams are text, so they are reviewed in pull requests like code. After a
change, edit the `.puml` file and render it again:

```sh
brew install plantuml          # once (macOS)
cd docs/diagrams
plantuml -tsvg *.puml          # pictures used by this document
plantuml -tpng *.puml          # optional, for slides or the report
```
