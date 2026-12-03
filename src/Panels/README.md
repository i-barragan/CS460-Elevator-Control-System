# CS-481-T10-Elevator-Project

Hall panel and cabin panels (Team 10). Needs the router running first.

```sh
javac --module-path $PATH_TO_FX --add-modules javafx.controls,javafx.media -d bin/panels src/Panels/*.java
java --module-path $PATH_TO_FX --add-modules javafx.controls,javafx.media -cp bin/panels Main localhost 8080
```

Opens two windows: the hall panel (arrows change floors) and the cabin panels (arrows change elevators).
See `Pfd.java` for the topics the panels send and listen to.

Sounds are loaded from a `sounds/` folder next to where you run it (`buzzer.mp3`, `chime.mp3`,
`firealarm.mp3`). Without it the panels still work, just silently.
