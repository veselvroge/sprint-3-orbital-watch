package campus.desktop;

import campus.arcade.OrbitGame;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

public final class DesktopLauncher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Орбитальный дозор");
        configuration.setWindowedMode(480, 800);
        configuration.setWindowSizeLimits(300, 500, -1, -1);
        configuration.useVsync(true);
        configuration.setForegroundFPS(60);
        new Lwjgl3Application(new OrbitGame(), configuration);
    }
}
