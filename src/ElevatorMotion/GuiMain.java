import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;


public class GuiMain extends Application {

    @Override
    public void start(Stage primaryStage) {
        BuildingConfig cfg = BuildingConfigFactory.getDefault();
        Simulator sim = new Simulator(cfg);
        ElevatorMotion motion = new ElevatorMotion(sim);
        // Usage: GuiMain <router-ip> <router-port> [elevator]   (elevator defaults to 1)
        String[] args = getParameters().getRaw().toArray(new String[0]);
        if (args.length < 2) {
            System.err.println("Usage: GuiMain <router-ip> <router-port> [elevator]");
            System.exit(1);
        }
        int elevator = args.length > 2 ? Integer.parseInt(args[2]) : 1;
        SoftwareBusApi bus = new SoftwareBusWrapper(args[0], Integer.parseInt(args[1]));
        BusAdapter adapter = new BusAdapter(bus, motion, elevator);

        AppView appView = new AppView(cfg, sim::getSimulationState, motion);

        SimClock clock = new SimClock(appView::render);
        clock.add(adapter);
        clock.add(sim::step);
        clock.start();
        primaryStage.setOnCloseRequest(e-> clock.stop());
        Scene scene = new Scene(appView, 1200, 700); //original height: 900
        primaryStage.setTitle("Motion Simulation Mechanics - Elevator " + elevator);
        primaryStage.setScene(scene);
        primaryStage.show();
    }
    public static void main(String[] args){
        launch(args);
    }

}
