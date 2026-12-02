// Entry point of the Elevator Controller.
// Starts one Manager per elevator, each on its own thread with its own connection to the router.
// Usage: Main <router-ip> <router-port> [elevator ...]
// With no elevator numbers it runs elevators 1-4.
public class Main {

    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: Main <router-ip> <router-port> [elevator ...]");
            return;
        }
        String routerIp = args[0];
        int routerPort = Integer.parseInt(args[1]);

        int[] elevators = {1, 2, 3, 4};
        if (args.length > 2) {
            elevators = new int[args.length - 2];
            for (int i = 2; i < args.length; i++) {
                elevators[i - 2] = Integer.parseInt(args[i]);
            }
        }

        for (int elevator : elevators) {
            Thread thread = new Thread(() -> new Manager(elevator, routerIp, routerPort),
                    "elevator-controller-" + elevator);
            thread.start();
        }
        System.out.println("Elevator Controller started.");
    }
}
