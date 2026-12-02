package pvz.model.zombie;

import pvz.model.game.GameBoard;

class NormalZombie extends Zombie {

    public NormalZombie(int row) {
        super(row, ZombieType.NORMAL);
    }

    @Override
    public void act(GameBoard board) {
        move();
    }

    @Override
    public void specialAbility(GameBoard board) {
        // Normal zombies have no special spawn ability.
    }
}
