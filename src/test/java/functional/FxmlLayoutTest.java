package functional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.lang.reflect.Constructor;
import java.util.List;
import java.util.Map;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Labeled;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import openconsignment.common.AppFonts;
import openconsignment.common.Utils;
import openconsignment.model.CollectionItem;
import openconsignment.model.PaymentItem;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

class FxmlLayoutTest extends ApplicationTest {
    private Stage stage;

    @Override
    public void start(Stage stage) {
        AppFonts.register();
        this.stage = stage;
        stage.setScene(new Scene(new Pane(), 1100, 700));
        stage.show();
    }

    @Test
    void allScreensLoadWithTheirControllers() {
        List<String> screens = List.of(
                "Main.fxml",
                "WelcomeScreen.fxml",
                "entry/Input.fxml",
                "entry/BillEntry.fxml",
                "entry/CollectionEntry.fxml",
                "entry/PaymentEntry.fxml",
                "master/Master.fxml",
                "master/MasterBuyer.fxml",
                "master/MasterSupplier.fxml",
                "master/MasterTransport.fxml",
                "report/Report.fxml",
                "report/BuyerLedger.fxml",
                "report/SupplierLedger.fxml",
                "report/TransportLedger.fxml",
                "history/BillHistory.fxml",
                "history/CollectionHistory.fxml",
                "history/PaymentHistory.fxml");
        interact(() -> {
            for (String screen : screens) {
                try {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/" + screen));
                    loader.setControllerFactory(FxmlLayoutTest::controllerWithMockDependencies);
                    Parent root = loader.load();
                    stage.getScene().setRoot(root);
                    root.applyCss();
                    root.layout();
                    // Control skins can create editor nodes during their first layout.
                    root.applyCss();
                    root.layout();
                    assertInterFonts(root, screen);
                    assertNotNull(loader.getController(), screen);
                    assertTrue(root.getLayoutBounds().getWidth() > 0, screen);
                    for (Node node : root.lookupAll(".combo-box-base")) {
                        if (node instanceof ComboBoxBase<?> combo) {
                            assertTrue(
                                    combo.getPromptText() == null
                                            || combo.getPromptText().isEmpty(),
                                    screen);
                        }
                    }
                    if (screen.equals("entry/BillEntry.fxml")) {
                        assertEquals("Enter bill number", ((TextField) root.lookup("#bill_no_field")).getPromptText());
                        assertTrue(((TextField) root.lookup("#bill_no_field"))
                                .getFont()
                                .getStyle()
                                .contains("Bold"));
                        assertEquals(Pos.CENTER_RIGHT, ((TextField) root.lookup("#bill_amount_field")).getAlignment());
                    }
                    if (screen.equals("WelcomeScreen.fxml")) {
                        Rectangle background = (Rectangle) root.lookup(".welcome-background");
                        assertEquals(Color.web("#36016b"), background.getStroke());
                        assertEquals(20, background.getStrokeWidth());
                        assertTrue(background.getFill() instanceof LinearGradient);
                        Text heading = (Text) root.lookup("#organization_name");
                        assertEquals(40, heading.getFont().getSize());
                        assertTrue(heading.getFont().getStyle().contains("Bold"));
                        assertTrue(heading.getFont().getStyle().contains("Italic"));
                        assertTrue(heading.getFill() instanceof LinearGradient);
                    }
                    if (screen.equals("entry/CollectionEntry.fxml") || screen.equals("entry/PaymentEntry.fxml")) {
                        assertEquals(
                                "Enter voucher number", ((TextField) root.lookup("#voucher_no_field")).getPromptText());
                        boolean collection = screen.equals("entry/CollectionEntry.fxml");
                        assertTrue(((TextField) root.lookup("#voucher_no_field"))
                                .getFont()
                                .getStyle()
                                .contains("Bold"));
                        TextField totalField = (TextField)
                                root.lookup(collection ? "#total_amount_field" : "#total_amount_paid_field");
                        assertEquals(Pos.CENTER_RIGHT, totalField.getAlignment(), screen);
                        if (collection) {
                            addTableRow(
                                    root,
                                    "#collection_tableview",
                                    CollectionItem.builder().build());
                        } else {
                            addTableRow(
                                    root,
                                    "#payment_tableview",
                                    PaymentItem.builder().build());
                        }
                        root.applyCss();
                        root.layout();
                        for (String columnClass : List.of("column-align-right", "column-align-center")) {
                            var cells = root.lookupAll(".table-cell." + columnClass);
                            assertTrue(!cells.isEmpty(), screen + " " + columnClass);
                            for (Node node : cells) {
                                assertEquals(
                                        columnClass.equals("column-align-right") ? Pos.CENTER_RIGHT : Pos.CENTER,
                                        ((TableCell<?, ?>) node).getAlignment(),
                                        screen);
                            }
                        }
                        Region form = (Region) root.lookup(collection ? ".collection-entry" : ".payment-entry");
                        assertEquals(
                                Color.web(collection ? "#fffdf5" : "#fbfdff"),
                                form.getBackground().getFills().get(0).getFill(),
                                screen);
                        Button save = (Button) root.lookup("#save_btn");
                        assertTrue(save.getWidth() >= save.minWidth(-1), screen + " save button is clipped");
                        assertTrue(save.localToScene(save.getBoundsInLocal()).getMaxX() <= 967, screen);
                        Node clear = root.lookup("#clear_btn");
                        Node total = root.lookup(collection ? "#total_amount_field" : "#total_amount_paid_field");
                        assertTrue(
                                sceneBounds(total).getMaxX()
                                        < sceneBounds(clear).getMinX(),
                                screen);
                        assertTrue(
                                sceneBounds(clear).getMaxX() < sceneBounds(save).getMinX(), screen);
                    }
                    if (screen.startsWith("master/Master") && !screen.equals("master/Master.fxml")) {
                        assertTrue(((TextField) root.lookup("#add_field"))
                                .getPromptText()
                                .startsWith("Enter "));
                        assertTrue(((TextField) root.lookup("#rename_field"))
                                .getPromptText()
                                .startsWith("Enter "));
                        Map<String, String> icons = Map.of(
                                "#add_btn", "MasterAdd.png",
                                "#rename_btn", "MasterRename.png",
                                "#refresh_btn", "Refresh.png",
                                "#delete_btn", "MasterDelete.png");
                        for (var entry : icons.entrySet()) {
                            Button button = (Button) root.lookup(entry.getKey());
                            assertNotNull(button.getOnAction(), screen + " " + entry.getKey());
                            ImageView graphic = (ImageView) button.getGraphic();
                            assertNotNull(graphic, screen + " " + entry.getKey());
                            assertTrue(graphic.getImage().getUrl().endsWith(entry.getValue()), screen);
                            assertTrue(!graphic.getImage().isError(), screen);
                            Bounds iconBounds = sceneBounds(graphic);
                            Bounds buttonBounds = sceneBounds(button);
                            assertTrue(iconBounds.getMinX() >= buttonBounds.getMinX(), screen);
                            assertTrue(iconBounds.getMaxX() <= buttonBounds.getMaxX(), screen);
                            assertTrue(iconBounds.getMinY() >= buttonBounds.getMinY(), screen);
                            assertTrue(iconBounds.getMaxY() <= buttonBounds.getMaxY(), screen);
                            Text displayedText = (Text) button.lookup(".text");
                            assertNotNull(displayedText, screen);
                            assertEquals(button.getText(), displayedText.getText(), screen + " button text is clipped");
                        }
                    }
                    if (screen.startsWith("report/")
                            || screen.equals("entry/Input.fxml")
                            || screen.equals("master/Master.fxml")) {
                        Region panel = (Region) root.lookup(".screen");
                        List<Node> children = panel.getChildrenUnmodifiable();
                        Node lastChild = children.get(children.size() - 1);
                        double bottomPadding = sceneBounds(panel).getMaxY()
                                - sceneBounds(lastChild).getMaxY();
                        assertTrue(bottomPadding >= 27 && bottomPadding <= 30, screen);
                        assertTrue(panel.getHeight() < 450, screen);
                        boolean navigation = screen.equals("report/Report.fxml")
                                || screen.equals("entry/Input.fxml")
                                || screen.equals("master/Master.fxml");
                        assertTrue(panel.getWidth() < (navigation ? 700 : 460), screen);
                        for (Node button : root.lookupAll(".button")) {
                            assertFitsWithin(button, panel, screen);
                        }
                        for (Node combo : root.lookupAll(".combo-box-base")) {
                            assertFitsWithin(combo, panel, screen);
                        }
                    }
                    if (screen.equals("entry/Input.fxml")
                            || screen.equals("master/Master.fxml")
                            || screen.equals("report/Report.fxml")) {
                        List<Node> cards =
                                root.lookupAll(".navigation-button").stream().toList();
                        assertEquals(3, cards.size(), screen);
                        double top = sceneBounds(cards.get(0)).getMinY();
                        for (Node card : cards) {
                            assertEquals(top, sceneBounds(card).getMinY(), 0.1, screen);
                            assertEquals(200.0, sceneBounds(card).getWidth(), 0.1, screen);
                        }
                    }
                } catch (Exception e) {
                    throw new AssertionError("Could not load " + screen, e);
                }
            }
        });
    }

