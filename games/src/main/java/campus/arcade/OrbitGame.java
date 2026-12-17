package campus.arcade;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;

import java.util.Arrays;
import java.util.Random;

public final class OrbitGame extends ArcadeGame {
    @Override
    void start() {
        show(new Observatory(this));
    }

    private enum State { MENU, FLIGHT, PAUSE, RESULTS, RECORDS }

    private static final class Observatory extends ArcadeScreen {
        private static final Color MIDNIGHT = Color.valueOf("10172b");
        private static final Color NEBULA = Color.valueOf("19354c");
        private static final Color PANEL = Color.valueOf("111a30ef");
        private static final Color TILE = Color.valueOf("23354c");
        private static final Color LINE = Color.valueOf("405c72");
        private static final Color MUTED = Color.valueOf("b4c6d9");
        private static final Color DEBRIS = Color.valueOf("776d9a");
        private static final Color DEBRIS_EDGE = Color.valueOf("9b8cb6");
        private static final Color DANGER = Color.valueOf("ff8c80");
        private static final Color SHADE = Color.valueOf("0a1021a0");
        private static final Rectangle PRIMARY = new Rectangle(70, 253, 280, 46);
        private static final Rectangle SECONDARY = new Rectangle(70, 194, 280, 44);
        private static final Rectangle AUDIO = new Rectangle(70, 135, 280, 42);
        private static final Rectangle PAUSE = new Rectangle(318, 650, 83, 34);
        private static final Rectangle RECORDS_BACK = new Rectangle(70, 149, 280, 44);
        private static final int RECORD_COUNT = 5;

        private final Preferences preferences;
        private final int[] records = new int[RECORD_COUNT];
        private final Vector2[] stars = new Vector2[61];
        private final Music music;
        private final Sound pulse;
        private final Sound impact;
        private final Sound pickup;
        private State state = State.MENU;
        private OrbitSession flight;
        private boolean playAudio;
        private float time;
        private float accumulator;
        private float targetX = WIDTH / 2;
        private float targetY = 115;
        private float flash;

        Observatory(OrbitGame game) {
            super(game);
            preferences = Gdx.app.getPreferences("campus-orbital-watch");
            playAudio = preferences.getBoolean("audio", true);
            for (int i = 0; i < records.length; i++) {
                records[i] = preferences.getInteger("score-" + i, 0);
            }
            Arrays.sort(records);
            Random random = new Random(231711);
            for (int i = 0; i < stars.length; i++) {
                stars[i] = new Vector2(random.nextFloat() * WIDTH, random.nextFloat() * HEIGHT);
            }
            music = Gdx.audio.newMusic(Gdx.files.internal("sound/orbit.wav"));
            music.setLooping(true);
            music.setVolume(.42f);
            pulse = Gdx.audio.newSound(Gdx.files.internal("sound/pulse.wav"));
            impact = Gdx.audio.newSound(Gdx.files.internal("sound/impact.wav"));
            pickup = Gdx.audio.newSound(Gdx.files.internal("sound/shield.wav"));
        }

        @Override
        public void render(float delta) {
            float frame = Math.min(delta, .08f);
            input(frame);
            if (state != State.PAUSE) {
                time += frame;
            }
            if (state == State.FLIGHT) {
                updateFlight(frame);
            }

            beginFrame(MIDNIGHT);
            fill();
            paintSky();
            if (flight != null) {
                paintFlight();
                paintHud();
            }
            if (state != State.FLIGHT) {
                paintOverlay();
            }
            shapes.end();
            game.batch.begin();
            if (flight != null && state != State.RESULTS) {
                text(game.small, "Счёт  " + flight.score, 32, 673, 135, Align.left, PAPER);
                if (flight.shield) {
                    text(game.small, "Щит", 211, 673, 94, Align.right, MINT);
                }
                buttonText(PAUSE, "Пауза", PAPER);
            }
            if (state != State.FLIGHT) {
                overlayText();
            }
            game.batch.end();
        }

