package pvz.ui.board;

import java.util.function.Function;

import javafx.scene.image.Image;

import pvz.model.plant.Plant;
import pvz.model.plant.PlantType;
import pvz.util.ImageAssets;
import pvz.util.Registry;

/**
 * Factory for plant pictures: which sprite (and which images) each PlantType gets.
 * Same idea as PlantFactory in the model, with our generic Registry:
 * the model's PlantFactory makes the plant, this factory makes its picture.
 */
final class PlantSprites {

    private static final Image[] PEA_FRAMES = ImageAssets.loadAll(
            "/assets/peashooter_animation/peashooter1.png",
            "/assets/peashooter_animation/peashooter2.png",
            "/assets/peashooter_animation/peashooter3.png");
    // After fusion the Pea Shooter is a tank: idle, charging, firing, smoking barrel.
    private static final Image[] PEA_FUSED_FRAMES = ImageAssets.loadAll(
            "/assets/peashooter_fusion_animation/peashooter_fused1.png",
            "/assets/peashooter_fusion_animation/peashooter_fused2.png",
            "/assets/peashooter_fusion_animation/peashooter_fused3.png",
            "/assets/peashooter_fusion_animation/peashooter_fused4.png");
    private static final Image[] ICE_FRAMES = ImageAssets.loadAll(
            "/assets/iceplant_animation/iceplant1.png",
            "/assets/iceplant_animation/iceplant2.png",
            "/assets/iceplant_animation/iceplant3.png");
    private static final Image[] SUNFLOWER_FRAMES = ImageAssets.loadAll(
            "/assets/sunplant_animation/sunflower1.png",
            "/assets/sunplant_animation/sunflower2.png",
            "/assets/sunplant_animation/sunflower3.png",
            "/assets/sunplant_animation/sunflower4.png",
            "/assets/sunplant_animation/sunflower5.png");
    private static final Image SUNFLOWER_FUSED = ImageAssets.load("/assets/sunflower_double.png");
    private static final Image[] WATER_FRAMES = ImageAssets.loadAll(
            "/assets/waterplant1.png",
            "/assets/waterplant2.png",
            "/assets/waterplant3.png",
            "/assets/waterplant4.png");
    private static final Image WALL_IMAGE = ImageAssets.load("/assets/wallplant.png");
    private static final Image BOMB_IMAGE = ImageAssets.load("/assets/bombplant.png");
    private static final Image EXPLOSION_SHEET = ImageAssets.load("/assets/frams.png");

    private static final Registry<PlantType, Function<Plant, PlantSprite>> REGISTRY =
            new Registry<>(PlantType.class, "PlantSprites");

    static {
        REGISTRY.register(PlantType.PEA_SHOOTER, p -> new ShooterPlantSprite(p, PEA_FRAMES, PEA_FUSED_FRAMES));
        REGISTRY.register(PlantType.ICE_PLANT, p -> new ShooterPlantSprite(p, ICE_FRAMES, null));
        REGISTRY.register(PlantType.SUNFLOWER, p -> new SunflowerSprite(p, SUNFLOWER_FRAMES, SUNFLOWER_FUSED));
        REGISTRY.register(PlantType.WATER_PLANT, p -> new LoopingPlantSprite(p, WATER_FRAMES, 0.3));
        REGISTRY.register(PlantType.WALL_PLANT, p -> new StaticPlantSprite(p, WALL_IMAGE));
        REGISTRY.register(PlantType.BOMB_PLANT, p -> new BombPlantSprite(p, BOMB_IMAGE, EXPLOSION_SHEET));
    }

    private PlantSprites() {
    }

    static PlantSprite create(Plant plant) {
        return REGISTRY.get(plant.getType()).apply(plant);
    }
}
