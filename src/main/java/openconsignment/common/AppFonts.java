package openconsignment.common;

import java.net.URL;
import java.util.List;
import java.util.Objects;
import javafx.scene.text.Font;

public final class AppFonts {
    private static boolean registered;

    private AppFonts() {}

    /** Register every bundled face before FXML resolves fonts by name. */
    public static synchronized void register() {
        if (registered) {
            return;
        }
        for (String face : List.of("Regular", "Bold", "Italic", "BoldItalic")) {
            String path = "/fonts/inter/Inter-" + face + ".ttf";
            URL resource = Objects.requireNonNull(AppFonts.class.getResource(path), "Missing font: " + path);
            if (Font.loadFont(resource.toExternalForm(), 12) == null) {
                throw new IllegalStateException("Could not load bundled font: " + path);
            }
        }
        registered = true;
    }
}
