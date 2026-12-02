package pvz.shop;

/** Ice peas freeze zombies for longer. */
class DeepFreezeUpgrade extends AbstractUpgrade {

    public static final double EXTRA_SECONDS = 2.0;

    public DeepFreezeUpgrade() {
        super("deep_freeze", "Deep Freeze", "Ice peas slow zombies 2 seconds longer (3 s -> 5 s).", 70);
    }

    @Override
    public void apply(MatchModifiers modifiers) {
        modifiers.addSlowSeconds(EXTRA_SECONDS);
    }
}
