import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.swing.*;

// connects the dashboard to the bus and implements its command interface
public class Manager implements ElevatorController, AutoCloseable {
    // one shared password unlocks the controls for this session
    private static final char[] CONTROL_PASSWORD = "admin!".toCharArray();
    private static final int[] STATUS_TOPICS = {
        ElevatorMessages.FLOOR, ElevatorMessages.DOORS,
        ElevatorMessages.DIRECTION, ElevatorMessages.POWER,
        ElevatorMessages.OVERWEIGHT, ElevatorMessages.DOOR_AJAR
    };

    private final SoftwareBus bus;
    private final CommandCenter gui;
    private final ScheduledExecutorService busWorker;
    private final boolean[] hasDirectionReport = new boolean[ElevatorGridPanel.NUM_ELEVATORS + 1];
    // each manager starts locked and shares its lock state across threads
    private volatile boolean controlsUnlocked;
    private UUID id;
    private JFrame frame;
    private Timer demoTimer;

    public Manager() {
        this(new SoftwareBus());
    }

    public Manager(SoftwareBus bus) {
        this.bus = Objects.requireNonNull(bus);
        // run bus calls in order on one worker
        busWorker = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "elevator-controller-bus");
            thread.setDaemon(true);
            return thread;
        });
        gui = new CommandCenter(this);
        busWorker.scheduleWithFixedDelay(() -> {
            if (id == null) subscribeToStatus();
            receiveMessages();
        }, 0, 50, TimeUnit.MILLISECONDS);
    }

    private void subscribeToStatus() {
        id = bus.register();
        for (int topic : STATUS_TOPICS) {
            for (int elevator = 1; elevator <= ElevatorGridPanel.NUM_ELEVATORS; elevator++) {
                bus.subscribe(id, topic, elevator);
            }
        }
        bus.subscribe(id, ElevatorMessages.FIRE_STATUS, 0);
    }

    public void run() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::run);
            return;
        }
        if (frame != null || busWorker.isShutdown()) return;
        frame = new JFrame("Elevator Controller");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                close();
            }
        });
        Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.min(1440, desktop.width);
        int height = Math.min(900, desktop.height);
        frame.setBounds(desktop.x + (desktop.width - width) / 2,
            desktop.y + (desktop.height - height) / 2, width, height);
        frame.add(gui);
        frame.setVisible(true);
    }

    // demo mode simulates movement and doors directly in the dashboard
    public void runTest() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::runTest);
            return;
        }
        run();
        if (demoTimer != null || busWorker.isShutdown()) return;
        ElevatorGridPanel grid = gui.getElevatorGrid();
        Random random = new Random();
        demoTimer = new Timer(1500, event -> {
            int elevator = random.nextInt(ElevatorGridPanel.NUM_ELEVATORS) + 1;
            ElevatorCar car = grid.getCar(elevator);
            if (!car.isPoweredOn()) return;
            if (car.isDoorsOpen() || random.nextBoolean()) {
                grid.setDoorsOpen(elevator, false);
                grid.moveElevator(elevator, random.nextInt(ElevatorGridPanel.NUM_FLOORS) + 1);
            } else {
                grid.setDirection(elevator, ElevatorCar.Direction.IDLE);
                grid.setDoorsOpen(elevator, true);
            }
        });
        demoTimer.start();
    }

    @Override
    public synchronized boolean unlockControls(char[] password) {
        // compare the password as typed and wipe the submitted characters after checking
        boolean accepted = Arrays.equals(CONTROL_PASSWORD, password);
        if (password != null) Arrays.fill(password, '\0');
        if (!accepted || busWorker.isShutdown()) return false;
        controlsUnlocked = true;
        gui.refreshControlAccess(() -> controlsUnlocked);
        return true;
    }

    @Override
    public synchronized void lockControls() {
        // block new commands before updating the dashboard
        controlsUnlocked = false;
        gui.refreshControlAccess(() -> controlsUnlocked);
    }

    private synchronized void publish(int topic, int subtopic, int body) {
        // reject locked commands before logging or queuing them on the bus
        if (!controlsUnlocked) return;
        busWorker.execute(() -> {
            System.out.println("GUI sent -> Topic: " + topic + " | Subtopic: " + subtopic + " | Body: " + body);
            bus.publish(id, new Message(topic, subtopic, body));
        });
    }

    @Override
    public void setPowered(int elevator, boolean on) {
        if (elevator < 1 || elevator > ElevatorGridPanel.NUM_ELEVATORS) {
            throw new IllegalArgumentException("Elevator must be 1-" + ElevatorGridPanel.NUM_ELEVATORS + ", got " + elevator);
        }
        publish(ElevatorMessages.POWER_COMMAND, elevator, on ? 1 : 0);
    }

    // fire commands use body 2 to activate, 1 to test, and 0 to reset
    @Override
    public void activateFire() {
        publish(ElevatorMessages.FIRE_COMMAND, 0, 2);
    }

    @Override
    public void testAlarm() {
        publish(ElevatorMessages.FIRE_COMMAND, 0, 1);
    }

    @Override
    public void resetFire() {
        publish(ElevatorMessages.FIRE_COMMAND, 0, 0);
    }

    private void receiveMessages() {
        for (int topic : STATUS_TOPICS) {
            for (int elevator = 1; elevator <= ElevatorGridPanel.NUM_ELEVATORS; elevator++) {
                receiveMessages(topic, elevator);
            }
        }
        receiveMessages(ElevatorMessages.FIRE_STATUS, 0);
    }

    private void receiveMessages(int topic, int subtopic) {
        // limit each batch so a busy topic leaves time for other updates and commands
        for (int count = 0; count < 32; count++) {
            Message message = bus.getMsg(id, topic, subtopic);
            if (message == null) break;
            updateStatus(message);
        }
    }

    // check the message before forwarding status to the dashboard
    private void updateStatus(Message message) {
        ElevatorGridPanel grid = gui.getElevatorGrid();
        int elevator = message.subtopic();
        int value = message.body();
        switch (message.topic()) {
            case ElevatorMessages.FLOOR -> {
                if (value >= 1 && value <= ElevatorGridPanel.NUM_FLOORS) {
                    grid.moveElevator(elevator, value, !hasDirectionReport[elevator]);
                }
            }
            case ElevatorMessages.DOORS -> {
                if (value == 0 || value == 1) grid.setDoorsOpen(elevator, value == 1);
            }
            case ElevatorMessages.DIRECTION -> {
                ElevatorCar.Direction direction = switch (value) {
                    case -1 -> ElevatorCar.Direction.DOWN;
                    case 0 -> ElevatorCar.Direction.IDLE;
                    case 1 -> ElevatorCar.Direction.UP;
                    default -> null;
                };
                if (direction != null) {
                    hasDirectionReport[elevator] = true;
                    grid.setDirection(elevator, direction);
                }
            }
            case ElevatorMessages.POWER -> {
                if (value == 0 || value == 1) gui.setPowered(elevator, value == 1);
            }
            case ElevatorMessages.FIRE_STATUS -> {
                if (value == 0 || value == 1) gui.setFireActive(value == 1);
            }
            case ElevatorMessages.OVERWEIGHT -> {
                if (value == 0 || value == 1) gui.setOverweight(elevator, value == 1);
            }
            case ElevatorMessages.DOOR_AJAR -> {
                if (value == 0 || value == 1) gui.setDoorAjar(elevator, value == 1);
            }
        }
    }

    @Override
    public synchronized void close() {
        controlsUnlocked = false;
        busWorker.shutdownNow();
        SwingUtilities.invokeLater(() -> {
            if (demoTimer != null) demoTimer.stop();
            if (frame != null && frame.isDisplayable()) frame.dispose();
        });
    }
}
