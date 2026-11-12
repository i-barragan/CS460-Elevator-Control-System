import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import javax.swing.*;

// shows elevator controls and status alongside the grid
public class CommandCenter extends JPanel {
    private static final Color BACKGROUND = new Color(45, 45, 45);
    private static final Color PANEL = new Color(190, 190, 190);
    private static final Color ALERT = new Color(185, 35, 35);
    private static final Font HEADING = new Font("SansSerif", Font.BOLD, 22);
    private static final Font STATUS = new Font("SansSerif", Font.BOLD, 15);
    private static final Dimension CONTROL_BUTTON_SIZE = new Dimension(100, 40);

    private final ElevatorGridPanel elevatorGrid = new ElevatorGridPanel();
    // keep each command button with its normal color so it can be restored on unlock
    private final Map<AbstractButton, Color> commandButtons = new LinkedHashMap<>();
    private final JLabel accessStatus = new JLabel();
    private final JPasswordField passwordField = new JPasswordField(16);
    private final JButton accessButton = new JButton();
    // these arrays use elevator numbers as indexes, starts at 1
    private final JToggleButton[] powerButtons = new JToggleButton[ElevatorGridPanel.NUM_ELEVATORS + 1];
    private final JLabel[] weightStatus = new JLabel[ElevatorGridPanel.NUM_ELEVATORS + 1];
    private final JLabel[] doorStatus = new JLabel[ElevatorGridPanel.NUM_ELEVATORS + 1];
    private final JLabel fireStatus = statusLabel("Fire: Unknown", "fire-status");

