import javafx.scene.Group;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;


public class DoorsGUI extends Pane implements DoorPanels {

    private final Group doorGroup = new Group();

    private final Rectangle leftDoor;
    private final Rectangle rightDoor;

    private final Line leftSeam;
    private final Line rightSeam;

    public DoorsGUI() {
        setStyle("-fx-background-color: transparent;");

        double width = DoorGrid.px(DoorGrid.PANEL_WIDTH_CELLS);
        double height = DoorGrid.px(DoorGrid.DOOR_HEIGHT_CELLS);
        double top = DoorGrid.y(DoorGrid.OPENING_TOP_ROW);

        leftDoor = createPanel(DoorGrid.OPENING_LEFT_COL);


        rightDoor = createPanel(DoorGrid.CENTER_COL);

        //vertical details on each panel
        leftSeam = new Line(
                DoorGrid.x(DoorGrid.OPENING_LEFT_COL) + width - 3, top,
                DoorGrid.x(DoorGrid.OPENING_LEFT_COL) + width - 3, top + height
        );

        rightSeam = new Line(
                DoorGrid.x(DoorGrid.CENTER_COL) + 3, top,
                DoorGrid.x(DoorGrid.CENTER_COL) + 3, top + height
        );

        leftSeam.setStroke(Color.web("#89939d"));
        rightSeam.setStroke(Color.web("#89939d"));

        doorGroup.getChildren().addAll(
                leftDoor,
                rightDoor,
                leftSeam,
                rightSeam
        );

        getChildren().add(doorGroup);
    }

    //creates door panel
    private Rectangle createPanel(int col) {
        Rectangle panel = new Rectangle(
                DoorGrid.x(col),
                DoorGrid.y(DoorGrid.OPENING_TOP_ROW),
                DoorGrid.px(DoorGrid.PANEL_WIDTH_CELLS),
                DoorGrid.px(DoorGrid.DOOR_HEIGHT_CELLS)
        );

        panel.setFill(Color.web("#c7cdd3"));
        panel.setStroke(Color.web("#59636d"));
        panel.setStrokeWidth(2);

        return panel;
    }

    @Override
    public Pane getNode() {
        return this;
    }

    @Override
    public void setOpenAmount(double amount) {
        double clamped = Math.max(0.0, Math.min(1.0, amount));
        double shift = DoorGrid.px(DoorGrid.PANEL_WIDTH_CELLS) * clamped;

        leftDoor.setTranslateX(-shift);
        leftSeam.setTranslateX(-shift);

        rightDoor.setTranslateX(shift);
        rightSeam.setTranslateX(shift);
    }
}