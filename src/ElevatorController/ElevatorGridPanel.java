package src;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.MatteBorder;

/**
 * Left panel of the Command Center: a building map with floors 10..1 as rows
 * and elevators 1..4 as columns. Each elevator is an ElevatorCar that can be
 * "teleported" to any floor and have its doors opened or closed.
 *
 * Methods are safe to call from any thread (e.g. a simulator or the API);
 * they hop onto the Swing event thread automatically.
 */
public class ElevatorGridPanel extends JPanel {
    public static final int NUM_FLOORS = 10;
    public static final int NUM_ELEVATORS = 4;

    private static final Color BG = new Color(217, 217, 217);
    private static final Color GRID_LINE = new Color(150, 150, 150);
    private static final Font HEADER_FONT = new Font("SansSerif", Font.BOLD, 26);

    // cells[floor][elevator], both 1-indexed (index 0 unused) to match real numbering
    private final JPanel[][] cells = new JPanel[NUM_FLOORS + 1][NUM_ELEVATORS + 1];
    private final ElevatorCar[] cars = new ElevatorCar[NUM_ELEVATORS + 1];

    public ElevatorGridPanel() {
        setLayout(new GridBagLayout());
        setBackground(BG);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;

        // Header row: blank corner + elevator numbers
        c.gridy = 0;
        c.weighty = 0.6;
        for (int col = 0; col <= NUM_ELEVATORS; col++) {
            c.gridx = col;
            c.weightx = (col == 0) ? 0.5 : 1;
            add(makeLabelCell(col == 0 ? "" : String.valueOf(col), col), c);
        }

        // Floor rows: floor 10 at the top, floor 1 at the bottom
        for (int floor = NUM_FLOORS; floor >= 1; floor--) {
            c.gridy = NUM_FLOORS - floor + 1;
            c.weighty = 1;

            c.gridx = 0;
            c.weightx = 0.5;
            add(makeLabelCell(String.valueOf(floor), 0), c);

            for (int elev = 1; elev <= NUM_ELEVATORS; elev++) {
                c.gridx = elev;
                c.weightx = 1;
                JPanel cell = new JPanel(new GridBagLayout()); // GridBagLayout centers the car
                cell.setBackground(BG);
                cell.setBorder(new MatteBorder(1, 1, 0, 0, GRID_LINE));
                cell.setPreferredSize(new Dimension(0, 0)); // let weights control sizing
                cells[floor][elev] = cell;
                add(cell, c);
            }
        }

        // Every elevator starts on floor 1, doors closed, idle
        for (int elev = 1; elev <= NUM_ELEVATORS; elev++) {
            cars[elev] = new ElevatorCar(elev, 1);
            cells[1][elev].add(cars[elev]);
        }
    }

    private JPanel makeLabelCell(String text, int col) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(BG);
        p.setBorder(new MatteBorder(0, col == 0 ? 0 : 1, 0, 0, GRID_LINE));
        p.setPreferredSize(new Dimension(0, 0));
        JLabel label = new JLabel(text);
        label.setFont(HEADER_FONT);
        p.add(label);
        return p;
    }

    // ------------------------------------------------------------------
    // Public API used by the rest of the system
    // ------------------------------------------------------------------

    /** Instantly moves an elevator to the given floor and sets its direction indicator. */
    public void moveElevator(int elevator, int floor) {
        checkElevator(elevator);
        if (floor < 1 || floor > NUM_FLOORS) {
            throw new IllegalArgumentException("Floor must be 1-" + NUM_FLOORS + ", got " + floor);
        }
        onEdt(() -> {
            ElevatorCar car = cars[elevator];
            int oldFloor = car.getFloor();
            if (oldFloor == floor) return;

            car.setDirection(floor > oldFloor ? ElevatorCar.Direction.UP : ElevatorCar.Direction.DOWN);
            cells[oldFloor][elevator].remove(car);
            cells[floor][elevator].add(car);
            car.setFloor(floor);

            cells[oldFloor][elevator].revalidate();
            cells[oldFloor][elevator].repaint();
            cells[floor][elevator].revalidate();
            cells[floor][elevator].repaint();
        });
    }

    /** Opens or closes an elevator's doors. */
    public void setDoorsOpen(int elevator, boolean open) {
        checkElevator(elevator);
        onEdt(() -> cars[elevator].setDoorsOpen(open));
    }

    /** Sets the direction arrow (UP / DOWN / IDLE). */
    public void setDirection(int elevator, ElevatorCar.Direction dir) {
        checkElevator(elevator);
        onEdt(() -> cars[elevator].setDirection(dir));
    }

    /** Greys out an elevator when it's turned off. */
    public void setPowered(int elevator, boolean on) {
        checkElevator(elevator);
        onEdt(() -> cars[elevator].setPoweredOn(on));
    }

    public ElevatorCar getCar(int elevator) {
        checkElevator(elevator);
        return cars[elevator];
    }

    private void checkElevator(int elevator) {
        if (elevator < 1 || elevator > NUM_ELEVATORS) {
            throw new IllegalArgumentException("Elevator must be 1-" + NUM_ELEVATORS + ", got " + elevator);
        }
    }

    private static void onEdt(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) r.run();
        else SwingUtilities.invokeLater(r);
    }
}
