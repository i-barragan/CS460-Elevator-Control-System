# CS460 Elevator Control System

## Running the full system

*Use JDK 25. ElevatorMotion and Panels also need the JavaFX SDK. Point `PATH_TO_FX` at its `lib` folder
(the VS Code tasks default to `~/javafx-sdk-25/lib`):*

```sh
export PATH_TO_FX=/path/to/javafx-sdk-25/lib
```

In VS Code: **Terminal > Run Task > Run All**. That starts the router on port 8080, then the Command Center,
Control Center, Elevator Controller (elevators 1-4), Elevator Motion (elevators 1-4, no window), the Doors
(all 4 in one window) and the Panels.

To do it by hand, start the router first, then the rest in any order, each in its own terminal:

```sh
javac -d bin/router src/Router/*.java
javac -d bin/controlcenter src/ControlCenter/ControlCenter/*.java
javac -d bin/commandcenter src/CommandCenter/*.java
javac -d bin/elevatorcontroller src/ElevatorController/*.java
javac --module-path $PATH_TO_FX --add-modules javafx.controls -d bin/elevatormotion src/ElevatorMotion/*.java
javac --module-path $PATH_TO_FX --add-modules javafx.controls,javafx.media -d bin/panels src/Panels/*.java
javac --module-path $PATH_TO_FX --add-modules javafx.controls -d bin/door src/Door/*.java

java -cp bin/router BusCommands            # then type: start 8080
java -cp bin/controlcenter Main localhost 8080
java -cp bin/commandcenter Main localhost 8080
java -cp bin/elevatorcontroller Main localhost 8080
java -cp bin/elevatormotion Main localhost 8080
java --module-path $PATH_TO_FX --add-modules javafx.controls,javafx.media -cp bin/panels Main localhost 8080
java --module-path $PATH_TO_FX --add-modules javafx.controls -cp bin/door Main localhost 8080
```

Start everything fresh together. Every module assumes all elevators start stopped at floor 1, so restarting
just one of them while the others keep running can put them out of sync.

To watch elevator 1 in the motion simulation window, run **Run ElevatorMotion GUI (Elevator 1)** instead of
**Run ElevatorMotion** (it runs elevators 2-4 without a window and elevator 1 in the window).

How the pieces talk (subtopic is the elevator number unless noted):

| From | Topic | Body | To |
| --- | --- | --- | --- |
| Hall panel | `REQUEST` (subtopic = floor) | 1 up, 2 down | Control Center |
| Cabin panel | `FLOOR_BUTTON` | floor | Control Center |
| Hall panel, Command Center | `FIRE` (subtopic 0) | 1 on, 0 off | Control Center, panels, Command Center |
| Control Center | `GO_TO` / `SERVICE` | floor | Elevator Controller, panels |
| Control Center | `CLEAR_BUTTON` | floor | Cabin panel |
| Control Center | `HALL_CLEAR_BUTTON` (subtopic = floor) | 1 up, 2 down | Hall panel |
| Elevator Controller | `MOTION_COMMAND` | start/stop/nudge | Elevator Motion |
| Elevator Motion | `ALIGNMENT` / `STOPPED` | sensors / 1 stopped | Elevator Controller |
| Elevator Controller | `ARRIVED` | floor | Control Center, Command Center, panels |
| Elevator Controller | `BEEP` | floor | Hall panel |
| Elevator Controller | `MOVE_DOOR` | 1 open, 0 close | Door |
| Door | `DOOR_STATE` | 1 open (any amount), 0 fully closed | Elevator Controller, Command Center |
| Door | `OBSTRUCTION` / `OVERWEIGHT` | 1 on, 0 off | Elevator Controller, Command Center, cabin panel |
| Command Center | `ELEVATOR_START` | 0 on, 1 off | Control Center, panels |

Turning an elevator **off** in the Command Center lets it finish the trip it's on, then it takes no new calls
(its hall calls go to another elevator). Turning it back **on** picks up its waiting cabin calls.

In the Doors window, click **Overload** or the obstruction sensor (the circle) on a door to turn that sensor
on. While it's on, the Elevator Controller won't close that door. The Door reports its state and sensors every
2 seconds so the Command Center always shows a value.

## Command Center and harness

*Use JDK 25 and run from root:*

```sh
javac -d out/command-center src/CommandCenter/*.java
javac -d out/router src/Router/*.java
javac -d out/harness-publish src/HarnessPublish/*.java src/CommandCenter/ElevatorMessages.java
javac -d out/harness-subscribe src/HarnessSubscribe/*.java src/CommandCenter/ElevatorMessages.java
```


*Start the Command Center:*

```sh
java -cp out/command-center Main
java -cp out/command-center Main --demo
java -cp out/command-center Main localhost 5000
```

The dashboard starts in view only mode. Enter `admin!` to enable the controls. Select **Lock** to disable them.


*Bus demo:*

In 4 seperate terminals, run:
1. `java -cp out/router BusCommands` then `start 5000` then wait for `Router listening on port 5000`
2. `java -cp out/harness-subscribe SubscribeMain` then wait for `Subscriber ready`
3. `java -cp out/command-center Main localhost 5000` then wait for the dashboard
4. `java -cp out/harness-publish PublishMain` then wait for `Publisher ready` then press Enter for each step

The bus does not replay reports sent before the dashboard subscribes.

Keep the dashboard locked through the five steps to see updates visually. The subscriber prints no commands during status playback. After the demo, unlock the dashboard and try all controls. The subscriber prints each command. The demo reports and the dashboard commands are independent. Use the publisher steps to change the reported fire status.

Both harnesses are set to use localhost 5000 and accept an host port pair. Type `q` to exit the publisher early, or press Ctrl+C to stop either harness.

Router may show `Connection reset` after a harness exits, this is just for that harness


*Manual tests:*

Start the bus test console with `java -cp out/router BusCommands`

```text
start 5000
makeBus localhost 5000
register 0
subscribe 0 0 5 1
subscribe 0 0 6 0
```

In another terminal, run `java -cp out/command-center Main localhost 5000`

```text
publish 0 0 1 1 7
publish 0 0 2 1 1
publish 0 0 3 1 0
publish 0 0 4 1 0
publish 0 0 7 0 0
publish 0 0 8 1 0
publish 0 0 9 1 0
```
Elevator 1 should move to floor 7, open, show idle, and report that power is off. Fire, weight, and door status should update while the dashboard is locked.

Unlock the dashboard and check the outgoing commands.

Turn elevator 1 on -> `getMsg 0 0 5 1` : `5_1_1`
Select **FIRE** -> `getMsg 0 0 6 0` : `6_0_2`
Select **TEST ALARM** -> `getMsg 0 0 6 0` : `6_0_1`
Select **RESET FIRE** -> `getMsg 0 0 6 0` : `6_0_0`
