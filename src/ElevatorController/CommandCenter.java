package src;
import java.awt.*;
import javax.swing.*;

public class CommandCenter extends JPanel {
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

        //Left Panel:
        JPanel leftPanel = new JPanel();
        leftPanel.setBackground(new Color(190, 190, 190));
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
        //Inner grid:
        rightPanel.setLayout(new GridBagLayout());
        GridBagConstraints innerGbc = new GridBagConstraints();
        innerGbc.insets = new Insets(20,15,20,15);
        innerGbc.fill = GridBagConstraints.NONE;
        //Loop to generate Elevator buttons:
        for(int i = 1; i <= 4; i++){
            innerGbc.gridy = i;
            //Elevator Label:
            innerGbc.gridx = 0;
            //Align text to left:
            innerGbc.anchor = GridBagConstraints.WEST;
            JLabel elevatorLabel = new JLabel("Elevator "+ i);
            elevatorLabel.setFont(new Font("SansSerif", Font.BOLD,22));
            rightPanel.add(elevatorLabel, innerGbc);
            //On/Off button:
            innerGbc.gridx = 1;
            innerGbc.anchor = GridBagConstraints.EAST;
            JToggleButton powerBtn = new JToggleButton("ON");
            powerBtn.setPreferredSize(new Dimension(100, 40));
            powerBtn.setBackground(Color.DARK_GRAY);
            powerBtn.setForeground(Color.WHITE);
            rightPanel.add(powerBtn, innerGbc);
        }
        //Fire Controls:
        innerGbc.gridy = 5;
        innerGbc.insets = new Insets(80,10,10,10);
        innerGbc.anchor = GridBagConstraints.CENTER;
        //Test Button:
        innerGbc.gridx = 0;
        JButton testAlarmBtn = new JButton("TEST ALARM");
        testAlarmBtn.setBackground(Color.RED);
        testAlarmBtn.setForeground(Color.WHITE);
        testAlarmBtn.setPreferredSize(new Dimension(150,50));
        rightPanel.add(testAlarmBtn, innerGbc);
        //Reset Fire Button:
        innerGbc.gridx = 1;
        JButton resetFireBtn = new JButton("Reset Fire");
        resetFireBtn.setBackground(Color.DARK_GRAY);
        resetFireBtn.setForeground(Color.WHITE);
        resetFireBtn.setPreferredSize(new Dimension(150, 50));
        rightPanel.add(resetFireBtn, innerGbc);
        this.add(rightPanel, gbc);
    }
}