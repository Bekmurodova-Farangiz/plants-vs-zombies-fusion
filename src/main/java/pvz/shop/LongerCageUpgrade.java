package pvz.shop;

/** The cage keeps a zombie trapped 5 seconds longer. */
class LongerCageUpgrade extends AbstractUpgrade {

    public static final double EXTRA_SECONDS = 5.0;

    public LongerCageUpgrade() {
        super("longer_cage", "Strong Cage", "The cage holds a zombie 5 seconds longer (10 s -> 15 s).", 50);
    }

    @Override
    public void apply(MatchModifiers modifiers) {
        modifiers.addCageSeconds(EXTRA_SECONDS);
    }
}
