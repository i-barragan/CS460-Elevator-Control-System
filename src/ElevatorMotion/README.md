### Running the project

Simulates the motor and shaft sensors for each elevator. Needs the router running first.

`Main` runs without a window (no JavaFX needed) and simulates all 4 elevators:

```sh
javac --module-path $PATH_TO_FX --add-modules javafx.controls -d bin/elevatormotion src/ElevatorMotion/*.java
java -cp bin/elevatormotion Main localhost 8080              # elevators 1-4
```

`GuiMain` shows one elevator in the simulation window. Don't run the same elevator in both, so leave it out
of `Main`:

```sh
java -cp bin/elevatormotion Main localhost 8080 2 3 4
java --module-path $PATH_TO_FX --add-modules javafx.controls -cp bin/elevatormotion GuiMain localhost 8080 1
```

- Listens for `MOTION_COMMAND` (subtopic = elevator).
- Publishes `ALIGNMENT` and `STOPPED` back to the Elevator Controller.
