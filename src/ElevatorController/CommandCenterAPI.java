package src;

//Everything the Command Center can tell the elevator system to do.
//Right now the Simulator implements this, later the real ECS will.
//The GUI only talks to this, so swapping the simulator out doesn't change the GUI.
public interface CommandCenterAPI {
    //Turn one elevator on or off (elevator is 1-4)
    void setElevatorPower(int elevator, boolean on);

    //Real fire: every elevator goes to floor 1 and opens its doors
    void triggerFire();

    //Fire drill, alarm goes off but elevators keep running
    void testFireAlarm();

    //Back to normal mode
    void resetFireAlarm();
}
