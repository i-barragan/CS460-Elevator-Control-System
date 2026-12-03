import java.util.UUID;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;

/**
 * Cabin panel.
 *
 * The panel only talks to the software bus. Button presses and key turns are published as
 * events.
 */
public class CabinPanel extends VBox {

    
    private static final double COLUMN = 120;
    private static final double MIDDLE = 82;
    private static final double KEY_ANGLE = 35;

    private final SoftwareBus bus;
    private final UUID busId;
    private final int elevator;

    private final Label floorLabel = PanelParts.label("1", 40, PanelParts.TEXT);
    private final Label messageLabel = PanelParts.label("", 22, PanelParts.TEXT);
    private final Polygon upArrow = PanelParts.arrow(true, 30);
    private final Polygon downArrow = PanelParts.arrow(false, 30);
    private final PanelParts.RoundButton[] buttons = new PanelParts.RoundButton[Pfd.FLOORS + 1];
    private final PanelParts.Speaker speaker = new PanelParts.Speaker(44);
    private final Rectangle keySlot = new Rectangle(6, 35);
    private final Sound.Loop buzzer = new Sound.Loop(Sound.BUZZER_FILE);

    private int floor = 1;
    private int destination = 1;
    private Pfd.Message message = Pfd.Message.NONE;
    private Pfd.KeyPosition key = Pfd.KeyPosition.NORMAL;

    // What the message line can show. Highest priority wins: OFF, FIRE, OVERLOAD, MANUAL.
    private boolean poweredOff;
    private boolean fire;
    private boolean overloaded;

    public CabinPanel(SoftwareBus bus, int elevator) {
        super(22);
        this.bus = bus;
        this.elevator = elevator;
        this.busId = bus.register();

        Label title = PanelParts.label("Elevator " + elevator, 22, PanelParts.MUTED);

        // Display: up arrow, floor number, down arrow, and the message line under them
        GridPane floorRow = PanelParts.columns(COLUMN, MIDDLE, COLUMN);
        floorRow.addRow(0, upArrow, floorLabel, downArrow);
        floorRow.getRowConstraints().add(PanelParts.centeredRow());
        messageLabel.setMinHeight(28);
        VBox display = new VBox(4, floorRow, messageLabel);
        display.setAlignment(Pos.CENTER);
        display.setPadding(new Insets(14));
        display.setStyle(PanelParts.box(10));

        // Floor buttons: 1 to 5 up the left column and 6 to 10 up the right
        GridPane buttonGrid = PanelParts.columns(COLUMN, MIDDLE, COLUMN);
        buttonGrid.setVgap(27);
        for (int row = 0; row < 5; row++) {
            int left = 5 - row;
            buttonGrid.add(floorButton(left), 0, row);
            buttonGrid.add(floorButton(left + 5), 2, row);
        }

        Line divider = new Line(0, 0, 558, 0);
        divider.setStroke(Color.web("#d6d0c4"));
        divider.setStrokeWidth(2);

        GridPane bottom = PanelParts.columns(COLUMN, MIDDLE, COLUMN);
        bottom.setVgap(10);
        bottom.add(speaker, 0, 0);
        bottom.add(keySwitch(44), 2, 0);
        bottom.add(PanelParts.label("Speaker", 22, PanelParts.MUTED), 0, 1);
        bottom.add(PanelParts.label("Key: Normal | Manual", 22, PanelParts.MUTED), 2, 1);

        getChildren().addAll(title, display, buttonGrid, divider, bottom);
        setAlignment(Pos.TOP_CENTER);
        setPadding(new Insets(30, 45, 34, 45));
        setStyle(PanelParts.box(14));
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        PanelParts.listen(bus, busId, elevator, this::handle,
                Topics.ARRIVED, Topics.GO_TO, Topics.SERVICE, Topics.CLEAR_BUTTON,
                Topics.BUZZER, Topics.OVERWEIGHT, Topics.ELEVATOR_START);
        PanelParts.listen(bus, busId, 0, this::handle, Topics.FIRE);
    }

    public int getElevator() {
        return elevator;
    }

    // Commands (controller to panel)

    /** Shows the floor number on the display. */
    public void setFloor(int floor) {
        if (Pfd.validFloor(floor)) {
            this.floor = floor;
            showFloor();
        }
    }

    /** Turns the up or down arrow blue and leaves the other one gray. NONE leaves both gray. */
    public void setDirection(Pfd.Direction dir) {
        PanelParts.setLit(upArrow, dir == Pfd.Direction.UP);
        PanelParts.setLit(downArrow, dir == Pfd.Direction.DOWN);
    }

    /** Shows a message under the floor number. OFF also replaces the floor number with a dash. */
    public void setMessage(Pfd.Message msg) {
        message = msg;
        messageLabel.setText(msg == Pfd.Message.NONE ? "" : msg.name());
        messageLabel.setTextFill(switch (msg) {
            case MANUAL -> PanelParts.BLUE;
            case OVERLOAD, FIRE -> PanelParts.RED;
            default -> Color.web("#555555");
        });
        showFloor();
    }

