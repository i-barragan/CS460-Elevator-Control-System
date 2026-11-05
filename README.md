# CS460-Elevator-Control-System
Elevator Control System project for CS460 Software Engineering

main class is Main

Use JDK 25

Compile:
javac -d out src/SoftwareBus/*.java src/ElevatorController/*.java

Run with a router:
java -cp out Main localhost 5000

Run without a router:
java -cp out Main

Run the demo:
java -cp out Main --demo


tests:

run BusCommands

in its terminal enter these 1 by 1:
start 5000
makeBus localhost 5000
register 0
subscribe 0 0 5 1
subscribe 0 0 6 0

launch Main localhost 5000

enter these in BusCommands:
publish 0 0 1 1 7 - elevator 1 moves
publish 0 0 2 1 1 - elevator 1 opens it doors
publish 0 0 3 1 0 - elevator 1 shows idle
publish 0 0 4 1 0 - elevator 1 turns off

click its power button to turn it on again
then enter getMsg 0 0 5 1 in BusCommands
expect 5_1_1

click test alarm
then enter getMsg 0 0 6 0 in BusCommands
expect 6_0_1

click reset fire
then enter getMsg 0 0 6 0 in BusCommands
expect 6_0_0

publish 0 0 7 0 0 - changes fire status to clear
publish 0 0 8 1 0 - changes elevator 1 weight to normal
publish 0 0 9 1 0 - changes elevator 1 door to normal

