package campus.arcade;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;

abstract class ArcadeGame extends Game {
    private static final String CYRILLIC =
        "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя—–«»+×←→↑↓";

    SpriteBatch batch;
    BitmapFont small;
    BitmapFont medium;
    BitmapFont large;

    @Override
    public final void create() {
        batch = new SpriteBatch();
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Rubik.ttf"));
        small = generateFont(generator, 15);
        medium = generateFont(generator, 22);
        large = generateFont(generator, 32);
        generator.dispose();
        start();
    }

    private BitmapFont generateFont(FreeTypeFontGenerator generator, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter parameters = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameters.characters = FreeTypeFontGenerator.DEFAULT_CHARS + CYRILLIC;
        parameters.size = size;
        return generator.generateFont(parameters);
    }

    abstract void start();

    final void show(Screen next) {
        Screen previous = getScreen();
        setScreen(next);
        if (previous != null) {
            previous.dispose();
        }
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().dispose();
        }
        small.dispose();
        medium.dispose();
        large.dispose();
        batch.dispose();
    }
}