    @Test
    void entryValueFieldsStayBoldInsideApplicationShell() {
        interact(() -> {
            for (String screen : List.of("BillEntry", "PaymentEntry", "CollectionEntry")) {
                try {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/entry/" + screen + ".fxml"));
                    loader.setControllerFactory(FxmlLayoutTest::controllerWithMockDependencies);
                    Parent root = loader.load();
                    BorderPane shell = new BorderPane(root);
                    shell.getStyleClass().add("app-shell");
                    shell.getStylesheets()
                            .add(getClass().getResource("/css/main.css").toExternalForm());
                    stage.getScene().setRoot(shell);
                    shell.applyCss();
                    shell.layout();

                    String fieldClass =
                            switch (screen) {
                                case "BillEntry" -> "bill-value-field";
                                case "PaymentEntry" -> "payment-value-field";
                                default -> "collection-value-field";
                            };
                    var fields = root.lookupAll("." + fieldClass);
                    assertTrue(!fields.isEmpty(), screen);
                    for (Node node : fields) {
                        TextField field = (TextField) node;
                        field.setText("12345");
                        field.requestFocus();
                        shell.applyCss();
                        shell.layout();
                        assertEquals(
                                screen.equals("CollectionEntry") ? 13 : 16,
                                field.getFont().getSize(),
                                screen);
                        assertTrue(field.getFont().getStyle().contains("Bold"), screen + " " + field.getId());
                        assertEquals("Inter", field.getFont().getFamily(), screen + " " + field.getId());
                        Text text = (Text) field.lookup(".text");
                        assertNotNull(text, screen + " " + field.getId());
                        assertTrue(text.getFont().getStyle().contains("Bold"), screen + " " + field.getId());
                        assertEquals("Inter", text.getFont().getFamily(), screen + " " + field.getId());
                    }
                    TextField total = (TextField) root.lookup(
                            switch (screen) {
                                case "BillEntry" -> "#bill_amount_field";
                                case "PaymentEntry" -> "#total_amount_paid_field";
                                default -> "#total_amount_field";
                            });
                    assertEquals(16, total.getFont().getSize(), screen);
                    assertTrue(total.getFont().getStyle().contains("Bold"), screen);
                } catch (Exception e) {
                    throw new AssertionError("Could not load " + screen, e);
                }
            }
        });
    }

