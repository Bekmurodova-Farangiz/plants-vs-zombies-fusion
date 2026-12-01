# Plants vs Zombies Fusion

A JavaFX tower-defense game inspired by the classic Plants vs Zombies, developed using Object-Oriented Programming principles.

## Overview

This project was created as a university Object-Oriented Programming project.  
It demonstrates software engineering concepts through a fully interactive real-time strategy game with custom mechanics, multiple enemy types, resource systems, and scalable architecture.

## Technologies Used

- Java
- JavaFX
- Object-Oriented Programming (OOP)
- Git / GitHub

## Main Features

- Real-time gameplay using JavaFX Timeline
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
- Campaign: 10 levels (Day 1-5, Night 1-5) unlocked one by one, loaded from text files in `src/assets/levels`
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
- Unit tests (`test/`, run with `./run_tests.sh`)

## Project Architecture

- GameBoard – Main gameplay engine
- GameBoardView – Rendering and UI layer
- Plant – Parent class for all plants
- Zombie – Parent class for all zombies
- ZombieFactory – Centralized enemy creation system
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

## How to Run

1. Install JDK 21 and a JavaFX SDK.
2. Either set `JAVAFX_HOME` to your JavaFX SDK folder or place `javafx-sdk-*` next to this project.
3. Build with:

```sh
./build.sh
```

4. Run with:

```sh
./run.sh
```

5. Run the unit tests with:

```sh
./run_tests.sh
```

The scripts automatically look for JavaFX in:

- `JAVAFX_HOME`
- `../javafx-sdk-*`
- `~/Desktop/javafx-sdk-*`

## Future Improvements

- Endless survival mode
- Leaderboard system
- Multiplayer support

## Authors

Developed by Farangiz Bekmurodova and Durbek Turaev.
