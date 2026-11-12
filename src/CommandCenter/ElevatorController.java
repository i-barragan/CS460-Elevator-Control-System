// commands the dashboard can request through the manager
public interface ElevatorController {
    // return whether the password was accepted and clear the submitted array
    boolean unlockControls(char[] password);
    void lockControls();
    void setPowered(int elevator, boolean on);
    void activateFire();
    void testAlarm();
    void resetFire();
}
