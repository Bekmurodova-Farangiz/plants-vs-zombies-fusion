/**
 * The VIEW of a match (MVC): {@code BoardRenderer} draws the model (GameBoard) every frame.
 * Each model object gets a sprite ({@code Sprite<T>}: PlantSprite and its subclasses,
 * ZombieSprite, BulletSprite, SunSprite, WaterDropSprite) that reads the object and shows
 * the right picture, animation and effects. The model never knows about these classes.
 */
package pvz.ui.board;
