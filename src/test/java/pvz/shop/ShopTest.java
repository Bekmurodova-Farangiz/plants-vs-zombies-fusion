package pvz.shop;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import pvz.minigame.MiniGame;
import pvz.model.entity.Bullet;
import pvz.model.plant.PlantType;
import pvz.persistence.GameProgress;

class ShopTest {

    @Test
    @DisplayName("buying with enough coins works once")
    void buyingWithEnoughCoinsWorksOnce() throws Exception {
        Shop shop = new Shop();
        GameProgress progress = new GameProgress();
        progress.addCoins(100);
        Upgrade upgrade = shop.findById("cheap_sunflower").orElseThrow();

        assertEquals(PurchaseResult.BOUGHT, shop.buy(upgrade, progress), "first buy");
        assertEquals(100 - upgrade.getPrice(), progress.getCoins(), "coins after buying");
        assertEquals(PurchaseResult.ALREADY_OWNED, shop.buy(upgrade, progress), "second buy");
    }

    @Test
    @DisplayName("buying without enough coins changes nothing")
    void buyingWithoutEnoughCoinsChangesNothing() throws Exception {
        Shop shop = new Shop();
        GameProgress progress = new GameProgress();
        progress.addCoins(10);
        Upgrade upgrade = shop.findById("bonus_sun").orElseThrow();

        assertEquals(PurchaseResult.NOT_ENOUGH_COINS, shop.buy(upgrade, progress), "too poor");
        assertEquals(10, progress.getCoins(), "coins unchanged");
        assertFalse(progress.ownsItem("bonus_sun"), "not owned");
    }

    @Test
    @DisplayName("owned upgrades change the match modifiers")
    void ownedUpgradesChangeTheMatchModifiers() throws Exception {
        Shop shop = new Shop();
        GameProgress progress = new GameProgress();
        progress.addItem("stronger_pea");
        progress.addItem("longer_cage");

        MatchModifiers modifiers = shop.createModifiers(progress);
        assertEquals(Bullet.DEFAULT_DAMAGE + StrongerPeaUpgrade.EXTRA_DAMAGE, modifiers.getBulletDamage(), "damage");
        assertEquals(15.0, modifiers.getCageTrapSeconds(), 0.0001, "cage seconds");
        assertEquals(0, modifiers.getSunDiscount(PlantType.SUNFLOWER), "no sunflower discount");
    }

    @Test
    @DisplayName("a mini game is bought with the same buy() as upgrades")
    void miniGameIsBoughtWithTheSameBuyAsUpgrades() throws Exception {
        Shop shop = new Shop();
        GameProgress progress = new GameProgress();
        MiniGame whack = shop.findMiniGameById("whack_a_zombie").orElseThrow();

        assertEquals(PurchaseResult.NOT_ENOUGH_COINS, shop.buy(whack, progress), "no coins yet");
        progress.addCoins(whack.getPrice());
        assertEquals(PurchaseResult.BOUGHT, shop.buy(whack, progress), "bought");
        assertTrue(progress.ownsItem("whack_a_zombie"), "owned");
        assertEquals(0, progress.getCoins(), "all coins spent");
    }

    @Test
    @DisplayName("mini game score -> coins (10 points = 1 coin, never negative)")
    void miniGameScoreIsConvertedToCoins() throws Exception {
        MiniGame whack = new Shop().getMiniGames().get(0);
        assertEquals(12, whack.coinsForScore(125), "125 points");
        assertEquals(0, whack.coinsForScore(-5), "negative score");
    }
}
