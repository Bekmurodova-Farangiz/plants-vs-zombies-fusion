package pvz.ui;

import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import pvz.persistence.GameProgress;
import pvz.shop.Purchasable;
import pvz.shop.PurchaseResult;
import pvz.shop.Shop;

/**
 * The shop screen (VIEW only), with two tabs: Upgrades and Mini Games.
 * The rules (price, owned, coins) are in Shop and GameProgress; this page just
 * shows them and calls shop.buy(...).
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
    private final Button upgradesTab;
    private final Button miniGamesTab;
    private boolean showingMiniGames;

    public ShopPage(Shop shop, GameProgress progress) {
        this.shop = shop;
        this.progress = progress;

        Label title = new Label("Shop");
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

        messageLabel = new Label("Win levels to earn coins. Spend them on upgrades or new mini games.");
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
        upgradesTab = createTabButton("Upgrades");
        miniGamesTab = createTabButton("Mini Games");
        upgradesTab.setOnAction(e -> showTab(false));
        miniGamesTab.setOnAction(e -> showTab(true));
        HBox tabs = new HBox(12, upgradesTab, miniGamesTab);
        tabs.setAlignment(Pos.CENTER);

        getChildren().addAll(title, coinsLabel, tabs, rows, messageLabel, backButton);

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

        // Polymorphism: one createRow(Purchasable) builds rows for upgrades AND mini games.
        List<? extends Purchasable> items = showingMiniGames ? shop.getMiniGames() : shop.getUpgrades();
        for (Purchasable item : items) {
            rows.getChildren().add(createRow(item));
        }

        upgradesTab.setStyle(tabStyle(!showingMiniGames));
        miniGamesTab.setStyle(tabStyle(showingMiniGames));
    }

    private HBox createRow(Purchasable item) {
        Label name = new Label(item.getName());
        name.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #ffe680;");

        Label description = new Label(item.getDescription());
        description.setStyle("-fx-font-size: 16px; -fx-text-fill: white;");
        description.setWrapText(true);
        description.setMaxWidth(620);

        VBox text = new VBox(2, name, description);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        boolean owned = progress.ownsItem(item.getId());
        Button buyButton = new Button(owned ? "Owned" : "Buy - " + item.getPrice());
        buyButton.setDisable(owned);
        buyButton.setFocusTraversable(false);
        buyButton.setPrefWidth(150);
        buyButton.setMinWidth(150);
        buyButton.setStyle(
                "-fx-font-size: 18px; -fx-font-weight: bold; -fx-background-radius: 12;" +
                (owned ? "-fx-background-color: #6fae5a; -fx-text-fill: white;"
                       : "-fx-background-color: #f2d25c; -fx-text-fill: #1f1605;")
        );
        buyButton.setOnAction(e -> buy(item));

        HBox row = new HBox(16, text, spacer, buyButton);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 18, 12, 18));
        row.setPrefWidth(880);
        row.setStyle(ROW_STYLE);
        return row;
    }

    private void buy(Purchasable item) {
        PurchaseResult result = shop.buy(item, progress);

        switch (result) {
            case BOUGHT:
                messageLabel.setText("Bought " + item.getName() + "!");
                if (onPurchase != null) {
                    onPurchase.run();
                }
                break;
            case ALREADY_OWNED:
                messageLabel.setText("You already own " + item.getName() + ".");
                break;
            case NOT_ENOUGH_COINS:
            default:
                messageLabel.setText("Not enough coins for " + item.getName() + ".");
                break;
        }

        refresh();
    }

    /** Shows the upgrades (false) or the mini games (true). */
    public void showTab(boolean miniGames) {
        showingMiniGames = miniGames;
        refresh();
    }

    private static Button createTabButton(String text) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setPrefWidth(180);
        return button;
    }

    private static String tabStyle(boolean active) {
        return "-fx-font-size: 20px; -fx-font-weight: bold; -fx-background-radius: 12; -fx-padding: 8 20 8 20;"
                + (active ? "-fx-background-color: #f2d25c; -fx-text-fill: #1f1605;"
                          : "-fx-background-color: rgba(0,0,0,0.55); -fx-text-fill: #f2d25c;");
    }
}
