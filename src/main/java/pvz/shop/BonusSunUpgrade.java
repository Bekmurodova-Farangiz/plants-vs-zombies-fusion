package pvz.shop;

/** Start every level with more sun. */
class BonusSunUpgrade extends AbstractUpgrade {

    public static final int EXTRA_SUN = 100;

    public BonusSunUpgrade() {
        super("bonus_sun", "Morning Sun", "Start every level with +" + EXTRA_SUN + " sun.", 80);
    }

    @Override
    public void apply(MatchModifiers modifiers) {
        modifiers.addStartingSun(EXTRA_SUN);
    }
}
