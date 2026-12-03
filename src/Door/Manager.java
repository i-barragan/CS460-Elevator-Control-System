import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import java.util.UUID;

/**
 * Coordinates communication and operation of Door subsystem:
 *
 * registers with SoftwareBus, subscribes to door movement commands,
 * forwards received OPEN and CLOSE commands to DoorController,
 * initializes Door GUI, manages SoftwareBus message polling,
 * publishes door state updates to other ECS components,
 * can report (in)active states of obstruction and overweight sensors
 *
 * Manager doesn't determine when or why doors should move; it
 * does not interpret conditions or determine their causes, it
 * executes OPEN/CLOSE commands received from other subsystems.
 */

public class Manager {
    private static final int POLL_INTERVAL_MS = 50;
    private final SoftwareBus bus;
    private final int elevator;
    private final double doorSpeed;
    private UUID managerId;
    private DoorController controller;
    private DoorGUIMain gui;
    private Timeline busPoller;
    private Timeline statusReporter;

    // last reported values, sent again every STATUS_EVERY_MS so late subscribers get them
    private static final int STATUS_EVERY_MS = 2000;
    private int doorState = DoorProtocol.FULLY_CLOSED;
    private boolean obstructed = false;
    private boolean overweight = false;

    // constructor
    public Manager(
            SoftwareBus bus,
            int elevator,
            double doorSpeed) {
        if (bus == null) {
            throw new IllegalArgumentException(
                    "[DoorManager]: SoftwareBus cannot be null."
            );
        }
        if (elevator < 1 || elevator > 4) {
            throw new IllegalArgumentException(
                    "[DoorManager]: Elevator must be 1-4."
            );
        }
        if (!Double.isFinite(doorSpeed) || doorSpeed <= 0) {
            throw new IllegalArgumentException(
                    "[DoorManager]: Door speed must be positive."
            );
        }
        this.bus = bus;
        this.elevator = elevator;
        this.doorSpeed = doorSpeed;
    }

    // start Door subsystem using a door GUI that's already built
    public void start(DoorGUIMain doorGui) {
        // register Manager with SoftwareBus
        managerId = bus.register();
        System.out.println(
                "[DoorManager] Connected to Software Bus."
        );
        System.out.println(
                "[DoorManager] Managing Elevator " + elevator
        );
        // subscribe to messages for this elevator
        bus.subscribe(
                managerId,
                Topics.MOVE_DOOR,
                elevator
        );
        // connect the GUI and controller, then start polling the bus
        initializeDoor(doorGui);
    }

    // connect GUI and DoorController
    private void initializeDoor(DoorGUIMain doorGui) {
        gui = doorGui;
        // listen for sensor interactions from GUI
        gui.addListener(this::handleSensorChanged);
        controller = new DoorController(
                gui,
                elevator,
                doorSpeed,
                this::publishDoorStatus
        );
        controller.start();
        // begin receiving SoftwareBus messages
        startBusPolling();
        startStatusReports();
    }

    // report door, obstruction and overweight status now and every STATUS_EVERY_MS
    private void startStatusReports() {
        statusReporter = new Timeline(
                new KeyFrame(
                        Duration.ZERO,
                        event -> {
                            publishBusDoorState();
                            publishSensorStatus(Topics.OBSTRUCTION, obstructed);
                            publishSensorStatus(Topics.OVERWEIGHT, overweight);
                        }
                ),
                new KeyFrame(Duration.millis(STATUS_EVERY_MS))
        );
        statusReporter.setCycleCount(Timeline.INDEFINITE);
        statusReporter.play();
    }

    // start periodic SoftwareBus polling
    private void startBusPolling() {
        busPoller = new Timeline(
                new KeyFrame(
                        Duration.millis(POLL_INTERVAL_MS),
                        event -> readMessages()
                )
        );
        busPoller.setCycleCount(Timeline.INDEFINITE);
        busPoller.play();
    }

    // receive/process incoming messages
    private void readMessages() {
        readMessages(Topics.MOVE_DOOR);
    }

