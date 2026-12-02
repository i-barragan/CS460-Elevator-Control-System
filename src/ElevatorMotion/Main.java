import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

// Entry point of Elevator Motion without the GUI (no JavaFX needed).
// Runs one simulator per elevator and connects each one to the bus, the same way GuiMain does.
// Usage: Main <router-ip> <router-port> [elevator ...]
// With no elevator numbers it runs elevators 1-4. To watch one elevator in the GUI, leave it out
// here and run GuiMain for it, e.g. "Main localhost 8080 2 3 4" + "GuiMain localhost 8080 1".
public class Main {
    private static final long STEP_NS = 1_000_000;          // 1 ms, same as SimClock
    private static final double STEP_S = STEP_NS / 1e9;
    private static final long MAX_FRAME_NS = 250_000_000;   // cap catch-up at 250 ms

    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: Main <router-ip> <router-port> [elevator ...]");
            return;
        }
        SoftwareBusApi bus = new SoftwareBusWrapper(args[0], Integer.parseInt(args[1]));

        int[] elevators = {1, 2, 3, 4};
        if (args.length > 2) {
            elevators = new int[args.length - 2];
            for (int i = 2; i < args.length; i++) {
                elevators[i - 2] = Integer.parseInt(args[i]);
            }
        }

        BuildingConfig cfg = BuildingConfigFactory.getDefault();
        List<Tickable> tickables = new ArrayList<>();
        for (int elevator : elevators) {
            Simulator sim = new Simulator(cfg);
            ElevatorMotion motion = new ElevatorMotion(sim);
            tickables.add(new BusAdapter(bus, motion, elevator));
            tickables.add(sim::step);
        }

        // Same timing as SimClock: every frame, catch up in 1 ms steps so no sensor gets skipped.
        ScheduledExecutorService clock = Executors.newSingleThreadScheduledExecutor();
        long[] last = {System.nanoTime()};
        long[] pending = {0};
        clock.scheduleAtFixedRate(() -> {
            try {
                long now = System.nanoTime();
                long frameNs = Math.min(now - last[0], MAX_FRAME_NS);
                last[0] = now;
                pending[0] += frameNs;
                while (pending[0] >= STEP_NS) {
                    for (Tickable t : tickables) {
                        t.tick(STEP_S);
                    }
                    pending[0] -= STEP_NS;
                }
            } catch (Throwable e) {
                e.printStackTrace();
            }
        }, 0, 16, TimeUnit.MILLISECONDS);

        System.out.println("Elevator Motion started.");
    }
}