    public CommandCenter(ElevatorController controller) {
        Objects.requireNonNull(controller);
        setLayout(new BorderLayout(0, 20));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        setBackground(BACKGROUND);

        JPanel topBar = new JPanel();
        topBar.setBackground(PANEL);
        JLabel title = new JLabel("Elevator Controller", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 28));
        topBar.add(title);
        add(topBar, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridLayout(1, 2, 45, 0));
        content.setOpaque(false);
        content.add(elevatorGrid);
        content.add(controlPanel(controller));
        add(content, BorderLayout.CENTER);
        // start in view-only mode after the command buttons have been created
        setControlsUnlocked(false);
    }

    public ElevatorGridPanel getElevatorGrid() {
        return elevatorGrid;
    }

    private JPanel controlPanel(ElevatorController controller) {
        JPanel panel = new JPanel(new BorderLayout(0, 24));
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 25, 25, 25));
        JPanel elevators = new JPanel(new GridLayout(ElevatorGridPanel.NUM_ELEVATORS, 1, 0, 12));
        elevators.setOpaque(false);
        for (int elevator = 1; elevator <= ElevatorGridPanel.NUM_ELEVATORS; elevator++) {
            elevators.add(elevatorControls(elevator, controller));
        }
        panel.add(accessControls(controller), BorderLayout.NORTH);
        panel.add(elevators, BorderLayout.CENTER);
        panel.add(fireControls(controller), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel accessControls(ElevatorController controller) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        accessStatus.setName("access-status");
        accessStatus.setFont(STATUS);
        JLabel passwordLabel = new JLabel("Password");
        passwordLabel.setLabelFor(passwordField);
        passwordField.setName("control-password");
        passwordField.addActionListener(event -> submitPassword(controller));
        accessButton.setName("control-access");
        accessButton.setPreferredSize(CONTROL_BUTTON_SIZE);
        accessButton.setBackground(Color.DARK_GRAY);
        accessButton.setForeground(Color.WHITE);
        // the same button unlocks or locks the controls without moving the row
        accessButton.addActionListener(event -> {
            if (passwordField.isEnabled()) {
                submitPassword(controller);
            } else {
                controller.lockControls();
                passwordField.requestFocusInWindow();
            }
        });

        GridBagConstraints layout = new GridBagConstraints();
        layout.gridy = 0;
        // give extra space to the status so the password field and button stay aligned
        layout.weightx = 1;
        layout.fill = GridBagConstraints.HORIZONTAL;
        row.add(accessStatus, layout);
        layout.weightx = 0;
        layout.insets = new Insets(0, 12, 0, 0);
        row.add(passwordLabel, layout);
        row.add(passwordField, layout);
        row.add(accessButton, layout);
        return row;
    }

    private void submitPassword(ElevatorController controller) {
        // clear the field right away and let the manager check and erase the submitted password
        char[] password = passwordField.getPassword();
        passwordField.setText("");
        if (controller.unlockControls(password)) {
            accessButton.requestFocusInWindow();
        } else {
            accessStatus.setText("Incorrect password");
            accessStatus.setForeground(ALERT);
            passwordField.requestFocusInWindow();
        }
    }

    void refreshControlAccess(BooleanSupplier unlocked) {
        // read the latest lock state on the swing thread when the update runs
        onEdt(() -> setControlsUnlocked(unlocked.getAsBoolean()));
    }

    private void setControlsUnlocked(boolean unlocked) {
        // disable only command buttons so live status stays visible
        commandButtons.forEach((button, background) -> {
            button.setEnabled(unlocked);
            button.setBackground(unlocked ? background : Color.DARK_GRAY);
        });
        passwordField.setEnabled(!unlocked);
        accessStatus.setText(unlocked ? "Controls unlocked" : "Controls locked");
        accessStatus.setForeground(Color.DARK_GRAY);
        accessButton.setText(unlocked ? "Lock" : "Unlock");
    }

    private JPanel elevatorControls(int elevator, ElevatorController controller) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints layout = new GridBagConstraints();
        layout.fill = GridBagConstraints.HORIZONTAL;
        layout.weightx = 1;
        layout.gridx = 0;
        layout.gridy = 0;

        JPanel heading = new JPanel(new BorderLayout(15, 0));
        heading.setOpaque(false);
        JLabel label = new JLabel("Elevator " + elevator);
        label.setFont(HEADING);
        heading.add(label, BorderLayout.WEST);
        JToggleButton power = new JToggleButton("ON");
        power.setName("power-" + elevator);
        power.setPreferredSize(CONTROL_BUTTON_SIZE);
        power.setForeground(Color.WHITE);
        power.addActionListener(event -> {
            // the selected state means OFF, show the request now and apply later power reports as they arrive
            boolean on = !power.isSelected();
            setPowered(elevator, on);
            controller.setPowered(elevator, on);
        });
        powerButtons[elevator] = power;
        commandButtons.put(power, Color.DARK_GRAY);
        heading.add(power, BorderLayout.EAST);
        row.add(heading, layout);

        // "door ajar" reports are separate from "door open" state
        JPanel statuses = new JPanel(new GridLayout(1, 2, 12, 0));
        statuses.setOpaque(false);
        weightStatus[elevator] = statusLabel("Weight: Unknown", "weight-status-" + elevator);
        doorStatus[elevator] = statusLabel("Door: Unknown", "door-status-" + elevator);
        statuses.add(weightStatus[elevator]);
        statuses.add(doorStatus[elevator]);
        layout.gridy = 1;
        layout.insets = new Insets(12, 0, 0, 0);
        row.add(statuses, layout);
        return row;
    }

    private JPanel fireControls(ElevatorController controller) {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(150, 150, 150)),
            BorderFactory.createEmptyBorder(20, 0, 0, 0)
        ));
        JPanel heading = new JPanel(new BorderLayout(15, 0));
        heading.setOpaque(false);
        JLabel title = new JLabel("Fire controls");
        title.setFont(HEADING);
        heading.add(title, BorderLayout.WEST);
        heading.add(fireStatus, BorderLayout.EAST);
        panel.add(heading, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new GridLayout(1, 3, 10, 0));
        buttons.setOpaque(false);
        // these buttons send requests, fire status changes when a report arrives
        buttons.add(commandButton("FIRE", ALERT, controller::activateFire));
        buttons.add(commandButton("TEST ALARM", Color.DARK_GRAY, controller::testAlarm));
        buttons.add(commandButton("Reset Fire", Color.DARK_GRAY, controller::resetFire));
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JButton commandButton(String text, Color background, Runnable command) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(130, 46));
        button.setForeground(Color.WHITE);
        button.addActionListener(event -> command.run());
        commandButtons.put(button, background);
        return button;
    }

    private static JLabel statusLabel(String text, String name) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setName(name);
        label.setOpaque(true);
        label.setBackground(PANEL);
        label.setForeground(Color.DARK_GRAY);
        label.setFont(STATUS);
        label.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.DARK_GRAY, 2),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        return label;
    }

    public void setPowered(int elevator, boolean on) {
        checkElevator(elevator);
        onEdt(() -> {
            powerButtons[elevator].setSelected(!on);
            powerButtons[elevator].setText(on ? "ON" : "OFF");
            elevatorGrid.setPowered(elevator, on);
        });
    }

    public void setOverweight(int elevator, boolean overweight) {
        checkElevator(elevator);
        onEdt(() -> showStatus(weightStatus[elevator], overweight ? "OVERWEIGHT" : "Weight: Normal", overweight));
    }

    public void setDoorAjar(int elevator, boolean ajar) {
        checkElevator(elevator);
        onEdt(() -> showStatus(doorStatus[elevator], ajar ? "DOOR AJAR" : "Door: Normal", ajar));
    }

    public void setFireActive(boolean active) {
        onEdt(() -> showStatus(fireStatus, active ? "FIRE ACTIVE" : "Fire: Clear", active));
    }

    private static void showStatus(JLabel label, String text, boolean active) {
        label.setText(text);
        if (active) {
            //Alert state: Red text, red border:
            label.setBackground(PANEL);
            label.setForeground(ALERT);
            label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ALERT, 2),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
            ));
        } else {
            //Normal state: Dark gray text, dark gray border:
            label.setBackground(PANEL);
            label.setForeground(Color.DARK_GRAY);
            label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.DARK_GRAY, 2),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
            ));
        }
    }

    private static void checkElevator(int elevator) {
        if (elevator < 1 || elevator > ElevatorGridPanel.NUM_ELEVATORS) {
            throw new IllegalArgumentException("Elevator must be 1-" + ElevatorGridPanel.NUM_ELEVATORS + ", got " + elevator);
        }
    }

    // bus reports arrive on the worker, swing components update on the event thread
    private static void onEdt(Runnable update) {
        if (SwingUtilities.isEventDispatchThread()) update.run();
        else SwingUtilities.invokeLater(update);
    }
}
