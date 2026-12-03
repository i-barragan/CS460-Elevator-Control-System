# Door Subsystem - Team 9

Simulates the door for each elevator. All four doors show side by side in one window. Needs the router running first.

```sh
javac --module-path $PATH_TO_FX --add-modules javafx.controls -d bin/door src/Door/*.java
java --module-path $PATH_TO_FX --add-modules javafx.controls -cp bin/door Main localhost 8080
```

- Listens for `MOVE_DOOR` (subtopic = elevator, body 1 open / 0 close).
- Publishes `DOOR_STATE` (1 = open any amount, 0 = fully closed). The detailed states (opening, closing,
  fully open, fully closed, stopped) are shown in the window and printed in the terminal.
- Click **Overload** or the obstruction sensor on a door to publish `OVERWEIGHT` / `OBSTRUCTION` (1 on, 0 off).
- Repeats `DOOR_STATE`, `OBSTRUCTION` and `OVERWEIGHT` every 2 seconds.
- Press **G** to show or hide the grid.
