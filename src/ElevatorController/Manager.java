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
    }
}