# CS460 Elevator Control System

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
