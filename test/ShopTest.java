public final class ShopTest {

    private ShopTest() {
    }

    public static void run(TestSuite t) {
        t.test("buying with enough coins works once", () -> {
            Shop shop = new Shop();
            GameProgress progress = new GameProgress();
            progress.addCoins(100);
            Upgrade upgrade = shop.findById("cheap_sunflower").orElseThrow();

            TestSuite.assertEquals(PurchaseResult.BOUGHT, shop.buy(upgrade, progress), "first buy");
            TestSuite.assertEquals(100 - upgrade.getPrice(), progress.getCoins(), "coins after buying");
            TestSuite.assertEquals(PurchaseResult.ALREADY_OWNED, shop.buy(upgrade, progress), "second buy");
        });

        t.test("buying without enough coins changes nothing", () -> {
            Shop shop = new Shop();
            GameProgress progress = new GameProgress();
            progress.addCoins(10);
            Upgrade upgrade = shop.findById("bonus_sun").orElseThrow();

            TestSuite.assertEquals(PurchaseResult.NOT_ENOUGH_COINS, shop.buy(upgrade, progress), "too poor");
            TestSuite.assertEquals(10, progress.getCoins(), "coins unchanged");
            TestSuite.assertFalse(progress.ownsUpgrade("bonus_sun"), "not owned");
        });

        t.test("owned upgrades change the match modifiers", () -> {
            Shop shop = new Shop();
            GameProgress progress = new GameProgress();
            progress.addUpgrade("stronger_pea");
            progress.addUpgrade("longer_cage");

            MatchModifiers modifiers = shop.createModifiers(progress);
            TestSuite.assertEquals(Bullet.DEFAULT_DAMAGE + StrongerPeaUpgrade.EXTRA_DAMAGE, modifiers.getBulletDamage(), "damage");
            TestSuite.assertEquals(15.0, modifiers.getCageTrapSeconds(), 0.0001, "cage seconds");
            TestSuite.assertEquals(0, modifiers.getSunDiscount(PlantType.SUNFLOWER), "no sunflower discount");
        });
    }
}