    /** Turns the light for one floor button on or off. */
    public void setButtonLight(int floor, boolean on) {
        if (Pfd.validFloor(floor)) {
            buttons[floor].setLit(on);
        }
    }

    /** Turns off every floor button light. */
    public void clearButtonLights() {
        for (int f = 1; f <= Pfd.FLOORS; f++) {
            buttons[f].setLit(false);
        }
    }

    /** Turns the buzzer alarm on or off. */
    public void setBuzzer(boolean on) {
        buzzer.set(this, on);
        speaker.setSounding(on ? PanelParts.RED : null);
    }

    // Events (panel to controller). A pressed button lights up.

    private void floorButtonPressed(int floor) {
        buttons[floor].setLit(true);
        bus.publish(busId, new Message(Topics.FLOOR_BUTTON, elevator, floor));
    }

    private void keySwitchMode(Pfd.KeyPosition mode) {
        bus.publish(busId, new Message(Topics.KEY_STATUS, elevator, mode.ordinal()));
    }

    private void handle(Message m) {
        switch (m.topic()) {
            case Topics.ARRIVED -> {
                setFloor(m.body());
                showDirection();
            }
            case Topics.GO_TO, Topics.SERVICE -> {
                if (Pfd.validFloor(m.body())) {
                    destination = m.body();
                    showDirection();
                }
            }
            case Topics.CLEAR_BUTTON -> setButtonLight(m.body(), false);
            case Topics.BUZZER -> setBuzzer(m.body() != 0);
            case Topics.OVERWEIGHT -> {
                overloaded = m.body() != 0;
                showMessage();
            }
            case Topics.ELEVATOR_START -> {
                // On = 0, Off = 1 (same as the Command Center)
                poweredOff = m.body() == 1;
                showMessage();
            }
            case Topics.FIRE -> {
                fire = m.body() != 0;
                showMessage();
            }
            default -> {
            }
        }
    }

    /** Arrow points toward the floor the Control Center sent us to, and turns off once we're there. */
    private void showDirection() {
        if (destination > floor) {
            setDirection(Pfd.Direction.UP);
        } else if (destination < floor) {
            setDirection(Pfd.Direction.DOWN);
        } else {
            setDirection(Pfd.Direction.NONE);
        }
    }

    private void showMessage() {
        if (poweredOff) {
            setMessage(Pfd.Message.OFF);
        } else if (fire) {
            setMessage(Pfd.Message.FIRE);
        } else if (overloaded) {
            setMessage(Pfd.Message.OVERLOAD);
        } else if (key == Pfd.KeyPosition.MANUAL) {
            setMessage(Pfd.Message.MANUAL);
        } else {
            setMessage(Pfd.Message.NONE);
        }
    }

    private void showFloor() {
        floorLabel.setText(message == Pfd.Message.OFF ? "–" : String.valueOf(floor));
    }

    private Node floorButton(int floor) {
        Label number = PanelParts.label(String.valueOf(floor), 34, PanelParts.TEXT);
        buttons[floor] = new PanelParts.RoundButton(43, number, () -> floorButtonPressed(floor));
        return buttons[floor];
    }

    /** Key slot marked N (normal) and M (manual). Clicking it turns the key to the other side. */
    private Node keySwitch(double radius) {
        Circle bezel = new Circle(radius);
        bezel.setFill(Color.web("#f4f4f4"));
        bezel.setStroke(PanelParts.BORDER);
        bezel.setStrokeWidth(2);

        Circle cylinder = new Circle(radius * 0.62);
        cylinder.setFill(Color.web("#d8d8d8"));
        cylinder.setStroke(Color.web("#9a9a9a"));
        cylinder.setStrokeWidth(1.5);

        keySlot.setArcWidth(6);
        keySlot.setArcHeight(6);
        keySlot.setFill(Color.web("#2a2a2a"));
        keySlot.setRotate(-KEY_ANGLE);

        Label normal = PanelParts.label("N", 13, Color.web("#c0392b"));
        normal.setTranslateX(-radius * 0.55);
        normal.setTranslateY(-radius * 0.7);
        Label manual = PanelParts.label("M", 13, Color.web("#8e44ad"));
        manual.setTranslateX(radius * 0.55);
        manual.setTranslateY(-radius * 0.7);

        StackPane keySwitch = new StackPane(bezel, cylinder, keySlot, normal, manual);
        keySwitch.setCursor(Cursor.HAND);
        keySwitch.setOnMousePressed(e -> {
            key = key == Pfd.KeyPosition.NORMAL ? Pfd.KeyPosition.MANUAL : Pfd.KeyPosition.NORMAL;
            keySlot.setRotate(key == Pfd.KeyPosition.NORMAL ? -KEY_ANGLE : KEY_ANGLE);
            keySwitchMode(key);
            showMessage();
        });
        return keySwitch;
    }
}
