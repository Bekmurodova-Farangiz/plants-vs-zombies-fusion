package pvz.model.game;

import java.util.ArrayList;
import java.util.List;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import pvz.model.entity.Bullet;
import pvz.model.entity.IceBullet;
import pvz.model.plant.Plant;
import pvz.model.zombie.Zombie;
import pvz.shop.MatchModifiers;
import pvz.util.GameLogger;
import pvz.util.PolymorphismUtils;

/**
 * The fighting: plants shooting, bullets flying and hitting zombies,
 * zombies walking into plants, area damage (the bomb) and a zombie
 * reaching the house (game lost).
 */
final class CombatSystem {

    private static final Duration ZOMBIE_TICK = Duration.millis(50);

    private final GameBoard board;
    private final BoardState state;
    private final MatchModifiers modifiers;

    CombatSystem(GameBoard board, BoardState state, MatchModifiers modifiers) {
        this.board = board;
        this.state = state;
        this.modifiers = modifiers;
    }

    // ---------- plants shooting ----------

    /** Starts the plant's automatic shooting timer (it only shoots when a zombie is in its lane). */
    void startShooting(Plant plant) {
        if (plant == null || plant.isInfected() || plant.getShootingInterval() <= 0 || board.isMatchEnded()) {
            return;
        }
        Timeline shooter = new Timeline(
            new KeyFrame(Duration.seconds(plant.getShootingInterval()), e -> {
                if (board.isMatchEnded() || plant.isDead() || plant.isInfected() || !state.getPlants().contains(plant)) {
                    return;
                }

                if (state.hasZombieInLane(plant.getRow())) {
                    // Dynamic binding: each plant subclass decides what "acting" means.
                    plant.act(board);
                }
            })
        );

        shooter.setCycleCount(Timeline.INDEFINITE);
        plant.setShootingTimeline(shooter);
        shooter.play();
    }

    void fireBulletFromPlant(Plant plant) {
        if (board.isMatchEnded() || plant == null || plant.isInfected()) {
            return;
        }

        fireBullet(bulletXFor(plant), bulletYFor(plant));
    }

    void fireBullet(double bulletX, double bulletY) {
        if (board.isMatchEnded()) {
            return;
        }

        addBullet(new Bullet(bulletX, bulletY, modifiers.getBulletDamage()));
    }

    /** Ice Plant shot: same position as a pea, but an IceBullet that also slows. */
    void fireIceBulletFromPlant(Plant plant) {
        if (board.isMatchEnded() || plant == null || plant.isInfected()) {
            return;
        }

        addBullet(new IceBullet(bulletXFor(plant), bulletYFor(plant),
                modifiers.getBulletDamage(), modifiers.getSlowSeconds()));
    }

    private static double bulletXFor(Plant plant) {
        return plant.getShootOriginX() - (Bullet.WIDTH / 2.0);
    }

    private static double bulletYFor(Plant plant) {
        return plant.getShootOriginY() - (Bullet.HEIGHT / 2.0);
    }

    /** Every kind of bullet enters the board here (one place for the list, the view and the event). */
    private void addBullet(Bullet bullet) {
        if (board.isMatchEnded() || bullet == null) {
            return;
        }

        bullet.getView().setMouseTransparent(true);
        state.getBullets().add(bullet);
        board.addView(bullet.getView());
        board.notifyListeners(GameEventListener::onBulletFired);
    }

    // ---------- bullets flying ----------

    /** One game-loop tick for the bullets: move them, drop the off-screen ones, check hits. */
    void updateBullets() {
        List<Bullet> bullets = state.getBullets();
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet bullet = bullets.get(i);
            bullet.move();

            if (bullet.isOffScreen()) {
                board.removeView(bullet.getView());
                bullets.remove(i);
            }
        }
        checkBulletHits();
    }

    private void checkBulletHits() {
        List<Bullet> bullets = state.getBullets();
        List<Zombie> zombies = state.getZombies();

        // Loop backwards so we can safely remove bullets and zombies while looping.
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet bullet = bullets.get(i);

            for (int j = zombies.size() - 1; j >= 0; j--) {
                Zombie zombie = zombies.get(j);

                if (CollisionSystem.bulletHitsZombie(bullet, zombie)) {
                    // Dynamic binding: a Bullet only damages, an IceBullet also slows.
                    bullet.hit(zombie);

                    board.removeView(bullet.getView());
                    bullets.remove(i);

                    GameLogger.info("Bullet hit zombie!");

                    if (zombie.isDead()) {
                        removeZombieAt(j);
                    }
                    break;
                }
            }
        }
    }

    // ---------- zombies walking ----------

    /** Starts the zombie's own 50 ms timer: status effects, plant contact, moving, reaching the house. */
    void startZombieLoop(Zombie zombie) {
        Timeline timeline = new Timeline(
            new KeyFrame(ZOMBIE_TICK, e -> {
                if (board.isMatchEnded()) {
                    zombie.stopAllActions();
                    return;
                }

                zombie.updateStatusEffects();

                if (zombie.isTrapped()) {
                    return;
                }

                if (touchesPlant(zombie)) {
                    zombie.stopMoving();   // touching a plant -> no movement
                } else {
                    zombie.startMoving();  // not touching -> movement happens
                    zombie.act(board);
                    checkReachedHouse(zombie);
                }
            })
        );

        timeline.setCycleCount(Timeline.INDEFINITE);
        zombie.setMovementTimeline(timeline);
        timeline.play();
    }

    /** True if the zombie is blocked by a plant. Loops over a copy because a plant may die here. */
    private boolean touchesPlant(Zombie zombie) {
        for (Plant plant : new ArrayList<>(state.getPlants())) {
            if (CollisionSystem.zombieTouchesPlant(zombie, plant)) {
                // Dynamic dispatch: each zombie subclass decides what touching a plant means.
                boolean blocked = zombie.onPlantContact(plant);

                if (plant.isDead()) {
                    board.removePlant(plant);
                    zombie.startMoving();
                    GameLogger.info("Plant destroyed by zombie!");
                }
                return blocked;
            }
        }

        return false;
    }

    private void checkReachedHouse(Zombie zombie) {
        if (zombie.getView().getTranslateX() <= 0) {
            board.endGameAsLost();
            GameLogger.info("GAME OVER! A zombie reached the house.");
        }
    }

    // ---------- damage and death ----------

    void damageZombiesInArea(int centerRow, int centerCol, BlastArea blastArea, int damage) {
        List<Zombie> zombies = state.getZombies();

        // 1) collect the zombies inside the blast area
        List<Zombie> hitZombies = new ArrayList<>();
        for (Zombie zombie : zombies) {
            if (blastArea.contains(centerRow, centerCol, zombie.getRow(), CollisionSystem.columnOf(zombie))) {
                hitZombies.add(zombie);
            }
        }

        // 2) damage them all; damageAll only knows the Damageable interface,
        //    dynamic binding runs Zombie's own takeDamage()
        PolymorphismUtils.damageAll(hitZombies, damage);

        // 3) remove the ones that died
        for (Zombie zombie : hitZombies) {
            if (zombie.isDead()) {
                removeZombieAt(zombies.indexOf(zombie));
            }
        }
    }

    private void removeZombieAt(int zombieIndex) {
        Zombie zombie = state.getZombies().remove(zombieIndex);
        zombie.stopAllActions();
        board.removeView(zombie.getView());
        GameLogger.info("Zombie died!");
        board.notifyListeners(listener -> listener.onZombieKilled(zombie));
    }
}
