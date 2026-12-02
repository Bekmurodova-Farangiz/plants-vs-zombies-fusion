package pvz.shop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import pvz.minigame.MiniGame;
import pvz.minigame.SunCatcherGame;
import pvz.minigame.WhackAZombieGame;
import pvz.persistence.GameProgress;

/**
 * The shop rules: what can be bought (upgrades AND mini games), buying with coins,
 * and turning the owned upgrades into MatchModifiers for a match.
 * It has no JavaFX code, so it can be tested without a window (ShopPage is the view).
 * The concrete upgrade classes are package-private: other packages only see Upgrade / Purchasable.
 */
public final class Shop {

    private final List<Upgrade> upgrades = new ArrayList<>();
    private final List<MiniGame> miniGames = new ArrayList<>();

    public Shop() {
        // Polymorphism: the list type is the interface, the objects are different classes.
        upgrades.add(new StrongerPeaUpgrade());
        upgrades.add(new CheaperSunflowerUpgrade());
        upgrades.add(new LongerCageUpgrade());
        upgrades.add(new BonusSunUpgrade());
        upgrades.add(new DeepFreezeUpgrade());

        // A new mini game = a new MiniGame subclass + one line here.
        miniGames.add(new WhackAZombieGame());
        miniGames.add(new SunCatcherGame());
    }

    public List<MiniGame> getMiniGames() {
        return Collections.unmodifiableList(miniGames);
    }

    public List<Upgrade> getUpgrades() {
        return Collections.unmodifiableList(upgrades);
    }

    public Optional<MiniGame> findMiniGameById(String id) {
        for (MiniGame game : miniGames) {
            if (game.getId().equals(id)) {
                return Optional.of(game);
            }
        }
        return Optional.empty();
    }

    public Optional<Upgrade> findById(String id) {
        for (Upgrade upgrade : upgrades) {
            if (upgrade.getId().equals(id)) {
                return Optional.of(upgrade);
            }
        }
        return Optional.empty();
    }

    /**
     * Buys anything Purchasable: the same code sells an Upgrade or a MiniGame
     * (the parameter type is the interface, so both are accepted).
     */
    public PurchaseResult buy(Purchasable item, GameProgress progress) {
        if (item == null || progress == null) {
            throw new IllegalArgumentException("Item and progress must not be null.");
        }

        if (progress.ownsItem(item.getId())) {
            return PurchaseResult.ALREADY_OWNED;
        }

        if (!progress.spendCoins(item.getPrice())) {
            return PurchaseResult.NOT_ENOUGH_COINS;
        }

        progress.addItem(item.getId());
        return PurchaseResult.BOUGHT;
    }

    /** Builds the values for one match by applying every owned upgrade. */
    public MatchModifiers createModifiers(GameProgress progress) {
        MatchModifiers modifiers = new MatchModifiers();

        for (Upgrade upgrade : upgrades) {
            if (progress != null && progress.ownsItem(upgrade.getId())) {
                upgrade.apply(modifiers); // dynamic binding: each class has its own apply()
            }
        }

        return modifiers;
    }
}
