import java.util.NavigableSet;
import java.util.TreeSet;
import java.util.UUID;


public class Elevators {
    private final int[] currentFloor;
    private final int[] serviceFloor;
    private final Direction[] direction;
    private final boolean[] powered;
    private final NavigableSet<Integer>[] pendingStops;

    private final SoftwareBus bus;
    private final UUID id;

    public Elevators(SoftwareBus bus) {
        this.bus = bus;
        this.id = bus.register();

        int numberOfElevators = Manager.NUM_ELEVATORS;

        currentFloor = new int[numberOfElevators + 1];
        serviceFloor = new int[numberOfElevators + 1];
        direction = new Direction[numberOfElevators + 1];
        powered = new boolean[numberOfElevators + 1];
        pendingStops = new NavigableSet[numberOfElevators + 1];

        for (int i = 1; i <= numberOfElevators; i++) {
            bus.subscribe(id, Topics.ELEVATOR_START, i);
            bus.subscribe(id, Topics.ARRIVED, i);
            currentFloor[i] = 1;
            serviceFloor[i] = 1;
            direction[i] = Direction.STOPPED;
            powered[i] = true;
            pendingStops[i] = new TreeSet<>();
            bus.subscribe(id, Topics.ARRIVED, i);
        }
    }

    public void setPower(int elevator, boolean on) {
        if (!validElevator(elevator)) return;

        powered[elevator] = on;
        if (!on) {
            // finish the current trip, then stay there; drop the rest of the route
            pendingStops[elevator].clear();
        }
        // DEBUG PRINT
        System.out.println("Elevator " + elevator + ": Power " + (on ? "ON" : "OFF"));
    }

    // receive power on/off from the Command Center (TDT: On = 0, Off = 1)
    public void pollPower() {
        for (int elevator = 1; elevator <= Manager.NUM_ELEVATORS; elevator++) {
            Message message;
            while ((message = bus.getMsg(id, Topics.ELEVATOR_START, elevator)) != null) {
                if (message.body() == 0 || message.body() == 1) {
                    setPower(elevator, message.body() == 0);
                }
            }
        }
    }

    //destination command
    public void moveToFloor(int elevator, int floor) {
        if (!validElevator(elevator) || !powered[elevator]) return;

        if (floor < 1 || floor > Manager.NUM_FLOORS) return;

        serviceFloor[elevator] = floor;

        if (floor > currentFloor[elevator]) {
            direction[elevator] = Direction.UP;
        } else if (floor < currentFloor[elevator]) {
            direction[elevator] = Direction.DOWN;
        } else {
            direction[elevator] = Direction.STOPPED;
        }

        Message message = new Message(Topics.GO_TO, elevator, floor);

        bus.publish(id, message);
    }

    public void addStop(int elevator, int floor) {
        if (!validElevator(elevator) || !powered[elevator]) {
            return;
        }
        if (floor < 1 || floor > Manager.NUM_FLOORS) {
            return;
        }
        boolean added = pendingStops[elevator].add(floor);
        if (added) {
            // DEBUG PRINT
            System.out.println("Elevator " + elevator + ": Added floor " + floor + " to its route.");
        }
        // if elevator is idle, move toward destination
        // (also for a duplicate, so stops left over from a fire recall still get dispatched)
        if (direction[elevator] == Direction.STOPPED) {
            dispatchNextStop(elevator);
            return;
        }
        // ignore duplicate requests for existing stop
        if (!added) {
            return;
        }
        // if moving UP, check if new stop is between current floor and destination
        if (direction[elevator] == Direction.UP
                && floor > currentFloor[elevator]
                && floor < serviceFloor[elevator]) {
            serviceFloor[elevator] = floor;
            publishGoTo(elevator, floor);
        }
        // if moving DOWN, check if new stop is between current floor and destination
        else if (direction[elevator] == Direction.DOWN
                && floor < currentFloor[elevator]
                && floor > serviceFloor[elevator]) {
            serviceFloor[elevator] = floor;
            publishGoTo(elevator, floor);
        }
    }

    private void publishGoTo(int elevator, int floor) {
        Message message = new Message(Topics.GO_TO, elevator, floor);
        bus.publish(id, message);
    }

