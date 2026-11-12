# CS460 Elevator Control System

*Use JDK 25 and run from root:*

```sh
javac -d out/command-center src/CommandCenter/*.java
javac -d out/router src/Router/*.java
```

*Start the Command Center:*

```sh
java -cp out/command-center Main
java -cp out/command-center Main --demo
java -cp out/command-center Main localhost 5000
```

The dashboard starts in view only mode. Enter `admin!` to enable the controls. Select **Lock** to disable them.

*Tests:*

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