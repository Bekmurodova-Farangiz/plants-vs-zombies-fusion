import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * The upgrade shop rules: which upgrades exist, buying them with coins,
 * and turning the owned upgrades into MatchModifiers for a match.
 * It has no JavaFX code, so it can be tested without a window (ShopPage is the view).
 */
public final class Shop {

    private final List<Upgrade> upgrades = new ArrayList<>();

    public Shop() {
        // Polymorphism: the list type is the interface, the objects are different classes.
        upgrades.add(new StrongerPeaUpgrade());
        upgrades.add(new CheaperSunflowerUpgrade());
        upgrades.add(new LongerCageUpgrade());
        upgrades.add(new BonusSunUpgrade());
        upgrades.add(new DeepFreezeUpgrade());
    }

    public List<Upgrade> getUpgrades() {
        return Collections.unmodifiableList(upgrades);
    }

    public Optional<Upgrade> findById(String id) {
        for (Upgrade upgrade : upgrades) {
            if (upgrade.getId().equals(id)) {
                return Optional.of(upgrade);
            }
        }
        return Optional.empty();
    }

    public PurchaseResult buy(Upgrade upgrade, GameProgress progress) {
        if (upgrade == null || progress == null) {
            throw new IllegalArgumentException("Upgrade and progress must not be null.");
        }

        if (progress.ownsUpgrade(upgrade.getId())) {
            return PurchaseResult.ALREADY_OWNED;
        }

        if (!progress.spendCoins(upgrade.getPrice())) {
            return PurchaseResult.NOT_ENOUGH_COINS;
        }

        progress.addUpgrade(upgrade.getId());
        return PurchaseResult.BOUGHT;
    }

    /** Builds the values for one match by applying every owned upgrade. */
    public MatchModifiers createModifiers(GameProgress progress) {
        MatchModifiers modifiers = new MatchModifiers();

        for (Upgrade upgrade : upgrades) {
            if (progress != null && progress.ownsUpgrade(upgrade.getId())) {
                upgrade.apply(modifiers); // dynamic binding: each class has its own apply()
            }
        }

        return modifiers;
    }
}
