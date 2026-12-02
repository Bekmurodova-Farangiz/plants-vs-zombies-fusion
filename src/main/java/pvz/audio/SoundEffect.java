package pvz.audio;

/** The sound files in src/assets/sounds (Kenney.nl, CC0 - see CREDITS.txt there). */
public enum SoundEffect {
    SHOOT("shoot.wav"),
    PLANT("plant.wav"),
    ZOMBIE_DIE("zombie_die.wav"),
    WAVE_START("wave_start.wav"),
    WIN("win.wav"),
    LOSE("lose.wav"),
    SHOVEL("shovel.wav"),
    CLICK("click.wav"),
    COIN("coin.wav"),
    WHACK("whack.wav"),
    OOPS("oops.wav");

    private final String fileName;

    SoundEffect(String fileName) {
        this.fileName = fileName;
    }

    public String getResourcePath() {
        return "/assets/sounds/" + fileName;
    }
}
