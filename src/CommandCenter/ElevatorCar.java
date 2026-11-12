import java.awt.*;
import javax.swing.*;

/**
 * One elevator cabin drawn inside the building grid.
 * Gray box split down the middle by two doors, with a red direction
 * indicator on top (up arrow, down arrow, or a dash when idle).
 * When the doors are open the two halves slide apart.
 */
public class ElevatorCar extends JComponent {
    public enum Direction { UP, DOWN, IDLE }

    private static final Color CABIN_COLOR = new Color(85, 85, 85);
    private static final Color SHAFT_COLOR = new Color(35, 35, 35);
    private static final Color DOOR_LINE   = new Color(200, 200, 200);
    private static final Color INDICATOR   = new Color(230, 30, 30);
    private static final Color OFF_COLOR   = new Color(150, 150, 150);

    private final int elevatorNumber;
    // last reported floor, animated position is seperate
    private int floor;
    private boolean doorsOpen = false;
    private boolean poweredOn = true;
    private Direction direction = Direction.IDLE;

    public ElevatorCar(int elevatorNumber, int startFloor) {
        this.elevatorNumber = elevatorNumber;
        this.floor = startFloor;
        setPreferredSize(new Dimension(44, 56));
        setOpaque(false);
    }

    // ---- Getters / setters (setters repaint so the grid updates right away) ----
    public int getElevatorNumber() { return elevatorNumber; }
    public int getFloor() { return floor; }
    void setFloor(int floor) { this.floor = floor; } // only ElevatorGridPanel should call this

    public boolean isDoorsOpen() { return doorsOpen; }
    public void setDoorsOpen(boolean open) { this.doorsOpen = open; repaint(); }

    public Direction getDirection() { return direction; }
    public void setDirection(Direction direction) { this.direction = direction; repaint(); }

    public boolean isPoweredOn() { return poweredOn; }
    public void setPoweredOn(boolean on) { this.poweredOn = on; repaint(); }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int midX = w / 2;

        // Cabin background (seen through the doors when they're open)
        g2.setColor(SHAFT_COLOR);
        g2.fillRect(0, 0, w, h);

        // Doors: each half is w/2 wide when closed; slide outward when open
        Color doorColor = poweredOn ? CABIN_COLOR : OFF_COLOR;
        int halfWidth = doorsOpen ? w / 6 : w / 2;
        g2.setColor(doorColor);
        g2.fillRect(0, 0, halfWidth, h);            // left door
        g2.fillRect(w - halfWidth, 0, halfWidth, h); // right door

        // Seam line(s) where the doors meet
        g2.setColor(DOOR_LINE);
        if (doorsOpen) {
            g2.drawLine(halfWidth, 0, halfWidth, h);
            g2.drawLine(w - halfWidth - 1, 0, w - halfWidth - 1, h);
        } else {
            g2.drawLine(midX, 0, midX, h);
        }

        // Direction indicator in the middle of the cabin
        if (poweredOn) {
            g2.setColor(INDICATOR);
            int cy = h / 2;
            int size = Math.min(w, h) / 3;
            switch (direction) {
                case UP -> g2.fillPolygon(
                        new int[]{midX - size / 2, midX + size / 2, midX},
                        new int[]{cy + size / 2, cy + size / 2, cy - size / 2}, 3);
                case DOWN -> g2.fillPolygon(
                        new int[]{midX - size / 2, midX + size / 2, midX},
                        new int[]{cy - size / 2, cy - size / 2, cy + size / 2}, 3);
                case IDLE -> g2.fillRect(midX - size / 2, cy - 2, size, 4);
            }
        }

        // Thin outline
        g2.setColor(Color.BLACK);
        g2.drawRect(0, 0, w - 1, h - 1);
        g2.dispose();
    }
}
