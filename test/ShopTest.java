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
            TestSuite.assertFalse(progress.ownsItem("bonus_sun"), "not owned");
        });

        t.test("owned upgrades change the match modifiers", () -> {
            Shop shop = new Shop();
            GameProgress progress = new GameProgress();
            progress.addItem("stronger_pea");
            progress.addItem("longer_cage");

            MatchModifiers modifiers = shop.createModifiers(progress);
            TestSuite.assertEquals(Bullet.DEFAULT_DAMAGE + StrongerPeaUpgrade.EXTRA_DAMAGE, modifiers.getBulletDamage(), "damage");
            TestSuite.assertEquals(15.0, modifiers.getCageTrapSeconds(), 0.0001, "cage seconds");
            TestSuite.assertEquals(0, modifiers.getSunDiscount(PlantType.SUNFLOWER), "no sunflower discount");
        });

        t.test("a mini game is bought with the same buy() as upgrades", () -> {
            Shop shop = new Shop();
            GameProgress progress = new GameProgress();
            MiniGame whack = shop.findMiniGameById("whack_a_zombie").orElseThrow();

            TestSuite.assertEquals(PurchaseResult.NOT_ENOUGH_COINS, shop.buy(whack, progress), "no coins yet");
            progress.addCoins(whack.getPrice());
            TestSuite.assertEquals(PurchaseResult.BOUGHT, shop.buy(whack, progress), "bought");
            TestSuite.assertTrue(progress.ownsItem("whack_a_zombie"), "owned");
            TestSuite.assertEquals(0, progress.getCoins(), "all coins spent");
        });

        t.test("mini game score -> coins (10 points = 1 coin, never negative)", () -> {
            MiniGame whack = new Shop().getMiniGames().get(0);
            TestSuite.assertEquals(12, whack.coinsForScore(125), "125 points");
            TestSuite.assertEquals(0, whack.coinsForScore(-5), "negative score");
        });
    }
}