    @Test
    void bundledInterFacesAreRegistered() {
        AppFonts.register();
        for (FontWeight weight : List.of(FontWeight.NORMAL, FontWeight.BOLD)) {
            for (FontPosture posture : FontPosture.values()) {
                Font font = Font.font("Inter", weight, posture, 16);
                assertEquals("Inter", font.getFamily());
                assertEquals(weight == FontWeight.BOLD, font.getStyle().contains("Bold"));
                assertEquals(posture == FontPosture.ITALIC, font.getStyle().contains("Italic"));
            }
        }
    }

    @Test
    void dialogsUseInter() {
        interact(() -> {
            Alert alert =
                    Utils.createAlert(Alert.AlertType.CONFIRMATION, "Confirm action", ButtonType.YES, ButtonType.NO);
            try {
                alert.show();
                alert.getDialogPane().applyCss();
                alert.getDialogPane().layout();
                assertInterFonts(alert.getDialogPane(), "Confirmation dialog");
            } finally {
                alert.setResult(ButtonType.NO);
                alert.close();
            }
        });
    }

    private static void assertInterFonts(Parent root, String screen) {
        for (Node node : root.lookupAll("*")) {
            Font font = null;
            if (node instanceof Labeled labeled) {
                font = labeled.getFont();
            } else if (node instanceof TextInputControl input) {
                font = input.getFont();
            } else if (node instanceof Text text) {
                font = text.getFont();
            }
            if (font != null) {
                assertEquals("Inter", font.getFamily(), screen + " " + node);
            }
        }
    }

    private static Bounds sceneBounds(Node node) {
        return node.localToScene(node.getBoundsInLocal());
    }

    private static <T> void addTableRow(Parent root, String selector, T item) {
        @SuppressWarnings("unchecked")
        TableView<T> table = (TableView<T>) root.lookup(selector);
        table.getItems().add(item);
    }

    private static void assertFitsWithin(Node control, Node panel, String screen) {
        Bounds content = sceneBounds(control);
        Bounds outer = sceneBounds(panel);
        assertTrue(content.getMaxX() <= outer.getMaxX() - 27, screen);
        assertTrue(content.getMaxY() <= outer.getMaxY() - 27, screen);
    }

    private static Object controllerWithMockDependencies(Class<?> type) {
        try {
            Constructor<?> constructor = type.getConstructors()[0];
            Object[] dependencies = new Object[constructor.getParameterCount()];
            Class<?>[] parameterTypes = constructor.getParameterTypes();
            for (int i = 0; i < dependencies.length; i++) {
                dependencies[i] = mock(parameterTypes[i]);
            }
            return constructor.newInstance(dependencies);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not construct " + type.getName(), e);
        }
    }
}
