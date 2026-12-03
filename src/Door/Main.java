import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * Entry point of the Door subsystem.
 * Connects to the router and runs one Door Manager per elevator, with all four doors
 * side by side in one window. Press G to show or hide the grid.
 *
 * Usage: Main <router-ip> <router-port>
 */
public class Main extends Application {
    private static final double DOOR_SPEED_MS = 3000.0;   // time for a full open or close
    private static final int ELEVATORS = 4;

    private final List<Manager> managers = new ArrayList<>();

    @Override
    public void start(Stage stage) {
        List<String> args = getParameters().getRaw();
        if (args.size() != 2) {
            System.err.println("Usage: Main <router-ip> <router-port>");
            Platform.exit();
            return;
        }
        SoftwareBus bus = new SoftwareBus(args.get(0), Integer.parseInt(args.get(1)));

        HBox row = new HBox(12);
        List<DoorGUIMain> guis = new ArrayList<>();
        for (int elevator = 1; elevator <= ELEVATORS; elevator++) {
            DoorGUIMain gui = new DoorGUIMain();
            gui.attachDoorPanels(new DoorsGUI());
            gui.makeGUI();
            guis.add(gui);
            row.getChildren().add(gui.getRoot());

            Manager manager = new Manager(bus, elevator, DOOR_SPEED_MS);
            manager.start(gui);
            managers.add(manager);
        }

        // scale the four doors to fit the window
        double width = ELEVATORS * guis.get(0).getWidth() + (ELEVATORS - 1) * 12;
        double height = guis.get(0).getHeight();
        Group content = new Group(row);
        StackPane holder = new StackPane(content);
        holder.setMinSize(0, 0);
        holder.setStyle("-fx-background-color: white;");
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double start = Math.min(1, Math.min(screen.getWidth() * 0.9 / width, screen.getHeight() * 0.6 / height));
        holder.setPrefSize(width * start, height * start);
        holder.widthProperty().addListener((obs, old, w) -> fit(content, holder, width, height));
        holder.heightProperty().addListener((obs, old, h) -> fit(content, holder, width, height));

        Scene scene = new Scene(holder, Color.WHITE);
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.G) {
                guis.forEach(DoorGUIMain::toggleGridVisible);
            }
        });
        stage.setTitle("ECS - Elevator Doors");
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> managers.forEach(Manager::stop));
        stage.show();
        System.out.println("Doors started.");
    }

    private static void fit(Group content, StackPane holder, double width, double height) {
        double scale = Math.min(holder.getWidth() / width, holder.getHeight() / height);
        content.setScaleX(scale);
        content.setScaleY(scale);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
