/** Sunflowers cost 25 sun less. */
public class CheaperSunflowerUpgrade extends AbstractUpgrade {

    public static final int DISCOUNT = 25;

    public CheaperSunflowerUpgrade() {
        super("cheap_sunflower", "Cheap Sunflowers", "Sunflowers cost " + DISCOUNT + " sun less (50 -> 25).", 40);
    }

    @Override
    public void apply(MatchModifiers modifiers) {
        modifiers.addSunDiscount(PlantType.SUNFLOWER, DISCOUNT);
    }
}
