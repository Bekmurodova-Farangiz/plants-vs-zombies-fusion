package pvz.shop;

/**
 * Shared code for all upgrades: the id, name, description and price fields
 * and their getters. Subclasses only write apply().
 *
 * Interface + abstract class together: the interface is the "contract",
 * the abstract class is a partial implementation to avoid repeating code.
 */
public abstract class AbstractUpgrade implements Upgrade {

    private final String id;
    private final String name;
    private final String description;
    private final int price;

    protected AbstractUpgrade(String id, String name, String description, int price) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Upgrade id must not be blank.");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Upgrade price must not be negative.");
        }

        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
    }

    @Override
    public final String getId() {
        return id;
    }

    @Override
    public final String getName() {
        return name;
    }

    @Override
    public final String getDescription() {
        return description;
    }

    @Override
    public final int getPrice() {
        return price;
    }

    @Override
    public String toString() {
        return name + " (" + price + " coins)";
    }
}
