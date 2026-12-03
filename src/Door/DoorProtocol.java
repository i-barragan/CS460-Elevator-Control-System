/**
 * defines constants used for communication between Door subsystem and
 * other ECS components. Also provides identifiers for door movement
 * commands, door operating states, and sensor status values
 */

public final class DoorProtocol {
    private DoorProtocol() {}

    // door commands carried in SoftwareBus messages
    // (MOVE_DOOR body, same values the Elevator Controller sends: 1 open, 0 close)
    public static final int OPEN = 1;
    public static final int CLOSE = 0;

    // DOOR_STATE body the rest of the system reads: 1 = open (any amount), 0 = fully closed
    public static final int BUS_OPEN = 1;
    public static final int BUS_CLOSED = 0;

    // internal door states (the Manager turns these into BUS_OPEN / BUS_CLOSED)
    public static final int OPENING = 1;
    public static final int CLOSING = 2;
    public static final int FULLY_OPEN = 3;
    public static final int FULLY_CLOSED = 4;
    public static final int STOPPED = 5;

    // boolean-equivalent sensor values carried in SoftwareBus message body
    public static final int SENSOR_CLEAR = 0;
    public static final int SENSOR_ACTIVE = 1;
}
