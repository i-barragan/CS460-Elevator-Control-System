package src;
import java.awt.*;
import javax.swing.*;

public class CommandCenter extends JPanel {
    //Building map on the left (other classes use this to move elevators / open doors):
    private final ElevatorGridPanel elevatorGrid = new ElevatorGridPanel();

    //Every button and status box uses this size so they line up
    private static final Dimension CONTROL_SIZE = new Dimension(150, 45);
    //Hardcoded for now, would come from the building's account system later
    private static final String MANAGER_PASSWORD = "admin460";

    private CommandCenterAPI api;
    private boolean loggedIn = false;
    private final JLabel[] doorLabels = new JLabel[5]; //index 0 not used
    private final JLabel fireStatusLabel = makeStatusLabel("OFF");
    private final JLabel accessLabel = makeStatusLabel("VIEW ONLY");
    private final JButton loginBtn = new JButton("Log In");
    //Buttons that are locked until login:
    private final java.util.ArrayList<AbstractButton> controls = new java.util.ArrayList<>();

    public ElevatorGridPanel getElevatorGrid() {
        return elevatorGrid;
    }

    public CommandCenter() {
        //Layout:
        this.setLayout(new GridBagLayout());
        this.setBackground(new Color(45, 45, 45));
        GridBagConstraints gbc = new GridBagConstraints();
        //Forces elements to fill grid cells
        gbc.fill = GridBagConstraints.BOTH;

        //Top Bar:
        JPanel topBar = new JPanel();
        topBar.setBackground(new Color(190,190,190));
        gbc.insets = new Insets(20, 20, 20, 20);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.weighty = 0.05;
        gbc.insets = new Insets(20,20,20,20);
        JLabel titleLabel = new JLabel("Elevator Controller", SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        topBar.add(titleLabel);
        this.add(topBar, gbc);

        //Left Panel (floor grid with elevators):
        JPanel leftPanel = elevatorGrid;
        leftPanel.setPreferredSize(new Dimension(0, 0));
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.weightx = 0.5;
        gbc.weighty = 0.95;
        gbc.insets = new Insets(0, 20, 20, 25);
        this.add(leftPanel,gbc);

        //Right Panel:
        JPanel rightPanel = new JPanel();
        rightPanel.setBackground(new Color(190, 190, 190));
        rightPanel.setPreferredSize(new Dimension(0, 0));
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.weightx = 0.5;
        gbc.weighty = 0.95;
        gbc.insets = new Insets(0,25,20,20);
        //Inner grid (3 columns: name | status | button):
        rightPanel.setLayout(new GridBagLayout());
        GridBagConstraints innerGbc = new GridBagConstraints();
        innerGbc.insets = new Insets(12,15,12,15);
        innerGbc.fill = GridBagConstraints.NONE;

        //Login row:
        innerGbc.gridy = 0;
        innerGbc.gridx = 0;
        innerGbc.anchor = GridBagConstraints.WEST;
        rightPanel.add(makeNameLabel("Access"), innerGbc);
        innerGbc.gridx = 1;
        innerGbc.anchor = GridBagConstraints.CENTER;
        rightPanel.add(accessLabel, innerGbc);
        innerGbc.gridx = 2;
        styleButton(loginBtn, Color.DARK_GRAY);
        loginBtn.addActionListener(e -> loginOrLogout());
        rightPanel.add(loginBtn, innerGbc);

        //Column headers:
        innerGbc.gridy = 1;
        innerGbc.insets = new Insets(30,15,5,15);
        innerGbc.gridx = 1;
        rightPanel.add(makeHeader("Doors"), innerGbc);
        innerGbc.gridx = 2;
        rightPanel.add(makeHeader("Power"), innerGbc);
        innerGbc.insets = new Insets(12,15,12,15);

        //Loop to generate a row for each elevator:
        for(int i = 1; i <= 4; i++){
            innerGbc.gridy = i + 1;
            //Elevator Label:
            innerGbc.gridx = 0;
            innerGbc.anchor = GridBagConstraints.WEST;
            rightPanel.add(makeNameLabel("Elevator " + i), innerGbc);
            //Door status:
            innerGbc.gridx = 1;
            innerGbc.anchor = GridBagConstraints.CENTER;
            doorLabels[i] = makeStatusLabel("CLOSED");
            rightPanel.add(doorLabels[i], innerGbc);
            //On/Off button:
            innerGbc.gridx = 2;
            JToggleButton powerBtn = new JToggleButton("ON");
            styleButton(powerBtn, Color.DARK_GRAY);
            final int elevatorNum = i; //lambdas need a final copy of i
            powerBtn.addActionListener(e -> {
                //Toggle "selected" means the user switched it OFF
                boolean on = !powerBtn.isSelected();
                powerBtn.setText(on ? "ON" : "OFF");
                api.setElevatorPower(elevatorNum, on);
            });
            rightPanel.add(powerBtn, innerGbc);
            controls.add(powerBtn);
        }

        //Fire alarm status row:
        innerGbc.gridy = 6;
        innerGbc.insets = new Insets(50,15,12,15);
        innerGbc.gridx = 0;
        innerGbc.anchor = GridBagConstraints.WEST;
        rightPanel.add(makeNameLabel("Fire Alarm"), innerGbc);
        innerGbc.gridx = 1;
        innerGbc.anchor = GridBagConstraints.CENTER;
        rightPanel.add(fireStatusLabel, innerGbc);

        //Fire buttons (all same size, one per column):
        innerGbc.gridy = 7;
        innerGbc.insets = new Insets(12,15,12,15);
        JButton fireBtn = new JButton("FIRE");
        styleButton(fireBtn, Color.RED);
        fireBtn.addActionListener(e -> api.triggerFire());
        innerGbc.gridx = 0;
        rightPanel.add(fireBtn, innerGbc);

        JButton testAlarmBtn = new JButton("Test Alarm");
        styleButton(testAlarmBtn, Color.DARK_GRAY);
        testAlarmBtn.addActionListener(e -> api.testFireAlarm());
        innerGbc.gridx = 1;
        rightPanel.add(testAlarmBtn, innerGbc);

        JButton resetFireBtn = new JButton("Reset Fire");
        styleButton(resetFireBtn, Color.DARK_GRAY);
        resetFireBtn.addActionListener(e -> api.resetFireAlarm());
        innerGbc.gridx = 2;
        rightPanel.add(resetFireBtn, innerGbc);

        controls.add(fireBtn);
        controls.add(testAlarmBtn);
        controls.add(resetFireBtn);

        this.add(rightPanel, gbc);

        //Start locked until the manager logs in:
        setControlsEnabled(false);
    }

    //Simulator / ECS hands itself in here so the buttons have something to call
    public void setApi(CommandCenterAPI api) {
        this.api = api;
    }

    // Status updates called by the simulator

    //Updates the door picture on the grid AND the OPEN/CLOSED label
    public void showDoors(int elevator, boolean open) {
        elevatorGrid.setDoorsOpen(elevator, open);
        SwingUtilities.invokeLater(() -> doorLabels[elevator].setText(open ? "OPEN" : "CLOSED"));
    }

    //status is "OFF", "TEST", or "FIRE"
    public void showFireStatus(String status) {
        SwingUtilities.invokeLater(() -> {
            fireStatusLabel.setText(status);
            if (status.equals("FIRE")) fireStatusLabel.setBackground(Color.RED);
            else if (status.equals("TEST")) fireStatusLabel.setBackground(new Color(220, 140, 0));
            else fireStatusLabel.setBackground(Color.DARK_GRAY);
        });
    }

    // Login

    private void loginOrLogout() {
        if (loggedIn) {
            loggedIn = false;
            setControlsEnabled(false);
            return;
        }
        JPasswordField passwordField = new JPasswordField();
        int choice = JOptionPane.showConfirmDialog(this, passwordField,
                "Manager Password", JOptionPane.OK_CANCEL_OPTION);
        if (choice != JOptionPane.OK_OPTION) return;

        String typed = new String(passwordField.getPassword());
        if (typed.equals(MANAGER_PASSWORD)) {
            loggedIn = true;
            setControlsEnabled(true);
        } else {
            JOptionPane.showMessageDialog(this, "Wrong password, view only.");
        }
    }

    //Locks or unlocks every manager control
    private void setControlsEnabled(boolean enabled) {
        for (AbstractButton b : controls) {
            b.setEnabled(enabled);
        }
        accessLabel.setText(enabled ? "MANAGER" : "VIEW ONLY");
        loginBtn.setText(enabled ? "Log Out" : "Log In");
    }

    // Helpers so everything is the same size

    private static JLabel makeNameLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 22));
        return label;
    }

    private static JLabel makeHeader(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 16));
        return label;
    }

    //Black "pill" that shows a status like OPEN / CLOSED
    private static JLabel makeStatusLabel(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(Color.DARK_GRAY);
        label.setForeground(Color.WHITE);
        label.setFont(new Font("SansSerif", Font.BOLD, 14));
        label.setPreferredSize(CONTROL_SIZE);
        return label;
    }

    private static void styleButton(AbstractButton b, Color color) {
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setPreferredSize(CONTROL_SIZE);
        b.setFocusPainted(false);
    }
}