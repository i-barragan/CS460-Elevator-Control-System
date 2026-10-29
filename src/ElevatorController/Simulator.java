package src;
import java.util.Random;
import javax.swing.Timer;

//Fake elevator system so we can test the Command Center without the rest of the ECS.
//Commands come in through the API, status updates go back out to the GUI.
public class Simulator implements CommandCenterAPI {
    private CommandCenter gui;
    private Random rand = new Random();
    private Timer timer;
    private boolean[] powered = {true, true, true, true, true}; //index 0 not used
    private boolean fireMode = false;

    public Simulator(CommandCenter gui) {
        this.gui = gui;
    }

    //Every 1.5s pick a random elevator and either move it or open its doors
    public void start() {
        timer = new Timer(1500, e -> step());
        timer.start();
    }

    private void step() {
        if (fireMode) return; //everything is parked on floor 1 during a fire
        int elevator = rand.nextInt(ElevatorGridPanel.NUM_ELEVATORS) + 1;
        if (!powered[elevator]) return; //turned off elevators don't move

        ElevatorCar car = gui.getElevatorGrid().getCar(elevator);
        if (car.isDoorsOpen() || rand.nextBoolean()) {
            //Close doors then go to a random floor
            int floor = rand.nextInt(ElevatorGridPanel.NUM_FLOORS) + 1;
            gui.showDoors(elevator, false);
            gui.getElevatorGrid().moveElevator(elevator, floor);
        } else {
            //Stop and open doors
            gui.getElevatorGrid().setDirection(elevator, ElevatorCar.Direction.IDLE);
            gui.showDoors(elevator, true);
        }
    }

    // ---- API commands ----

    @Override
    public void setElevatorPower(int elevator, boolean on) {
        powered[elevator] = on;
        gui.getElevatorGrid().setPowered(elevator, on);
        System.out.println("[Simulator] Elevator " + elevator + " turned " + (on ? "ON" : "OFF"));
    }

    @Override
    public void triggerFire() {
        fireMode = true;
        //Send every elevator to the lobby with doors open
        for (int i = 1; i <= ElevatorGridPanel.NUM_ELEVATORS; i++) {
            gui.showDoors(i, false);
            gui.getElevatorGrid().moveElevator(i, 1);
            gui.getElevatorGrid().setDirection(i, ElevatorCar.Direction.IDLE);
            gui.showDoors(i, true);
        }
        gui.showFireStatus("FIRE");
        System.out.println("[Simulator] FIRE - all elevators to floor 1");
    }

    @Override
    public void testFireAlarm() {
        //Drill only, elevators keep running
        gui.showFireStatus("TEST");
        System.out.println("[Simulator] Fire alarm test");
    }

    @Override
    public void resetFireAlarm() {
        fireMode = false;
        gui.showFireStatus("OFF");
        System.out.println("[Simulator] Fire alarm reset, back to normal");
    }
}