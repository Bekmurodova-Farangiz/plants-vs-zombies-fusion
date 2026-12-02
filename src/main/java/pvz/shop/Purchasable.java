package pvz.shop;

/**
 * Anything the player can buy in the shop with coins.
 * Upgrades and mini games are very different things, but the Shop only needs
 * these four methods to sell them, so it works with both (polymorphism through an interface).
 */
public interface Purchasable {

    /** Unique id used in the save file (must never change). */
    String getId();

    String getName();

    String getDescription();

    int getPrice();
}