        private void input(float frame) {
            boolean escape = Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                || Gdx.input.isKeyJustPressed(Input.Keys.BACK);
            switch (state) {
                case MENU:
                    if (pressed(PRIMARY) || accept()) {
                        launch();
                    } else if (pressed(SECONDARY) || Gdx.input.isKeyJustPressed(Input.Keys.R)) {
                        setState(State.RECORDS);
                    } else if (pressed(AUDIO) || Gdx.input.isKeyJustPressed(Input.Keys.M)) {
                        toggleAudio();
                    }
                    break;
                case FLIGHT:
                    if (pressed(PAUSE) || escape || Gdx.input.isKeyJustPressed(Input.Keys.P)) {
                        setState(State.PAUSE);
                    } else {
                        steer(frame);
                    }
                    break;
                case PAUSE:
                    if (pressed(PRIMARY) || accept() || escape || Gdx.input.isKeyJustPressed(Input.Keys.P)) {
                        setState(State.FLIGHT);
                    } else if (pressed(SECONDARY)) {
                        clearFlight();
                        setState(State.MENU);
                    } else if (pressed(AUDIO) || Gdx.input.isKeyJustPressed(Input.Keys.M)) {
                        toggleAudio();
                    }
                    break;
                case RESULTS:
                    if (pressed(PRIMARY) || accept()) {
                        launch();
                    } else if (pressed(SECONDARY) || escape) {
                        clearFlight();
                        setState(State.MENU);
                    }
                    break;
                case RECORDS:
                    if (pressed(RECORDS_BACK) || escape || accept()) {
                        setState(State.MENU);
                    }
                    break;
            }
        }