    // process queued messages for a topic
    private void readMessages(int topic) {
        Message message;
        while ((message = bus.getMsg(
                managerId,
                topic,
                elevator
        )) != null) {
            int body = message.body();
            switch (topic) {
                case Topics.MOVE_DOOR ->
                        executeDoorCommand(body);
                default ->
                        System.err.println(
                                "[DoorManager] Unexpected topic: " + topic
                        );
            }
        }
    }

    // send an incoming door command to DoorController
    private void executeDoorCommand(int command) {
        if (controller == null) {
            System.err.println(
                    "[DoorManager] Door controller is not ready."
            );
            return;
        }
        switch (command) {
            case DoorProtocol.OPEN -> {
                controller.openDoor();

                System.out.println(
                        "[DoorManager] Received OPEN command."
                );
            }
            case DoorProtocol.CLOSE -> {
                controller.closeDoor();
                System.out.println(
                        "[DoorManager] Received CLOSE command."
                );
            }
            default ->
                    System.err.println(
                            "[DoorManager] Unknown door command: " + command
                    );
        }
    }

    /**
     * Handles sensor state changes reported by the Door GUI.
     *
     * publishes obstruction and overweight sensor updates
     * when their states are changed through user interaction
     */
    private void handleSensorChanged(
            DoorSensor sensor,
            boolean active,
            boolean fromUser) {
        // only publish sensor changes triggered through the GUI
        if (!fromUser) {
            return;
        }
        switch (sensor) {
            case OBSTRUCTION -> {
                obstructed = active;
                publishSensorStatus(Topics.OBSTRUCTION, active);
                logSensor("obstruction", active);
            }
            case OVERLOAD -> {
                overweight = active;
                publishSensorStatus(Topics.OVERWEIGHT, active);
                logSensor("overweight", active);
            }
            default -> {
                // door position sensors are handled separately
            }
        }
    }

    /**
     * Publishes the current status of an obstruction or overweight sensor
     * through the Software Bus.
     * @param topic the sensor topic (OBSTRUCTION or OVERWEIGHT)
     * @param active true if the sensor is active; false otherwise
     */
    private void publishSensorStatus(int topic, boolean active) {
        if (topic != Topics.OBSTRUCTION && topic != Topics.OVERWEIGHT) {
            System.err.println("[DoorManager] Invalid sensor topic: " + topic);
            return;
        }
        int status = active
                ? DoorProtocol.SENSOR_ACTIVE
                : DoorProtocol.SENSOR_CLEAR;
        Message message = new Message(
                topic,
                elevator,
                status
        );
        bus.publish(managerId, message);
    }

    private void logSensor(String sensorName, boolean active) {
        System.out.println(
                "[DoorManager] Published " + sensorName
                        + " sensor status: "
                        + (active ? "ACTIVE" : "INACTIVE")
        );
    }

    // publish door state changes through SoftwareBus
    private void publishDoorStatus(int state) {
        doorState = state;
        publishBusDoorState();
        System.out.println(
                "[DoorManager] Elevator " + elevator + " door state: " + stateName(state)
        );
    }

    // the rest of the system only needs open (any amount) or fully closed
    private void publishBusDoorState() {
        int body = doorState == DoorProtocol.FULLY_CLOSED
                ? DoorProtocol.BUS_CLOSED
                : DoorProtocol.BUS_OPEN;
        bus.publish(managerId, new Message(Topics.DOOR_STATE, elevator, body));
    }

    private static String stateName(int state) {
        return switch (state) {
            case DoorProtocol.OPENING -> "OPENING";
            case DoorProtocol.CLOSING -> "CLOSING";
            case DoorProtocol.FULLY_OPEN -> "FULLY OPEN";
            case DoorProtocol.FULLY_CLOSED -> "FULLY CLOSED";
            default -> "STOPPED";
        };
    }

    // stop Door subsystem
    public void stop() {
        if (busPoller != null) {
            busPoller.stop();
        }
        if (statusReporter != null) {
            statusReporter.stop();
        }
        if (controller != null) {
            controller.stop();
        }
    }
}

