import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * The upgrade shop screen (VIEW only). The rules (price, owned, coins) are in Shop
 * and GameProgress; this page just shows them and calls shop.buy(...).
 */
public class ShopPage extends VBox {

    private static final String ROW_STYLE =
            "-fx-background-color: rgba(20,20,20,0.70); -fx-background-radius: 16;" +
            "-fx-border-color: rgba(255,230,120,0.45); -fx-border-radius: 16; -fx-border-width: 2;";

    private final Shop shop;
    private final GameProgress progress;
    private final Label coinsLabel;
    private final Label messageLabel;
    private final VBox rows;
    private final Button backButton;
    private Runnable onPurchase;

    public ShopPage(Shop shop, GameProgress progress) {
        this.shop = shop;
        this.progress = progress;

        Label title = new Label("Upgrade Shop");
        title.setStyle(
                "-fx-font-size: 42px; -fx-font-weight: bold;" +
                "-fx-text-fill: linear-gradient(to bottom, #fff8c6, #f4d95e);" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.75), 16, 0.35, 0, 5);"
        );

        coinsLabel = new Label();
        coinsLabel.setStyle(
                "-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #ffe066;" +
                "-fx-background-color: rgba(0,0,0,0.55); -fx-background-radius: 12; -fx-padding: 6 18 6 18;"
        );

        messageLabel = new Label("Win levels to earn coins. Upgrades work in every level.");
        messageLabel.setStyle("-fx-font-size: 17px; -fx-text-fill: white;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.8), 6, 0.4, 0, 2);");

        rows = new VBox(12);
        rows.setAlignment(Pos.CENTER);
        rows.setMaxWidth(900);

        backButton = MenuPage.createTextMenuButton("Back");

        setAlignment(Pos.CENTER);
        setSpacing(18);
        setPrefSize(1600, 900);
        setMaxSize(1600, 900);
        getChildren().addAll(title, coinsLabel, rows, messageLabel, backButton);

        refresh();
    }

    public Button getBackButton() {
        return backButton;
    }

    /** Called after a successful purchase (GameApp uses it to play a sound). */
    public void setOnPurchase(Runnable onPurchase) {
        this.onPurchase = onPurchase;
    }

    public void refresh() {
        coinsLabel.setText("Coins: " + progress.getCoins());
        rows.getChildren().clear();

        // Polymorphism: every row is built from the Upgrade interface only.
        for (Upgrade upgrade : shop.getUpgrades()) {
            rows.getChildren().add(createRow(upgrade));
        }
    }

    private HBox createRow(Upgrade upgrade) {
        Label name = new Label(upgrade.getName());
        name.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #ffe680;");

        Label description = new Label(upgrade.getDescription());
        description.setStyle("-fx-font-size: 16px; -fx-text-fill: white;");

        VBox text = new VBox(2, name, description);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        boolean owned = progress.ownsUpgrade(upgrade.getId());
        Button buyButton = new Button(owned ? "Owned" : "Buy - " + upgrade.getPrice());
        buyButton.setDisable(owned);
        buyButton.setFocusTraversable(false);
        buyButton.setPrefWidth(150);
        buyButton.setStyle(
                "-fx-font-size: 18px; -fx-font-weight: bold; -fx-background-radius: 12;" +
                (owned ? "-fx-background-color: #6fae5a; -fx-text-fill: white;"
                       : "-fx-background-color: #f2d25c; -fx-text-fill: #1f1605;")
        );
        buyButton.setOnAction(e -> buy(upgrade));

        HBox row = new HBox(16, text, spacer, buyButton);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 18, 12, 18));
        row.setPrefWidth(880);
        row.setStyle(ROW_STYLE);
        return row;
    }

    private void buy(Upgrade upgrade) {
        PurchaseResult result = shop.buy(upgrade, progress);

        switch (result) {
            case BOUGHT:
                messageLabel.setText("Bought " + upgrade.getName() + "!");
                if (onPurchase != null) {
                    onPurchase.run();
                }
                break;
            case ALREADY_OWNED:
                messageLabel.setText("You already own " + upgrade.getName() + ".");
                break;
            case NOT_ENOUGH_COINS:
            default:
                messageLabel.setText("Not enough coins for " + upgrade.getName() + ".");
                break;
        }

        refresh();
    }
}
