package campus.arcade;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

abstract class ArcadeScreen extends ScreenAdapter {
    static final float WIDTH = 420;
    static final float HEIGHT = 700;
    static final Color PAPER = Color.valueOf("fff3da");
    static final Color INK = Color.valueOf("161a2c");
    static final Color MINT = Color.valueOf("76e0bc");
    static final Color GOLD = Color.valueOf("ffc675");

    final ArcadeGame game;
    final ShapeRenderer shapes = new ShapeRenderer();
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT);
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector2 pointer = new Vector2();

    ArcadeScreen(ArcadeGame game) {
        this.game = game;
    }

    @Override
    public final void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    final void beginFrame(Color background) {
        ScreenUtils.clear(background);
        viewport.apply();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        game.batch.setProjectionMatrix(viewport.getCamera().combined);
    }

    final void fill() {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
    }

    final void box(float x, float y, float width, float height, Color color) {
        shapes.setColor(color);
        shapes.rect(x, y, width, height);
    }

    final void panel(Rectangle area, Color color) {
        box(area.x, area.y, area.width, area.height, color);
    }

    final void text(BitmapFont font, String content, float x, float y, float width, int alignment, Color color) {
        layout.setText(font, content, color, width, alignment, false);
        font.draw(game.batch, layout, x, y);
    }

    final void centered(BitmapFont font, String content, float y, Color color) {
        text(font, content, 0, y, WIDTH, Align.center, color);
    }

    final void buttonText(Rectangle area, String title, Color color) {
        text(game.small, title, area.x, area.y + area.height / 2 + game.small.getCapHeight() / 2,
            area.width, Align.center, color);
    }

    final Vector2 pointer() {
        return viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
    }

    final boolean pressed(Rectangle area) {
        return Gdx.input.justTouched() && area.contains(pointer());
    }

    final boolean accept() {
        return Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
    }

    @Override
    public void dispose() {
        shapes.dispose();
    }
}
