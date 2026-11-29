/**
 * Something the player can buy in the shop with coins.
 * Every upgrade has a name, a price and an effect on the match.
 *
 * The Shop and the ShopPage only know this interface, never the concrete
 * classes (Dependency Inversion: depend on the abstraction).
 * A new upgrade = a new class + one line in Shop (Open/Closed).
 */
public interface Upgrade {

    /** Unique id used in the save file (must never change). */
    String getId();

    String getName();

    String getDescription();

    int getPrice();

    /** Changes the match values. Called once per match for every owned upgrade. */
    void apply(MatchModifiers modifiers);
}
