### Running the project

Runs the Elevator Controller for all 4 elevators. Needs the router running first, and Elevator Motion running
for the cabins to actually move.

```sh
javac -d bin/elevatorcontroller src/ElevatorController/*.java
java -cp bin/elevatorcontroller Main localhost 8080          # elevators 1-4
java -cp bin/elevatorcontroller Main localhost 8080 1 2      # only elevators 1 and 2
```

- Listens for `GO_TO` and `SERVICE` from the Control Center (subtopic = elevator).
- Sends `MOTION_COMMAND` to Elevator Motion and reads `ALIGNMENT` / `STOPPED` back.
- Publishes `ARRIVED` (body = floor number) when it passes or stops at a floor, `BEEP` when it stops,
  and `MOVE_DOOR` to open/close the doors.
