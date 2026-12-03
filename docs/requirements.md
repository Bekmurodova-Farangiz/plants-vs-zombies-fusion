# Requirements Document - Plantz Vs Zombiie Fusion

| | |
|---|---|
| **Project** | Plantz Vs Zombiie Fusion (JavaFX tower-defense game) |
| **Course** | Software Engineering - Prof. Salvatore Distefano, University of Messina |
| **Authors** | Farangiz Bekmurodova (562019), Durbek Turaev (571904) |
| **Version of the document** | 1.0 - describes release 1.0.0 of the game |

Contents:

1. [Introduction](#1-introduction)
2. [Feasibility study](#2-feasibility-study)
3. [Elicitation and analysis](#3-elicitation-and-analysis)
4. [User requirements](#4-user-requirements)
5. [Use cases](#5-use-cases)
6. [Functional system requirements](#6-functional-system-requirements)
7. [Non-functional requirements](#7-non-functional-requirements)
8. [Constraints](#8-constraints)
9. [Requirements validation](#9-requirements-validation)
10. [Requirements management](#10-requirements-management)

---

## 1. Introduction

### 1.1 Purpose

This document says **what** the game must do (functional requirements) and **how well**
it must do it (non-functional requirements). It follows the requirements engineering
process of the course: feasibility study, elicitation and analysis, specification
(user requirements, use cases, system requirements), validation and management.

Every requirement has an ID (`UR-`, `UC-`, `FR-`, `NFR-`, `C-`) that does not change, so
the code, the tests, the pull requests and the [CHANGELOG](../CHANGELOG.md) can refer to it.

### 1.2 Scope

Plantz Vs Zombiie Fusion is a single-player desktop game. The player defends a house
by placing plants on a 5 x 10 lawn; zombies come in waves from the right. The game
has a campaign of 10 levels, a shop, two mini games, a save file, and runs on
Windows, macOS and Linux.

**Out of scope:** online play or any network use, accounts, a database, mobile devices.

### 1.3 Stakeholders

| Stakeholder | Interest |
|---|---|
| Player | a fun, fair game that runs on their computer and keeps their progress |
| Developers (the two authors) | code that is easy to change and test; clear tasks |
| Professor (examiner) | a group project that shows the SE process: requirements, design, testing, release |

### 1.4 Definitions

| Term | Meaning |
|---|---|
| Lawn / board | the 5 rows x 10 columns grid where plants stand |
| Sun, water | the two resources; plants cost sun (some also water) |
| Wave | a group of zombies that comes in one go; a level has 2-5 waves |
| Cooldown | waiting time after placing a plant type before the next one of that type |
| Fusion | placing a plant on the same kind of plant to make it stronger |
| Tool | the shovel or the cage, used instead of a plant card |
| Loadout | the plants chosen before a level (seed selection) |
| Tick | one step of the game model: 50 ms of game time |

---

## 2. Feasibility study

| Question | Answer |
|---|---|
| **Technical** - can we build it? | Yes. Both members know Java from the OOP course; JavaFX 21 gives 2D graphics, animation, sound and input. A grid game with sprites needs no 3D or physics engine. |
| **Economic** - what does it cost? | Nothing. OpenJDK, JavaFX, Maven, JUnit, JaCoCo, Git and GitHub (with GitHub Actions) are free; the sound effects are free CC0 assets (Kenney.nl). |
| **Schedule** - can it be done in time? | Yes, with an incremental process: a playable core first (April 2026: board, plants, zombies, bullets), then features in increments (menus, night mode, campaign, shop, mini games), then engineering increments (build, tests, CI, refactoring, release). |
| **Main risks** | (1) JavaFX timers make the game hard to test -> mitigated by one game loop and a model without JavaFX ([FR-20](#64-match-flow), [NFR-07](#7-non-functional-requirements)); (2) two people changing the same files -> mitigated by branches and reviewed pull requests ([C-04](#8-constraints)); (3) players without Java -> mitigated by packages with Java inside ([NFR-04](#7-non-functional-requirements)). |

**Result:** the project is feasible; go ahead with Java + JavaFX.

---

## 3. Elicitation and analysis

**Sources of the requirements**

- **Domain analysis:** the original *Plants vs. Zombies* game - lanes, sun economy,
  plants that shoot or produce, zombies that eat plants, waves. Our requirements keep
  these rules and add our own ideas (water as a second resource, fusion, the cage,
  the parasite that infects plants).
- **Brainstorming** between the two members: new plants, zombies and tools.
- **Playtesting:** we played each other's builds and changed rules that felt wrong.
  Example: the Bomb Plant was rebalanced (3 x 3 area, 150 damage, 150 sun, 30 s
  recharge) and the shovel was forbidden on infected plants (commit `f2181bb`).
- **Course and exam:** group project, a complex software system, no database and no
  network programming ([C-03](#8-constraints)).

**Analysis:** the ideas were grouped by actor and goal into use cases (section 5),
then refined into numbered system requirements (section 6) with a priority:

- **Must** - the game is not playable without it
- **Should** - important, planned for 1.0.0
- **Could** - nice to have

---

## 4. User requirements

High-level statements in the player's language. Each one is refined by the system
requirements in section 6.

| ID | User requirement | Refined by |
|---|---|---|
| UR-1 | I want to defend my house from zombies by placing plants on a lawn. | FR-04 ... FR-07, FR-12 ... FR-19 |
| UR-2 | I want to manage resources (sun and water) and decide what to build. | FR-05, FR-08, FR-09 |
| UR-3 | I want a campaign whose levels get harder and open one after another. | FR-01 ... FR-03, FR-10, FR-11, FR-19 |
| UR-4 | I want to spend the coins I win on upgrades and extra games. | FR-21 ... FR-23 |
| UR-5 | I want my progress and settings to be kept when I close the game. | FR-27 |
| UR-6 | I want to choose the difficulty and the sound volume. | FR-24, FR-26 |
| UR-7 | I want to read what every plant and zombie does. | FR-25 |
| UR-8 | I want to install the game easily on my computer. | NFR-04 |

---

## 5. Use cases

### 5.1 Actors

| Actor | Kind | Description |
|---|---|---|
| Player | primary, human | plays the campaign, uses the shop, the mini games and the settings |
| File system | secondary, external system | stores the save file `~/.plantz-vs-zombiie-fusion/progress.properties` |
| Developer | primary, human | changes the code (only in the development diagram) |
| Reviewer | primary, human; a specialisation of Developer | the other team member, who reviews and merges a pull request |
| GitHub Actions | secondary, external system | runs the CI checks and builds the release packages |

### 5.2 Use case diagrams

**The game** (source: [`diagrams/use-cases-game.puml`](diagrams/use-cases-game.puml)):

![Use cases of the game](diagrams/use-cases-game.svg)

- `<<include>>`: the base use case always runs the included one. Playing a level
  always starts with choosing plants; winning a level, buying, playing a mini game and
  changing a setting always lead to saving the progress.
- `<<extend>>`: *Fuse two plants* is an optional variant of *Place a plant*. Its
  extension point is "the clicked cell already holds the same fusable plant".
- Generalization: *Buy an upgrade* and *Buy a mini game* are special kinds of
  *Buy an item*.

**Development and release** (source: [`diagrams/use-cases-development.puml`](diagrams/use-cases-development.puml)):

![Use cases of development and release](diagrams/use-cases-development.svg)

### 5.3 Use case descriptions

The main use cases are described with the course template: title, authors,
description, actors, scenarios. The scenarios have two kinds:

- **main scenario:** everything works
- **secondary scenarios:** exceptions and variants

The step numbers of the secondary scenarios refer to the main scenario.

#### UC-01 Play a level

| | |
|---|---|
| **Authors** | F. Bekmurodova, D. Turaev |
| **Description** | The player picks an unlocked level and plays it until it is won or lost. |
| **Actors** | Player (primary), File system (secondary, through UC-13) |
| **Preconditions** | The game is on the main menu. |
| **Postconditions** | Won: coins added, best score kept, next level unlocked, progress saved. Lost: nothing changes. |
| **Requirements** | FR-01 ... FR-03, FR-10, FR-11, FR-18 ... FR-20 |

**Main scenario**

1. The player clicks *Day Mode* (or *Night Mode*).
2. The game shows the 5 levels of that track; locked levels cannot be clicked.
3. The player clicks an unlocked level.
4. *Include UC-02 Choose plants.*
5. The match starts with the starting sun and water of the chosen difficulty; the
   first wave comes after 12 seconds.
6. The player defends the lawn (UC-03 ... UC-08) while the waves come.
7. The last wave is over and no zombie is left: the game shows the win screen with
   the coins earned and the score.
8. *Include UC-13 Save progress.*

**Secondary scenarios**

- 6a. A zombie reaches the left edge of the lawn: the game shows the game-over
  screen; no reward. The player may restart (UC-08) or go back to the menu.
- 6b. The player pauses or goes back to the menu: see UC-08.
- 7a. The player clicks *Next level* on the win screen: the use case starts again at
  step 4 with the next level.

#### UC-02 Choose plants (seed selection)

| | |
|---|---|
| **Description** | Before a level the player chooses which plants to take. |
| **Actors** | Player |
| **Requirements** | FR-03 |

**Main scenario**

1. The game shows all plants and up to 10 slots, filled with the last choice.
2. The player clicks plants to add them to the slots, or clicks a slot to remove one.
3. The player clicks *Start*: the choice is remembered for next time and only these
   plants appear as cards in the match.

**Secondary scenario**

- 3a. No plant is chosen: *Start* does nothing; at least one plant is needed.

#### UC-03 Place a plant

| | |
|---|---|
| **Description** | During a match the player puts the selected plant on a lawn cell. |
| **Actors** | Player |
| **Preconditions** | A match is running (not paused, not over). |
| **Requirements** | FR-04, FR-05 |

**Main scenario**

1. The player clicks a plant card.
2. The player clicks an empty cell.
3. The game takes the plant's price from the sun (and water), starts the cooldown of
   that plant type, and the plant appears in the cell and starts working.

**Secondary scenarios**

- 2a. The cell holds a grave (night levels): nothing is placed.
- 2b. The cell holds the same fusable plant: *extension UC-04 Fuse two plants*.
- 2c. The cell holds another plant, or an infected plant: nothing happens.
- 3a. There is not enough sun or water, or the plant type is on cooldown: nothing
  is placed and nothing is paid.

#### UC-04 Fuse two plants (extends UC-03)

| | |
|---|---|
| **Description** | Placing a Pea Shooter on a Pea Shooter, or a Sunflower on a Sunflower, makes one stronger plant. |
| **Actors** | Player |
| **Requirements** | FR-06 |

**Main scenario** (continues UC-03 at step 2b)

1. The game takes the price and starts the cooldown, as in UC-03.
2. The plant in the cell becomes level 2: a fused Pea Shooter fires two peas, a fused
   Sunflower makes double sun.

**Secondary scenario**

- 1a. The plant is already fused (level 2): nothing happens.

#### UC-06 Trap a zombie with the cage

| | |
|---|---|
| **Description** | The player locks one zombie in a cage so it cannot move or eat for a while. |
| **Actors** | Player |
| **Requirements** | FR-17 |

**Main scenario**

1. The player clicks the cage button.
2. The game checks that there are 50 sun and 50 water and that the cage is not
   recharging; the cage is now "in the hand" (other tools and the plant card are put
   away).
3. The player clicks a zombie.
4. The game pays the price; the zombie is trapped for 10 seconds (15 with the
   *Strong Cage* upgrade); the cage recharges for 8 seconds.

**Secondary scenarios**

- 2a. Not enough resources, or the cage is recharging: the cage is not taken.
- 3a. The player clicks a plant card instead: the cage is put away, nothing is paid.

#### UC-07 Dig up a plant with the shovel

| | |
|---|---|
| **Description** | The player removes one of their plants, for example to make room. |
| **Actors** | Player |
| **Requirements** | FR-07 |

**Main scenario**

1. The player clicks the shovel; it is now in the hand.
2. The player clicks a cell with a plant.
3. The plant is removed (no refund) and the shovel is put away.

**Secondary scenarios**

- 2a. The cell is empty: nothing is removed, the shovel is put away.
- 2b. The plant is infected by a Parasite Zombie: it cannot be removed; the shovel
  stays in the hand.

#### UC-09 Buy an item in the shop

| | |
|---|---|
| **Description** | The player spends coins on an upgrade (UC-09a) or a mini game (UC-09b). |
| **Actors** | Player, File system (through UC-13) |
| **Requirements** | FR-21, FR-22 |

**Main scenario**

1. The player opens the shop from the main menu.
2. The game shows the coins and, in two tabs, the upgrades and the mini games, each
   with its price and whether it is owned.
3. The player clicks *Buy* on an item.
4. The game takes the coins and marks the item as owned.
5. *Include UC-13 Save progress.*

**Secondary scenarios**

- 3a. The item is already owned: it cannot be bought again.
- 4a. Not enough coins: nothing changes, and the game says so.

#### UC-10 Play a mini game

| | |
|---|---|
| **Description** | The player plays a bought mini game (Whack-a-Zombie or Sun Catcher) to earn coins. |
| **Actors** | Player, File system (through UC-13) |
| **Preconditions** | The mini game was bought (UC-09b). |
| **Requirements** | FR-23 |

**Main scenario**

1. The player opens *Mini Games* and clicks *Play* on a bought game.
2. A 60-second round runs: Whack-a-Zombie has 5 lives, Sun Catcher has 3.
3. When the time or the lives run out, the game shows the score, the best score and
   the coins earned.
4. *Include UC-13 Save progress.*

**Secondary scenario**

- 1a. The game is not bought yet: its button is disabled and shows the price to pay
  in the shop (UC-09b).

#### UC-13 Save progress

| | |
|---|---|
| **Description** | The progress is written to the save file without the player doing anything. |
| **Actors** | File system (secondary) |
| **Requirements** | FR-27, NFR-03 |

**Main scenario**

1. Something in the progress changes: coins, an unlocked level, a best score, an
   item, a setting or the loadout.
2. Within 5 seconds the autosave thread writes the whole progress to a temporary file
   and then moves it over the save file.
3. The menu shows a short "saved" message.

**Secondary scenarios**

- 2a. Writing fails (disk full, no permission): the error is logged, the game goes on,
  and the next autosave tries again.
- 2b. The game is closed: the progress is saved one last time.

#### Other use cases (short form)

| ID | Use case | Short description | Requirements |
|---|---|---|---|
| UC-05 | Collect a water drop | A Water Plant drops water every 10 s; the player clicks the drop to get the water, then it evaporates. | FR-09 |
| UC-08 | Pause / resume / restart | *Pause* freezes the whole match (zombies, timers, cooldowns); *Resume* continues; *Restart* starts the level again; *Menu* leaves it. | FR-20 |
| UC-11 | Read the almanac | A page with a picture and a description of every plant and zombie. | FR-25 |
| UC-12 | Change the settings | Difficulty, volume and mute; the choice is saved (UC-13). | FR-24, FR-26 |
| UC-20 ... UC-25 | Development and release | Pull request -> CI -> review -> merge -> tag -> packages -> GitHub Release (see the [README](../README.md#releases-and-deployment)). | NFR-02, NFR-04, C-04 |

---

## 6. Functional system requirements

Detailed and testable. **Verified by** names the JUnit test (class.method) or a manual
check `M-n` from [section 9.2](#92-manual-acceptance-checklist).

### 6.1 Campaign and levels

| ID | Requirement | Priority | UC | Implemented in | Verified by |
|---|---|---|---|---|---|
| FR-01 | The game shall have two tracks, Day and Night, of 5 levels each. Each level is read at start-up from a text file in `assets/levels`, which sets its name, waves (zombie count, spawn interval, zombie mix), graves and coin reward. | Must | UC-01 | `LevelLoader`, `LevelCatalog` | `LevelLoaderTest.allCampaignLevelFilesAreValid`, `aCorrectFileIsReadIntoALevel` |
| FR-02 | Level 1 of each track shall be open from the start; winning level *n* shall open level *n+1* of the same track. | Must | UC-01 | `GameProgress`, `MatchController.giveRewards` | M-1 |
| FR-03 | Before every level the player shall choose up to 10 plant types; only those can be placed in the match; the choice is remembered for the next level. | Should | UC-02 | `SeedSelectPage`, `PlacementService` | `PlacementTest.onlyChosenPlants`, M-2 |

### 6.2 The lawn and the plants

| ID | Requirement | Priority | UC | Implemented in | Verified by |
|---|---|---|---|---|---|
| FR-04 | The lawn shall have 5 rows and 10 columns. A cell holds at most one plant; no plant can be placed on a grave. | Must | UC-03 | `BoardState`, `PlacementService` | `PlacementTest.occupiedCell`, `noPlantOnAGrave` |
| FR-05 | Placing a plant shall cost its sun price (and water price) and start the cooldown of its type. If the player cannot pay, or the type is on cooldown, nothing is placed or paid. | Must | UC-03 | `ResourceManager`, `PlacementService` | `PlacementTest.placingCostsResourcesAndStartsCooldown`, `notEnoughResources`, `cooldownBlocksUntilItIsOver` |
| FR-06 | Placing a Pea Shooter on a Pea Shooter, or a Sunflower on a Sunflower, shall fuse them once: the fused Pea Shooter fires two peas, the fused Sunflower makes double sun. | Should | UC-04 | `PeaShooter`, `Sunflower`, `PlacementService` | `PlacementTest.peaShootersFuse`, `fusedPeaShooterFiresTwoPeas`, `fusedSunflowerMakesDoubleSun` |
| FR-07 | The shovel shall remove a plant without refund. An infected plant cannot be removed. | Should | UC-07 | `PlacementService.digUpPlantAt` | `PlacementTest.shovelDigsUp`, `infectedPlantCannotBeDugUp` |
| FR-08 | The six plants shall have these prices and cooldowns: Pea Shooter 50 sun + 20 water, 1.5 s; Wall Plant 50 + 40, 3 s; Sunflower 50 + 10, 2.5 s; Water Plant 50 + 0, 2.5 s; Bomb Plant 150 + 0, 30 s; Ice Plant 75 + 25, 3 s. | Must | UC-03 | `PlantType` | `ResourceManagerTest.spendForRemovesThePlantsPrice`, M-3 |
| FR-09 | A Sunflower shall make 25 sun every 10 s, which flies to the sun counter by itself. A Water Plant shall drop water every 10 s; the water is added only when the player clicks the drop, which then evaporates. | Must | UC-05 | `Sunflower`, `WaterPlant`, `CollectibleSystem` | `PlacementTest.fusedSunflowerMakesDoubleSun`, M-4 |

### 6.3 Waves and zombies

| ID | Requirement | Priority | UC | Implemented in | Verified by |
|---|---|---|---|---|---|
| FR-10 | The first wave shall start 12 s after the match starts. A wave spawns its zombies one by one at its spawn interval; the next wave starts 5 s after the lawn is clear. | Must | UC-01 | `SpawnController`, `WaveManager` | `WaveAndMatchTest.firstWaveAfterTwelveSeconds`, `zombiesAndWavesFollowTheTimetable`, `WaveManagerTest` |
| FR-11 | Night levels shall have graves; zombies can also rise from a grave. Day levels have no graves. | Should | UC-01 | `Level`, `SpawnController` | `LevelLoaderTest.gravesInADayLevelAreRejected`, M-5 |
| FR-12 | A shooting plant shall shoot only when a zombie is in its row in front of it; a pea hits the first zombie in the same row. | Must | UC-01 | `CombatSystem`, `CollisionSystem` | `CombatTest.shootsOnlyWithZombieInLane`, `peaDamagesZombie`, `CollisionSystemTest.bulletSameRowOnly` |
| FR-13 | A zombie shall stop at the first plant in its row and eat it; a plant with no health left is removed. | Must | UC-01 | `Zombie`, `CombatSystem` | `CombatTest.plantBlocksZombie`, `zombieEatsPlant` |
| FR-14 | An ice pea shall slow a zombie to half speed for 3 s (5 s with *Deep Freeze*). | Should | UC-01 | `IceBullet`, `Zombie` | `CombatTest.icePeaSlows` |
| FR-15 | The Bomb Plant shall explode 2 s after it is placed and do 150 damage to every zombie in the 3 x 3 square around it. | Should | UC-03 | `BombPlant`, `BlastArea` | `CombatTest.bombHitsThreeByThree` |
| FR-16 | Special zombies: the Parasite infects a plant (it stops working and no longer blocks); the Jumper jumps over the first plant; the Healer heals nearby zombies in its row every 3 s; the Summon Captain calls four zombies after 10 s. | Should | UC-01 | `ParasiteZombie`, `JumperZombie`, `HealerZombie`, `SummonZombie` | `CombatTest.parasiteInfects`, `jumperJumpsOverFirstPlant`, `healerHeals`, `summonerCallsZombies`, `CollisionSystemTest.infectedPlantDoesNotBlock` |
| FR-17 | The cage shall cost 50 sun and 50 water, trap the clicked zombie for 10 s (15 s with *Strong Cage*) and then recharge for 8 s. Only one tool or plant card is in the hand at a time. | Should | UC-06 | `CageAbility`, `AbilityManager` | `AbilityTest.cageTrapsZombie`, `cageNeedsResources`, `cageCooldown`, `oneToolAtATime`, `PlacementTest.choosingACardPutsToolsAway` |

### 6.4 Match flow

| ID | Requirement | Priority | UC | Implemented in | Verified by |
|---|---|---|---|---|---|
| FR-18 | The match shall be lost when a zombie reaches the left edge of the lawn. | Must | UC-01 | `CombatSystem` | `CombatTest.zombieReachesHouse` |
| FR-19 | The match shall be won when the last wave is over and no zombie is left. A win gives the level's coins (15-60), keeps the best score (10-50 points per kill depending on the zombie type, plus 1 point per 5 unspent sun) and opens the next level. | Must | UC-01 | `SpawnController`, `ScoreTracker`, `MatchController` | `WaveAndMatchTest.winAfterLastWave`, `CombatTest.killingGivesPoints`, `SaveManagerTest.aNewBestScoreIsKeptALowerOneIsIgnored` |
| FR-20 | *Pause* shall freeze the whole match, including cooldowns, traps and slow effects; *Resume* continues it; *Restart* starts the same level again. | Must | UC-08 | `GameBoard`, `GameLoop`, `MatchController` | `WaveAndMatchTest.pauseFreezesEverything`, M-6 |

### 6.5 Shop, mini games, settings, almanac, saving

| ID | Requirement | Priority | UC | Implemented in | Verified by |
|---|---|---|---|---|---|
| FR-21 | The shop shall sell 5 upgrades (Sharp Peas 60, Cheap Sunflowers 40, Strong Cage 50, Morning Sun 80, Deep Freeze 70 coins) and 2 mini games (Whack-a-Zombie 40, Sun Catcher 50). Each item is bought once; without enough coins nothing changes. | Should | UC-09 | `Shop`, `Upgrade`, `Purchasable` | `ShopTest.buyingWithEnoughCoinsWorksOnce`, `buyingWithoutEnoughCoinsChangesNothing`, `miniGameIsBoughtWithTheSameBuyAsUpgrades` |
| FR-22 | Owned upgrades shall change every following match (for example, Sharp Peas: pea damage 10 -> 15). | Should | UC-09 | `MatchModifiers` | `ShopTest.ownedUpgradesChangeTheMatchModifiers`, `ResourceManagerTest.aDiscountLowersTheSunCostButNeverBelowZero` |
| FR-23 | A bought mini game shall be playable from the *Mini Games* menu in 60-second rounds; its score is turned into coins and the best score is kept. | Could | UC-10 | `MiniGame`, `WhackAZombieGame`, `SunCatcherGame` | `ShopTest.miniGameScoreIsConvertedToCoins`, M-7 |
| FR-24 | The difficulty (Easy, Medium, Hard) shall change zombie health and speed (x0.85 / x1 / x1.2), the spawn interval and the starting resources (300/125, 250/100, 200/75 sun/water). | Should | UC-12 | `Difficulty`, `DifficultySettings` | `WaveAndMatchTest.hardDifficulty`, `WaveManagerTest.difficultyMultiplierChangesTheSpawnInterval`, `ResourceManagerTest.startsWithTheGivenSunAndWater` |
| FR-25 | The almanac shall show a picture and a description of every plant and zombie. | Could | UC-11 | `AlmanacPage` | M-8 |
| FR-26 | The settings shall offer the difficulty, a volume slider and a mute switch; the game shall play sound effects for the main events. | Should | UC-12 | `SettingsPage`, `SoundManager` | M-9 |
| FR-27 | The progress (unlocked levels, best scores, coins, owned items, settings, last loadout) shall be saved in `~/.plantz-vs-zombiie-fusion/progress.properties`, loaded at start-up, saved automatically within 5 s of a change, and saved again when the game closes. | Must | UC-13 | `SaveManager`, `GameProgress`, `AutoSaver` | `SaveManagerTest.progressSurvivesASaveAndALoad`, `dirtyFlagSetByChangesClearedAfterTakingIt`, M-10 |

---

## 7. Non-functional requirements

Grouped by the software qualities of the course (lecture 2, *Sw Qualities*).

| ID | Quality | Requirement | Verified by |
|---|---|---|---|
| NFR-01 | Performance | The game model shall advance only in fixed steps of 50 ms of game time, never by reading the clock: every 50 ms the game loop runs one step and redraws the board. So the result of a match depends only on game time, and a test can run a whole match without waiting. | `GameBoard.update` design; the tests drive the model with `update(seconds)`; M-11 |
| NFR-02 | Correctness, reliability | All automated tests shall pass on every push and pull request; a pull request is merged only with a green CI run. | GitHub Actions `ci.yml` |
| NFR-03 | Robustness | Bad input shall never crash the game. A missing or damaged save file gives fresh progress (damaged values are ignored, the rest is kept). A wrong level file gives an error with the line number, and the other levels still load. A missing image is replaced by a fallback image, and a missing sound is skipped. The save file is written to a temporary file first, so a crash cannot destroy the old save. | `SaveManagerTest.missingSaveFileGivesFreshProgress`, `aDamagedValueIsIgnoredTheRestIsKept`, `LevelLoaderTest.unknownZombieTypeReportsTheLineNumber`, `aMissingFileGivesAClearError` |
| NFR-04 | Portability | The game shall run on Windows (x64), macOS (Apple silicon) and Linux (x64). The release packages contain their own Java runtime, so the player installs nothing else. | `release.yml` builds and tests on all three systems |
| NFR-05 | Usability | The window can be resized; the game is designed for 1600 x 900 and scaled to the window, keeping its proportions. Plant cards show their price and cooldown. Day 1 is a short tutorial level (2 waves, normal and fast zombies only). | M-12 |
| NFR-06 | Maintainability (evolvability) | The `pvz.model` packages shall not use JavaFX. A new plant or zombie needs one subclass, one enum constant and one factory entry; a new level is one text file and no code. | `RegistryTest.everyPlantAndZombieTypeHasAFactoryEntry`; no `javafx` import in `pvz.model` (code review) |
| NFR-07 | Verifiability | The game rules shall be testable without a window. Line coverage of the `pvz.model` packages shall be at least 75 % (about 80 % in 1.0.0); the JaCoCo report is produced by every CI run. | `mvn verify` -> `target/site/jacoco/index.html` |
| NFR-08 | Security and privacy | The game shall not use the network and shall not collect personal data. It writes only inside its own folder in the user's home. | code review (no `java.net` connections) |
| NFR-09 | Understandability | Every package has a `package-info.java` that explains its job; the README explains how to build, run, test and release. | code review |

---

## 8. Constraints

| ID | Constraint |
|---|---|
| C-01 | Java 21 and JavaFX 21; build with Maven. |
| C-02 | Group project of two students; about 100 hours of work per student (course rule). |
| C-03 | Course topics: a complex software system; no focus on databases; no network or service programming. |
| C-04 | Version control with Git on GitHub; every change goes through a branch and a pull request reviewed by the other member. |
| C-05 | Only free tools and free (CC0) assets. |

---

## 9. Requirements validation

Validation checks that the requirements describe the game the stakeholders want, and
that the game meets them.

### 9.1 How the requirements were validated

1. **Review:** both members read this document and checked each requirement against
   the game: is it correct, complete, consistent, testable?
2. **Traceability:** every functional requirement points to its use case, the classes
   that implement it, and a test or a manual check (the tables in section 6). A
   requirement with no test and no check would be a gap.
3. **Automated tests:** 77 JUnit 5 tests run the real game rules without a window
   (see the [README](../README.md#tests)). The use case scenarios were used to design
   test cases, as the course suggests: for example UC-07 step 2b ->
   `infectedPlantCannotBeDugUp`.
4. **Playtesting:** before a release the manual checklist below is played through.

### 9.2 Manual acceptance checklist

Played before tagging a release. Each line must pass.

| Check | What to do | Expected result |
|---|---|---|
| M-1 | Win Day 1. | Day 2 opens on the level page. |
| M-2 | Choose 3 plants, start, leave, open the level again. | Only the 3 cards in the match; the seed page shows the same 3 again. |
| M-3 | Look at every plant card. | Price and cooldown as in FR-08. |
| M-4 | Place a Sunflower and a Water Plant; wait, then click the drop. | Sun flies to the counter by itself; the water counter grows only after the click, then the drop evaporates. |
| M-5 | Play Night 1. | Graves on the lawn; some zombies come out of graves. |
| M-6 | Pause for 20 s during a wave, then resume. | Nothing moved while paused; cooldowns continue from where they stopped. |
| M-7 | Buy and play Whack-a-Zombie. | 60-second round, score and coins shown, coins added. |
| M-8 | Open the almanac. | Every plant and zombie with a picture and a text. |
| M-9 | Move the volume, mute, unmute. | Sound follows the settings. |
| M-10 | Buy something, wait 5 s, close and reopen the game. | Coins and item are still there; "saved" message seen. |
| M-11 | Play a level at full screen and in a small window. | Same speed and the same rules. |
| M-12 | Resize the window. | The game scales and keeps its proportions. |

---

## 10. Requirements management

- **Identification:** every requirement keeps its ID. A removed requirement keeps its
  number as "withdrawn", so old references stay clear.
- **Change process:** a change of a requirement is a normal change of the project.
  1. Branch.
  2. Update this document and the code and tests together.
  3. Pull request, reviewed by the other member, with green CI.
  4. Add a line to the [CHANGELOG](../CHANGELOG.md).
- **Traceability:** the chain is user requirement -> use case -> system requirement ->
  classes -> tests. It lets us see which tests and classes a requirement change touches.
- **Change history:** examples of requirement changes during the project:
  - The Bomb Plant was rebalanced and the shovel rule for infected plants was added
    (FR-07, FR-15; commit `f2181bb`).
  - Cooldowns, traps and slow effects were changed to count game time, so they stop
    during a pause (FR-20; pull request #7).
