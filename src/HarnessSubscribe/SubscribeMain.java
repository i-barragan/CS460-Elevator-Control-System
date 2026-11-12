import java.util.UUID;

public class SubscribeMain {
    public static void main(String[] args) throws InterruptedException {
        String host = args.length == 2 ? args[0] : "localhost";
        int port = 5000;
        if (args.length == 2) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException exception) {
                port = 0;
            }
        }
        if ((args.length != 0 && args.length != 2) || host.isBlank()
                || host.chars().anyMatch(Character::isWhitespace) || port < 1 || port > 65535) {
            System.err.println("Usage: SubscribeMain [host port]");
            System.exit(2);
        }

        System.out.printf("Connecting subscriber to %s:%d...%n", host, port);
        SoftwareBus bus = new SoftwareBus(host, port);
        UUID id = bus.register();
        for (int elevator = 1; elevator <= 4; elevator++) {
            bus.subscribe(id, ElevatorMessages.POWER_COMMAND, elevator);
        }
        bus.subscribe(id, ElevatorMessages.FIRE_COMMAND, 0);
        System.out.println("Subscriber ready");

        while (true) {
            for (int elevator = 1; elevator <= 4; elevator++) {
                printCommands(bus, id, ElevatorMessages.POWER_COMMAND, elevator);
            }
            printCommands(bus, id, ElevatorMessages.FIRE_COMMAND, 0);
            Thread.sleep(50);
        }
    }

    private static void printCommands(SoftwareBus bus, UUID id, int topic, int subtopic) {
        Message message;
        while ((message = bus.getMsg(id, topic, subtopic)) != null) {
            String description = topic == ElevatorMessages.POWER_COMMAND
                    ? describePower(message) : describeFire(message);
            System.out.printf("%s [%s]%n", description, message);
        }
    }

    private static String describePower(Message message) {
        String action = switch (message.body()) {
            case 0 -> "power off";
            case 1 -> "power on";
            default -> "unexpected power command";
        };
        return "Elevator " + message.subtopic() + ": " + action;
    }

    private static String describeFire(Message message) {
        String action = switch (message.body()) {
            case 0 -> "reset fire";
            case 1 -> "test alarm";
            case 2 -> "activate fire";
            default -> "unexpected fire command";
        };
        return "Building: " + action;
    }
}
