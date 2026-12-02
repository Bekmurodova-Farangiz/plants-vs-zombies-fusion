package pvz;

import pvz.util.GameLogger;

public class Main {
    public static void main(String[] args) {
        try {
            GameApp.launch(GameApp.class, args);
        } catch (IllegalStateException exception) {
            GameLogger.error("JavaFX launch failed because the application state was invalid.", exception);
            throw exception;
        } catch (RuntimeException exception) {
            GameLogger.error("Unexpected JavaFX startup failure.", exception);
            throw exception;
        }
    }
}