    private void dispatchNextStop(int elevator) {
        if (!validElevator(elevator) || !powered[elevator]) {
            return;
        }
        // no pending stops; elevator is idle
        if (pendingStops[elevator].isEmpty()) {
            direction[elevator] = Direction.STOPPED;
            serviceFloor[elevator] = currentFloor[elevator];
            return;
        }
        int current = currentFloor[elevator];
        Integer next = null;

        if (direction[elevator] == Direction.UP) {
            // continue UP if there's requests above current floor
            next = pendingStops[elevator].higher(current);
            // reverse and serve highest remaining floor below
            if (next == null) {
                next = pendingStops[elevator].lower(current);
            }
        } else if (direction[elevator] == Direction.DOWN) {
            // continue DOWN if there's requests below current floor
            next = pendingStops[elevator].lower(current);
            // reverse and serve lowest remaining floor above
            if (next == null) {
                next = pendingStops[elevator].higher(current);
            }
        } else {
            // idle elevator; choose closest pending stop
            Integer above = pendingStops[elevator].higher(current);
            Integer below = pendingStops[elevator].lower(current);
            if (above == null) {
                next = below;
            } else if (below == null) {
                next = above;
            } else {
                int upDistance = above - current;
                int downDistance = current - below;
                next = (upDistance <= downDistance) ? above : below;
            }
        }
        if (next != null) {
            serviceFloor[elevator] = next;
            // update direction based on selected destination
            if (next > current) {
                direction[elevator] = Direction.UP;
            } else if (next < current) {
                direction[elevator] = Direction.DOWN;
            }
            // DEBUG PRINT
            System.out.println("Elevator " + elevator
                    + ": Moving " + direction[elevator]
                    + " from floor " + current
                    + " to floor " + next);
            publishGoTo(elevator, next);
        }
    }

    // commands elevator to open doors at current floor
    public void serviceAtFloor(int elevator, int floor) {
        if (!validElevator(elevator) || !powered[elevator]) {
            return;
        }
        if (floor < 1 || floor > Manager.NUM_FLOORS) {
            return;
        }
        if (currentFloor[elevator] != floor) {
            return;
        }
        Message message = new Message(Topics.SERVICE, elevator, floor);
        bus.publish(id, message);
    }

    public void completeStop(int elevator) {
        if (!validElevator(elevator)) {
            return;
        }
        int arrivedFloor = currentFloor[elevator];
        // remove floor that elevator just reached
        pendingStops[elevator].remove(arrivedFloor);
        //DEBUG PRINT
        System.out.println("Elevator " + elevator
                + ": Completed stop at floor " + arrivedFloor);
        // publish next destination
        dispatchNextStop(elevator);
    }

    // receive arrival messages from the Elevator Control Board
    public void pollArrivals() {
        for (int elevator = 1; elevator <= Manager.NUM_ELEVATORS; elevator++) {
            Message message;
            while((message = bus.getMsg(id, Topics.ARRIVED, elevator)) != null) {
                int floor = message.body();
                updateCurrentFloor(elevator, floor);
            }
        }
    }

    public int getCurrentFloor(int elevator) {
        return validElevator(elevator) ? currentFloor[elevator] : -1;
    }

    public int getServiceFloor(int elevator) {
        return validElevator(elevator) ? serviceFloor[elevator] : -1;
    }

    public Direction getDirection(int elevator) {
        return validElevator(elevator) ? direction[elevator] : Direction.STOPPED;
    }

    public boolean isPoweredOn(int elevator) {
        return validElevator(elevator) && powered[elevator];
    }

    public boolean isAtStop(int elevator) {
        if (!validElevator(elevator)) {
            return false;
        }
        return currentFloor[elevator] == serviceFloor[elevator]
                && pendingStops[elevator].contains(currentFloor[elevator]);
    }

    //updates the elevator's position when movement information is received
    public void updateCurrentFloor(int elevator, int floor) {
        if (!validElevator(elevator)) return;

        if (floor < 1 || floor > Manager.NUM_FLOORS) return;

        currentFloor[elevator] = floor;
        // reached a destination that isn't a route stop (fire recall): elevator is idle again
        if (floor == serviceFloor[elevator] && !pendingStops[elevator].contains(floor)) {
            direction[elevator] = Direction.STOPPED;
        }
        // DEBUG PRINT
        System.out.println("Elevator " + elevator + ": Arrived at floor " + floor);
    }

    private boolean validElevator(int elevator) {
        return elevator > 0 && elevator < currentFloor.length;
    }
}
