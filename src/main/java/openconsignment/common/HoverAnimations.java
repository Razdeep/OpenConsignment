package openconsignment.common;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.util.Duration;

public final class HoverAnimations {
    private static final Duration DURATION = Duration.millis(150);
    private static final double HOVER_SCALE = 1.05;
    private static final Object INSTALLED_KEY = new Object();
    private static final Object ANIMATION_KEY = new Object();

    private HoverAnimations() {}

    /** Event filters cover existing buttons and buttons added by later navigation or dialog skins. */
    public static void install(Parent root) {
        if (root.getProperties().putIfAbsent(INSTALLED_KEY, Boolean.TRUE) != null) {
            return;
        }
        root.addEventFilter(MouseEvent.MOUSE_ENTERED_TARGET, event -> animate(event, true));
        root.addEventFilter(MouseEvent.MOUSE_EXITED_TARGET, event -> animate(event, false));
    }

    private static void animate(MouseEvent event, boolean hovered) {
        if (!(event.getTarget() instanceof Button button)
                || button.scaleXProperty().isBound()
                || button.scaleYProperty().isBound()) {
            return;
        }
        ButtonAnimation animation = (ButtonAnimation)
                button.getProperties().computeIfAbsent(ANIMATION_KEY, ignored -> new ButtonAnimation(button));
        animation.animate(hovered);
    }

    private static final class ButtonAnimation {
        private final Button button;
        private double scaleX;
        private double scaleY;
        private Timeline timeline;
        private boolean expanded;

        private ButtonAnimation(Button button) {
            this.button = button;
            scaleX = button.getScaleX();
            scaleY = button.getScaleY();
            button.hoverProperty().addListener((observable, oldValue, hovered) -> animate(hovered));
            button.disabledProperty().addListener((observable, oldValue, disabled) -> {
                if (disabled) {
                    reset();
                } else {
                    animate(button.isHover());
                }
            });
            button.sceneProperty().addListener((observable, oldValue, scene) -> reset());
            button.visibleProperty().addListener((observable, oldValue, visible) -> {
                if (!visible) {
                    reset();
                }
            });
        }

        private void animate(boolean hovered) {
            if (button.isDisabled()
                    || !button.isVisible()
                    || button.scaleXProperty().isBound()
                    || button.scaleYProperty().isBound()) {
                reset();
                return;
            }
            if (expanded == hovered) {
                return;
            }
            if (hovered && timeline == null) {
                scaleX = button.getScaleX();
                scaleY = button.getScaleY();
            }
            expanded = hovered;
            double currentX = button.getScaleX();
            double currentY = button.getScaleY();
            if (timeline != null) {
                timeline.stop();
            }
            double factor = hovered ? HOVER_SCALE : 1;
            timeline = new Timeline(
                    new KeyFrame(
                            Duration.ZERO,
                            new KeyValue(button.scaleXProperty(), currentX),
                            new KeyValue(button.scaleYProperty(), currentY)),
                    new KeyFrame(
                            DURATION,
                            new KeyValue(button.scaleXProperty(), scaleX * factor, Interpolator.EASE_BOTH),
                            new KeyValue(button.scaleYProperty(), scaleY * factor, Interpolator.EASE_BOTH)));
            timeline.setOnFinished(event -> timeline = null);
            timeline.play();
        }

        private void reset() {
            boolean active = expanded || timeline != null;
            if (timeline != null) {
                timeline.stop();
                timeline = null;
            }
            expanded = false;
            if (active && !button.scaleXProperty().isBound()) {
                button.setScaleX(scaleX);
            }
            if (active && !button.scaleYProperty().isBound()) {
                button.setScaleY(scaleY);
            }
        }
    }
}
