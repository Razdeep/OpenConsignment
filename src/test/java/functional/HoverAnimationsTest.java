package functional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.animation.PauseTransition;
import javafx.event.EventType;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javafx.util.Duration;
import openconsignment.common.HoverAnimations;
import openconsignment.common.Utils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

class HoverAnimationsTest extends ApplicationTest {
    private Pane root;
    private Pane emptySpace;
    private Button button;
    private Button card;

    @Override
    public void start(Stage stage) {
        button = new Button("Save");
        button.relocate(40, 50);
        button.setPrefSize(120, 36);
        card = new Button("Bill Entry");
        card.getStyleClass().add("navigation-button");
        card.relocate(250, 50);
        card.setPrefSize(200, 160);
        emptySpace = new Pane();
        emptySpace.relocate(480, 300);
        emptySpace.setPrefSize(100, 60);
        root = new Pane(button, card, emptySpace);
        root.getStylesheets().add(getClass().getResource("/css/main.css").toExternalForm());
        HoverAnimations.install(root);
        stage.setScene(new Scene(root, 600, 400));
        stage.show();
    }

    @BeforeEach
    void movePointerAwayFromButtons() {
        moveTo(emptySpace);
    }

    @Test
    void buttonsAndNavigationCardsAnimateWithoutChangingLayoutOrHandlers() throws Exception {
        AtomicInteger entered = new AtomicInteger();
        AtomicInteger actions = new AtomicInteger();
        for (Button target : List.of(button, card)) {
            double[] dimensions = new double[2];
            interact(() -> {
                dimensions[0] = target.getWidth();
                dimensions[1] = target.getHeight();
                target.setOnMouseEntered(event -> entered.incrementAndGet());
                target.setOnAction(event -> actions.incrementAndGet());
            });
            moveTo(target);
            waitForAnimation();
            interact(() -> {
                assertScale(target, 1.05, 1.05);
                assertEquals(dimensions[0], target.getWidth(), 0.001);
                assertEquals(dimensions[1], target.getHeight(), 0.001);
                target.fire();
            });
            moveTo(emptySpace);
            waitForAnimation();
            interact(() -> assertScale(target, 1, 1));
        }
        assertEquals(2, entered.get());
        assertEquals(2, actions.get());
    }

    @Test
    void rapidHoverReversalsContinueFromCurrentScaleAndDoNotAccumulate() throws Exception {
        interact(() -> {
            HoverAnimations.install(root);
            HoverAnimations.install(root);
            fireHover(button, MouseEvent.MOUSE_ENTERED_TARGET);
        });
        waitForAnimation(Duration.millis(60));
        interact(() -> {
            double currentX = button.getScaleX();
            double currentY = button.getScaleY();
            fireHover(button, MouseEvent.MOUSE_EXITED_TARGET);
            assertScale(button, currentX, currentY);
            fireHover(button, MouseEvent.MOUSE_ENTERED_TARGET);
            assertScale(button, currentX, currentY);
        });
        waitForAnimation();
        interact(() -> {
            assertScale(button, 1.05, 1.05);
            fireHover(button, MouseEvent.MOUSE_EXITED_TARGET);
        });
        waitForAnimation();
        interact(() -> assertScale(button, 1, 1));
    }

    @Test
    void disabledButtonsResetAndDoNotAnimate() throws Exception {
        moveTo(button);
        waitForAnimation();
        interact(() -> {
            assertScale(button, 1.05, 1.05);
            button.setDisable(true);
            assertScale(button, 1, 1);
            fireHover(button, MouseEvent.MOUSE_ENTERED_TARGET);
        });
        waitForAnimation();
        interact(() -> assertScale(button, 1, 1));
    }

    @Test
    void removingAButtonStopsItsAnimationAndPreservesOriginalScale() throws Exception {
        interact(() -> {
            button.setScaleX(1.25);
            button.setScaleY(0.75);
            fireHover(button, MouseEvent.MOUSE_ENTERED_TARGET);
        });
        waitForAnimation();
        interact(() -> {
            assertScale(button, 1.3125, 0.7875);
            fireHover(button, MouseEvent.MOUSE_EXITED_TARGET);
            root.getChildren().remove(button);
            assertScale(button, 1.25, 0.75);
        });
        waitForAnimation();
        interact(() -> {
            assertScale(button, 1.25, 0.75);
            root.getChildren().add(button);
            fireHover(button, MouseEvent.MOUSE_ENTERED_TARGET);
        });
        waitForAnimation();
        interact(() -> assertScale(button, 1.3125, 0.7875));
    }

    @Test
    void buttonsAddedAfterInstallationAlsoAnimate() throws Exception {
        Button dynamic = new Button("New button");
        interact(() -> {
            Pane nested = new Pane(dynamic);
            nested.relocate(40, 250);
            root.getChildren().add(nested);
        });
        moveTo(dynamic);
        waitForAnimation();
        interact(() -> assertScale(dynamic, 1.05, 1.05));
        moveTo(emptySpace);
        waitForAnimation();
        interact(() -> assertScale(dynamic, 1, 1));
    }

    @Test
    void confirmationDialogButtonsAnimate() throws Exception {
        Alert[] dialog = new Alert[1];
        Button[] yes = new Button[1];
        interact(() -> {
            dialog[0] =
                    Utils.createAlert(Alert.AlertType.CONFIRMATION, "Confirm action", ButtonType.YES, ButtonType.NO);
            dialog[0].show();
            yes[0] = (Button) dialog[0].getDialogPane().lookupButton(ButtonType.YES);
        });
        try {
            moveTo(yes[0]);
            waitForAnimation();
            interact(() -> assertScale(yes[0], 1.05, 1.05));
        } finally {
            interact(() -> {
                dialog[0].setResult(ButtonType.NO);
                dialog[0].close();
            });
        }
    }

    private static void fireHover(Button target, EventType<MouseEvent> type) {
        target.fireEvent(new MouseEvent(
                type,
                0,
                0,
                0,
                0,
                MouseButton.NONE,
                0,
                false,
                false,
                false,
                false,
                false,
                false,
                false,
                false,
                false,
                false,
                null));
    }

    private static void assertScale(Button target, double x, double y) {
        assertEquals(x, target.getScaleX(), 0.001);
        assertEquals(y, target.getScaleY(), 0.001);
    }

    private void waitForAnimation() throws InterruptedException {
        waitForAnimation(Duration.millis(300));
    }

    private void waitForAnimation(Duration duration) throws InterruptedException {
        CountDownLatch finished = new CountDownLatch(1);
        interact(() -> {
            PauseTransition pause = new PauseTransition(duration);
            pause.setOnFinished(event -> finished.countDown());
            pause.play();
        });
        assertTrue(finished.await(3, TimeUnit.SECONDS), "Hover animation did not finish");
    }
}
