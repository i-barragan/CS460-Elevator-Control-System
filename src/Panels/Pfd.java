/**
 * Values used by the passenger facing devices.
 *
 * The panels use the shared topics in Topics.java:
 *   publish  FLOOR_BUTTON (elevator, floor), KEY_STATUS (elevator, KeyPosition),
 *            REQUEST (floor, 1 up / 2 down), FIRE (0, 1)
 *   listen   ARRIVED (elevator, floor), GO_TO and SERVICE (elevator, destination floor),
 *            CLEAR_BUTTON (elevator, floor), HALL_CLEAR_BUTTON (floor, 1 up / 2 down),
 *            BEEP (elevator, floor), BUZZER and OVERWEIGHT (elevator, 1 on / 0 off),
 *            ELEVATOR_START (elevator, 0 on / 1 off), FIRE (0, 1 on / 0 off)
 */
public final class Pfd {

    public static final int FLOORS = 10;
    public static final int ELEVATORS = 4;

    // Sent in a message body as their direction
    public enum Direction { NONE, UP, DOWN }

    public enum KeyPosition { NORMAL, MANUAL }

    public enum Message { NONE, MANUAL, OVERLOAD, FIRE, OFF }

    private Pfd() {
    }

    /** Turns a message body back into an enum value, or null if it is out of range. */
    public static <E extends Enum<E>> E decode(Class<E> type, int body) {
        E[] values = type.getEnumConstants();
        return body >= 0 && body < values.length ? values[body] : null;
    }

    public static boolean validFloor(int floor) {
        return floor >= 1 && floor <= FLOORS;
    }
}
