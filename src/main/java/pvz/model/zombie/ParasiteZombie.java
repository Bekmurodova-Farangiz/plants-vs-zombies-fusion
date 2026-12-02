package pvz.model.zombie;

import pvz.model.game.GameBoard;
import pvz.model.plant.Plant;
import pvz.util.GameLogger;

class ParasiteZombie extends Zombie {

    public ParasiteZombie(int row) {
        super(row, ZombieType.PARASITE);
        // The parasite is thinner: its body is only 2/3 as wide as its 130 px box.
        setBodyWidth(BODY_SIZE * 2.0 / 3.0);
    }

    @Override
    public void act(GameBoard board) {
        move();
    }

    @Override
    public boolean onPlantContact(Plant plant) {
        // Parasites infect instead of eating, and walk past the plant.
        if (!plant.isInfected()) {
            plant.infect();
            GameLogger.info("Plant infected by parasite zombie!");
        }
        return false;
    }

    @Override
    public void specialAbility(GameBoard board) {
        // Parasite zombies apply their special effect during plant collisions.
    }

    @Override
    public int getScoreValue() {
        return 20;
    }
}
