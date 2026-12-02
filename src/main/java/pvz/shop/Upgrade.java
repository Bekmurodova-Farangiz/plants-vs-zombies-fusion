package pvz.shop;

/**
 * An upgrade bought in the shop: it changes the numbers of every match.
 * It IS a Purchasable (interface inheritance: Upgrade extends Purchasable),
 * and adds one thing of its own: apply().
 *
 * A new upgrade = a new class + one line in Shop (Open/Closed).
 */
public interface Upgrade extends Purchasable {

    /** Changes the match values. Called once per match for every owned upgrade. */
    void apply(MatchModifiers modifiers);
}
