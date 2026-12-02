package pvz.model.game;

import pvz.model.zombie.Zombie;

/**
 * Counts the score of one match by LISTENING to the board (Observer pattern).
 * GameBoard never calls ScoreTracker directly; it only says "a zombie was killed"
 * to all its listeners, and this is one of them.
 */
public final class ScoreTracker implements GameEventListener {

    public static final int SUN_BONUS_DIVISOR = 5;

    private int killPoints;
    private int zombiesKilled;

    @Override
    public void onZombieKilled(Zombie zombie) {
        zombiesKilled++;
        killPoints += zombie.getScoreValue(); // dynamic binding: each zombie type is worth different points
    }

    public int getZombiesKilled() {
        return zombiesKilled;
    }

    /** Score during the match: only the kills. */
    public int getScore() {
        return killPoints;
    }

    /** Final score after a win: kills + a bonus for the sun the player did not spend. */
    public int getFinalScore(int sunLeft) {
        return killPoints + Math.max(0, sunLeft) / SUN_BONUS_DIVISOR;
    }
}
