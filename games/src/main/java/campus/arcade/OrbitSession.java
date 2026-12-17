package campus.arcade;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.CircleShape;
import com.badlogic.gdx.physics.box2d.Contact;
import com.badlogic.gdx.physics.box2d.ContactImpulse;
import com.badlogic.gdx.physics.box2d.ContactListener;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.physics.box2d.Manifold;
import com.badlogic.gdx.physics.box2d.World;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

final class OrbitSession implements AutoCloseable, ContactListener {
    static final float UNIT = 45;
    static final float STEP = 1f / 120f;
    private static final int SHIP = 1;
    private static final int ROCK = 2;
    private static final int LASER = 4;
    private static final int BONUS = 8;
    private static final int WIDTH = (int) ArcadeScreen.WIDTH;
    private static final int HEIGHT = (int) ArcadeScreen.HEIGHT;

    enum Kind {
        SHIP(OrbitSession.SHIP, ROCK | BONUS),
        DEBRIS(ROCK, OrbitSession.SHIP | LASER),
        BEAM(LASER, ROCK),
        SHIELD(BONUS, OrbitSession.SHIP);

        final short filter;
        final short mask;

        Kind(int filter, int mask) {
            this.filter = (short) filter;
            this.mask = (short) mask;
        }
    }

    static final class Entity {
        final Kind kind;
        final Body body;
        final float radius;
        final int style;
        boolean removed;

        Entity(Kind kind, Body body, float radius, int style) {
            this.kind = kind;
            this.body = body;
            this.radius = radius;
            this.style = style;
        }

        float x() { return body.getPosition().x * UNIT; }
        float y() { return body.getPosition().y * UNIT; }
    }

    private final World world = new World(new Vector2(), true);
    private final Random random = new Random();
    final List<Entity> objects = new ArrayList<>();
    final Entity ship;
    float time;
    float invulnerability;
    int lives = 3;
    int score;
    boolean shield;
    boolean hit;
    boolean shot;
    boolean collected;
    private float wave = .35f;
    private float cooldown;
    private float bonusTime = 14;

    OrbitSession() {
        world.setContactListener(this);
        ship = create(Kind.SHIP, WIDTH / 2f, 115, 15, 0, 0);
    }

    void step(float x, float y) {
        time += STEP;
        invulnerability = Math.max(0, invulnerability - STEP);
        ship.body.setLinearVelocity(
            MathUtils.clamp((x - ship.x()) * 12 / UNIT, -9, 9),
            MathUtils.clamp((y - ship.y()) * 12 / UNIT, -9, 9));

        cooldown -= STEP;
        if (cooldown <= 0) {
            cooldown += .28f;
            create(Kind.BEAM, ship.x(), ship.y() + 21, 4, 0, 610);
            shot = true;
        }
        wave -= STEP;
        if (wave <= 0) {
            wave += Math.max(.39f, .98f - time * .009f);
            float radius = 15 + random.nextInt(14);
            float xSpawn = 30 + random.nextFloat() * (WIDTH - 60);
            create(Kind.DEBRIS, xSpawn, HEIGHT + 31, radius, 0,
                -Math.min(290, 133 + time * 2.3f + random.nextFloat() * 48));
        }
        bonusTime -= STEP;
        if (bonusTime <= 0) {
            bonusTime += 14;
            create(Kind.SHIELD, 55 + random.nextFloat() * (WIDTH - 110), HEIGHT + 20, 12, 0, -117);
        }

        world.step(STEP, 6, 2);
        for (Iterator<Entity> iterator = objects.iterator(); iterator.hasNext();) {
            Entity entity = iterator.next();
            // Contact callbacks run while Box2D locks the world.
            if (entity.removed || entity.y() < -40 || entity.y() > HEIGHT + 65) {
                world.destroyBody(entity.body);
                iterator.remove();
            }
        }
    }

    private Entity create(Kind kind, float x, float y, float radius, float vx, float vy) {
        BodyDef definition = new BodyDef();
        definition.type = BodyDef.BodyType.DynamicBody;
        definition.position.set(x / UNIT, y / UNIT);
        definition.linearVelocity.set(vx / UNIT, vy / UNIT);
        definition.bullet = kind == Kind.BEAM;
        definition.allowSleep = false;
        Body body = world.createBody(definition);

        CircleShape circle = new CircleShape();
        circle.setRadius(radius / UNIT);
        FixtureDef fixture = new FixtureDef();
        fixture.shape = circle;
        fixture.isSensor = true;
        fixture.filter.categoryBits = kind.filter;
        fixture.filter.maskBits = kind.mask;
        body.createFixture(fixture);
        circle.dispose();

        Entity entity = new Entity(kind, body, radius, random.nextInt(5));
        body.setUserData(entity);
        if (kind != Kind.SHIP) {
            objects.add(entity);
        }
        return entity;
    }

    @Override
    public void beginContact(Contact contact) {
        Entity a = (Entity) contact.getFixtureA().getBody().getUserData();
        Entity b = (Entity) contact.getFixtureB().getBody().getUserData();
        if (a.removed || b.removed || lives == 0) {
            return;
        }
        if (a.kind == Kind.BEAM || b.kind == Kind.BEAM) {
            a.removed = true;
            b.removed = true;
            score += 100;
            hit = true;
            return;
        }

        Entity obstacle = a.kind == Kind.SHIP ? b : a;
        obstacle.removed = true;
        if (obstacle.kind == Kind.SHIELD) {
            shield = true;
            collected = true;
            return;
        }
        if (invulnerability <= 0) {
            if (shield) {
                shield = false;
            } else {
                lives--;
            }
            invulnerability = .85f;
            hit = true;
        }
    }

    @Override public void endContact(Contact contact) { }
    @Override public void preSolve(Contact contact, Manifold previous) { }
    @Override public void postSolve(Contact contact, ContactImpulse impulse) { }

    @Override
    public void close() {
        objects.clear();
        world.dispose();
    }
}
