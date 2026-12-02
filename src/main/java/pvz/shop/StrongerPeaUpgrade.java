package pvz.shop;

/** Every pea (normal and ice) does +5 damage. */
class StrongerPeaUpgrade extends AbstractUpgrade {

    public static final int EXTRA_DAMAGE = 5;

    public StrongerPeaUpgrade() {
        super("stronger_pea", "Sharp Peas", "All peas do +" + EXTRA_DAMAGE + " damage (10 -> 15).", 60);
    }

    @Override
    public void apply(MatchModifiers modifiers) {
        modifiers.addBulletDamage(EXTRA_DAMAGE);
    }
}
