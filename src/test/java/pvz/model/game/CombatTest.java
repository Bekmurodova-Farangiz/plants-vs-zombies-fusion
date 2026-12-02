package pvz.model.game;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pvz.model.plant.Plant;
import pvz.model.plant.PlantType;
import pvz.model.zombie.Zombie;
import pvz.model.zombie.ZombieType;

import static org.junit.jupiter.api.Assertions.*;

/** Shooting, eating, blocking, infecting, freezing, the bomb, and losing (CombatSystem). */
class CombatTest {

    @Test
    @DisplayName("a Pea Shooter only shoots when a zombie is in its lane")
    void shootsOnlyWithZombieInLane() {
        GameBoard board = Boards.simple();
        board.placePlant(PlantType.PEA_SHOOTER, 2, 0);

        board.update(3.0);
        assertTrue(board.getBullets().isEmpty(), "empty lane: no shots");

        board.spawnZombie(ZombieType.TANK, 2);
        board.update(2.5);
        assertFalse(board.getBullets().isEmpty(), "zombie in the lane: it shoots");
    }

    @Test
    @DisplayName("a pea hits the zombie in its lane for 10 damage and disappears")
    void peaDamagesZombie() {
        GameBoard board = Boards.simple();
        board.placePlant(PlantType.PEA_SHOOTER, 2, 0);
        Zombie zombie = Boards.at(board.spawnZombie(ZombieType.NORMAL, 2), 600);

        board.update(6.5);   // first pea hits at about 5.9 s, the second one later

        assertEquals(90, zombie.getHealth());
        assertEquals(1, board.getBullets().size(), "the first pea is gone, the second is flying");
    }

    @Test
    @DisplayName("a zombie eats a plant: the plant is removed and the zombie walks on")
    void zombieEatsPlant() {
        GameBoard board = Boards.simple();
        Boards.EventLog log = new Boards.EventLog();
        board.addGameEventListener(log);
        board.placePlant(PlantType.SUNFLOWER, 2, 5);
        Zombie zombie = Boards.at(board.spawnZombie(ZombieType.NORMAL, 2), Boards.columnX(5) + 20);

        board.update(5.5);   // 100 health, 1 damage per step = 5 s

        assertTrue(board.getPlantsSnapshot().isEmpty(), "eaten");
        assertTrue(log.events.contains("removed SUNFLOWER"));
        double x = zombie.getX();
        board.update(1.0);
        assertTrue(zombie.getX() < x, "walks again");
    }

    @Test
    @DisplayName("a plant blocks the zombie while it is being eaten")
    void plantBlocksZombie() {
        GameBoard board = Boards.simple();
        board.placePlant(PlantType.WALL_PLANT, 2, 5);
        Zombie zombie = Boards.at(board.spawnZombie(ZombieType.NORMAL, 2), Boards.columnX(5) + 20);
        double x = zombie.getX();

        board.update(2.0);

        assertEquals(x, zombie.getX(), "did not move");
    }

    @Test
    @DisplayName("a parasite infects a plant and walks past it; the infected plant stops shooting")
    void parasiteInfects() {
        GameBoard board = Boards.simple();
        Plant plant = board.placePlant(PlantType.PEA_SHOOTER, 3, 3);
        Zombie parasite = Boards.at(board.spawnZombie(ZombieType.PARASITE, 3), Boards.columnX(3) + 20);
        double x = parasite.getX();

        board.update(5.0);

        assertTrue(plant.isInfected());
        assertTrue(parasite.getX() < x, "not blocked");
        assertTrue(board.getBullets().isEmpty(), "an infected plant does not shoot");
    }

    @Test
    @DisplayName("an ice pea damages AND slows: the zombie walks at half speed")
    void icePeaSlows() {
        GameBoard board = Boards.simple();
        board.placePlant(PlantType.ICE_PLANT, 2, 0);
        Zombie zombie = Boards.at(board.spawnZombie(ZombieType.NORMAL, 2), 600);

        board.update(5.6);   // the first ice pea hits at about 5.5 s

        assertEquals(90, zombie.getHealth());
        assertTrue(zombie.isSlowed());
        double x = zombie.getX();
        board.update(1.0);
        assertEquals(10.0, x - zombie.getX(), 1e-6, "10 px in 1 s instead of 20");
    }

