package src;
import javax.swing.*;
public class Manager {
    private JFrame frame;
    private CommandCenter gui;
    public Manager() {
        //Fix so I can color buttons:
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.frame = new JFrame("Elevator Controller");
        this.gui = new CommandCenter();
    }
    public void runTest() {
        // Display:
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Closes app on X
        frame.setSize(1920, 1080);
        frame.setLocationRelativeTo(null);
        frame.add(gui);
        frame.setVisible(true);

        //Hook the GUI up to the simulator through the API and start it:
        Simulator sim = new Simulator(gui);
        gui.setApi(sim);
        sim.start();
    }

    /**
     * Quick demo of the floor grid: every 1.5s a random elevator either
     * teleports to a random floor (doors closed) or opens its doors and goes idle.
     * Remove this once the real simulator / API is driving the elevators.
     */
    private void runGridDemo() {
        ElevatorGridPanel grid = gui.getElevatorGrid();
        java.util.Random rand = new java.util.Random();
        Timer demoTimer = new Timer(1500, e -> {
            int elevator = rand.nextInt(ElevatorGridPanel.NUM_ELEVATORS) + 1;
            ElevatorCar car = grid.getCar(elevator);
            if (!car.isPoweredOn()) return; //turned-off elevators don't move
            if (car.isDoorsOpen() || rand.nextBoolean()) {
                int floor = rand.nextInt(ElevatorGridPanel.NUM_FLOORS) + 1;
                grid.setDoorsOpen(elevator, false);
                grid.moveElevator(elevator, floor);
            } else {
                grid.setDirection(elevator, ElevatorCar.Direction.IDLE);
                grid.setDoorsOpen(elevator, true);
            }
        });
        demoTimer.start();
    }
}