        private void steer(float frame) {
            float movement = 330 * frame;
            if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) {
                targetX -= movement;
            }
            if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) {
                targetX += movement;
            }
            if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) {
                targetY += movement;
            }
            if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) {
                targetY -= movement;
            }
            if (Gdx.input.isTouched()) {
                Vector2 touch = pointer();
                if (touch.x >= 0 && touch.x <= WIDTH && touch.y >= 0 && touch.y < 635) {
                    targetX = touch.x;
                    targetY = touch.y;
                }
            }
            targetX = MathUtils.clamp(targetX, 24, WIDTH - 24);
            targetY = MathUtils.clamp(targetY, 37, 541);
        }

        private void launch() {
            clearFlight();
            flight = new OrbitSession();
            accumulator = 0;
            flash = 0;
            targetX = WIDTH / 2;
            targetY = 115;
            setState(State.FLIGHT);
        }

        private void updateFlight(float frame) {
            flash = Math.max(0, flash - frame);
            accumulator += frame;
            while (accumulator >= OrbitSession.STEP && flight.lives > 0) {
                accumulator -= OrbitSession.STEP;
                flight.step(targetX, targetY);
            }
            if (flight.shot && playAudio) {
                pulse.play(.13f);
            }
            if (flight.collected && playAudio) {
                pickup.play(.52f);
            }
            if (flight.hit) {
                if (playAudio) {
                    impact.play(.27f);
                }
                flash = .10f;
            }
            flight.shot = false;
            flight.collected = false;
            flight.hit = false;
            if (flight.lives == 0) {
                saveScore();
                setState(State.RESULTS);
            }
        }

        private void setState(State newState) {
            state = newState;
            if (state == State.FLIGHT && playAudio) {
                music.play();
            } else {
                music.pause();
            }
        }

        private void toggleAudio() {
            playAudio = !playAudio;
            preferences.putBoolean("audio", playAudio).flush();
        }

        private void saveScore() {
            if (flight.score <= records[0]) {
                return;
            }
            records[0] = flight.score;
            Arrays.sort(records);
            for (int i = 0; i < records.length; i++) {
                preferences.putInteger("score-" + i, records[i]);
            }
            preferences.flush();
        }

        private void paintSky() {
            shapes.rect(0, 0, WIDTH, HEIGHT, MIDNIGHT, MIDNIGHT, NEBULA, NEBULA);
            for (int i = 0; i < stars.length; i++) {
                Vector2 star = stars[i];
                float y = (star.y - time * (16 + i % 3 * 10)) % HEIGHT;
                float size = i % 7 == 0 ? 2 : 1;
                box(star.x, y < 0 ? y + HEIGHT : y, size, size, i % 7 == 0 ? PAPER : LINE);
            }
            if (flight == null) {
                shapes.setColor(NEBULA);
                shapes.circle(210, 551, 79, 58);
                shapes.setColor(TILE);
                shapes.circle(207, 556, 65, 58);
                drawShip(211, 550);
            }
        }

        private void paintFlight() {
            for (OrbitSession.Entity body : flight.objects) {
                float x = body.x();
                float y = body.y();
                switch (body.kind) {
                    case DEBRIS:
                        shapes.setColor(DEBRIS_EDGE);
                        shapes.circle(x, y, body.radius, 6 + body.style);
                        shapes.setColor(DEBRIS);
                        shapes.circle(x - 2, y + 3, body.radius * .77f, 6 + body.style);
                        shapes.setColor(TILE);
                        shapes.circle(x + 2, y - 4, body.radius * .25f, 13);
                        break;
                    case BEAM:
                        box(x - 2, y - 6, 4, 17, MINT);
                        box(x - 1, y + 3, 2, 8, PAPER);
                        break;
                    case SHIELD:
                        shapes.setColor(MINT);
                        shapes.circle(x, y, 13, 6);
                        shapes.setColor(TILE);
                        shapes.circle(x, y, 10, 6);
                        box(x - 2, y - 6, 4, 12, MINT);
                        box(x - 6, y - 2, 12, 4, MINT);
                        break;
                    case SHIP:
                        break;
                }
            }
            if (flight.invulnerability == 0 || (int) (flight.invulnerability * 16) % 2 == 0) {
                drawShip(flight.ship.x(), flight.ship.y());
            }
            if (flash > 0) {
                box(0, 0, 4, HEIGHT, DANGER);
                box(WIDTH - 4, 0, 4, HEIGHT, DANGER);
            }
        }

        private void drawShip(float x, float y) {
            shapes.setColor(GOLD);
            shapes.triangle(x - 6, y - 12, x, y - 23 - MathUtils.sin(time * 25) * 4, x + 6, y - 12);
            shapes.setColor(MINT);
            shapes.triangle(x - 21, y - 12, x, y + 17, x + 21, y - 12);
            shapes.setColor(PAPER);
            shapes.triangle(x - 9, y - 14, x, y + 24, x + 9, y - 14);
            shapes.setColor(NEBULA);
            shapes.ellipse(x - 4, y - 1, 8, 12, 14);
        }

        private void paintHud() {
            if (state == State.RESULTS) {
                return;
            }
            box(18, 650, 293, 34, PANEL);
            panel(PAUSE, TILE);
            for (int i = 0; i < 3; i++) {
                box(154 + i * 19, 663, 13, 8, i < flight.lives ? DANGER : LINE);
            }
        }

        private void paintOverlay() {
            if (flight != null) {
                box(0, 0, WIDTH, HEIGHT, SHADE);
            }
            box(38, 113, 344, 364, PANEL);
            box(38, 475, 344, 2, MINT);
            if (state == State.RECORDS) {
                panel(RECORDS_BACK, TILE);
                for (int i = 0; i < records.length; i++) {
                    box(72, 363 - i * 36, 276, 1, LINE);
                }
            } else {
                panel(PRIMARY, MINT);
                panel(SECONDARY, TILE);
                if (state == State.MENU || state == State.PAUSE) {
                    panel(AUDIO, TILE);
                }
            }
        }

        private void overlayText() {
            switch (state) {
                case MENU:
                    centered(game.large, "Орбитальный дозор", 432, PAPER);
                    centered(game.small, "Уводи корабль от обломков.", 375, MUTED);
                    centered(game.small, "Перетаскивание или WASD / стрелки", 351, MUTED);
                    centered(game.small, "Лазер стреляет автоматически", 327, MUTED);
                    buttonText(PRIMARY, "Начать полёт", INK);
                    buttonText(SECONDARY, "Таблица рекордов", PAPER);
                    break;
                case PAUSE:
                    centered(game.large, "Пауза", 425, PAPER);
                    centered(game.small, "Счёт за полёт: " + flight.score, 361, MUTED);
                    buttonText(PRIMARY, "Продолжить", INK);
                    buttonText(SECONDARY, "Вернуться в меню", PAPER);
                    break;
                case RESULTS:
                    centered(game.large, "Смена окончена", 425, PAPER);
                    centered(game.medium, "Счёт: " + flight.score, 369, MINT);
                    centered(game.small, "Рекорд: " + records[records.length - 1], 333, MUTED);
                    buttonText(PRIMARY, "Новый полёт", INK);
                    buttonText(SECONDARY, "Вернуться в меню", PAPER);
                    break;
                case RECORDS:
                    centered(game.large, "Рекорды", 432, PAPER);
                    for (int i = 0; i < records.length; i++) {
                        int value = records[records.length - 1 - i];
                        float y = 390 - i * 36;
                        text(game.small, Integer.toString(i + 1), 81, y, 80, Align.left, MUTED);
                        text(game.medium, value > 0 ? Integer.toString(value) : "—", 200, y + 3, 139, Align.right, PAPER);
                    }
                    buttonText(RECORDS_BACK, "В меню", PAPER);
                    break;
                case FLIGHT:
                    break;
            }
            if (state == State.MENU || state == State.PAUSE) {
                buttonText(AUDIO, playAudio ? "Звук включён" : "Звук выключен", MUTED);
            }
        }

        private void clearFlight() {
            if (flight != null) {
                flight.close();
                flight = null;
            }
            music.stop();
        }

        @Override
        public void pause() {
            if (state == State.FLIGHT) {
                setState(State.PAUSE);
            }
        }

        @Override
        public void dispose() {
            clearFlight();
            music.dispose();
            pulse.dispose();
            impact.dispose();
            pickup.dispose();
            super.dispose();
        }
    }
}