    @Test
    @DisplayName("the bomb waits 2 s, then hits every zombie in the 3x3 square for 150")
    void bombHitsThreeByThree() {
        GameBoard board = Boards.simple();
        Zombie inside = Boards.at(board.spawnZombie(ZombieType.TANK, 1), Boards.columnX(8));   // row above
        Zombie outside = Boards.at(board.spawnZombie(ZombieType.TANK, 4), Boards.columnX(8));  // 2 rows below
        board.placePlant(PlantType.BOMB_PLANT, 2, 8);

        board.update(1.95);
        assertEquals(250, inside.getHealth(), "the fuse is still burning");
        board.update(0.05);
        assertEquals(100, inside.getHealth(), "inside the blast");
        assertEquals(250, outside.getHealth(), "outside the blast");

        board.update(0.3);
        assertTrue(board.getPlantsSnapshot().isEmpty(), "the bomb is gone after the explosion");
    }

    @Test
    @DisplayName("a zombie reaching the house loses the game; then nothing moves any more")
    void zombieReachesHouse() {
        GameBoard board = Boards.simple();
        Boards.EventLog log = new Boards.EventLog();
        board.addGameEventListener(log);
        Zombie zombie = Boards.at(board.spawnZombie(ZombieType.NORMAL, 0), 1);

        board.update(0.1);

        assertTrue(board.isGameOver());
        assertEquals(List.of("lost"), log.events);
        double x = zombie.getX();
        board.update(5.0);
        assertEquals(x, zombie.getX(), "the match is over");
    }

    @Test
    @DisplayName("killing a zombie gives points (ScoreTracker listens to the board)")
    void killingGivesPoints() {
        GameBoard board = Boards.simple();
        ScoreTracker score = new ScoreTracker();
        board.addGameEventListener(score);
        board.spawnZombie(ZombieType.FAST, 2);

        Boards.killAllZombies(board);

        assertEquals(1, score.getZombiesKilled());
        assertTrue(score.getScore() > 0);
    }

    @Test
    @DisplayName("the Jumper jumps over the first plant instead of eating it")
    void jumperJumpsOverFirstPlant() {
        GameBoard board = Boards.simple();
        Plant wall = board.placePlant(PlantType.WALL_PLANT, 2, 5);
        Zombie jumper = Boards.at(board.spawnZombie(ZombieType.JUMPER, 2), wall.getRight() - 10);

        board.update(1.5);

        assertTrue(jumper.getBodyRight() < wall.getLeft(), "landed behind the plant");
        assertEquals(250, wall.getHealth(), "not bitten");
    }

    @Test
    @DisplayName("the Healer heals damaged zombies near it in its lane every 3 s")
    void healerHeals() {
        GameBoard board = Boards.simple();
        Zombie hurt = Boards.at(board.spawnZombie(ZombieType.NORMAL, 1), 900);
        hurt.takeDamage(50);
        Boards.at(board.spawnZombie(ZombieType.HEALER, 1), 1000);

        board.update(2.9);
        assertEquals(50, hurt.getHealth(), "not yet");
        board.update(0.4);
        assertEquals(70, hurt.getHealth(), "+20");
        assertTrue(hurt.getHealGlow() > 0, "the healed zombie glows (for the sprite)");
    }

    @Test
    @DisplayName("the Summon Captain calls 4 zombies after 10 s (only 3 in the top row)")
    void summonerCallsZombies() {
        GameBoard board = Boards.simple();
        board.spawnZombie(ZombieType.SUMMONER, 2);
        board.update(9.9);
        assertEquals(1, board.getZombiesSnapshot().size());
        board.update(0.2);
        assertEquals(5, board.getZombiesSnapshot().size());

        GameBoard top = Boards.simple();
        top.spawnZombie(ZombieType.SUMMONER, 0);
        top.update(10.1);
        assertEquals(4, top.getZombiesSnapshot().size(), "no row above the top row");
    }
}
