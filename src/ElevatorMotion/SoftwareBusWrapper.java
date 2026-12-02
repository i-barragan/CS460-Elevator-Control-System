
import java.util.UUID;

/**
 * Implements SoftwareBusApi using the real SoftwareBus.
 * This is the bridge between the software bus team's code and ours.
 */
public class SoftwareBusWrapper implements SoftwareBusApi {
    private final SoftwareBus bus;

    public SoftwareBusWrapper(String routerIp, int routerPort) {
        bus = new SoftwareBus(routerIp, routerPort);
    }


    @Override
    public UUID register() {
        return bus.register();
    }

    @Override
    public void subscribe(UUID id, int topic, int subtopic) {
        bus.subscribe(id, topic, subtopic);
    }

    @Override
    public void publish(UUID id, Message message) {
        bus.publish(id, message);
    }

    @Override
    public Message getMsg(UUID id, int topic, int subtopic) {
        Message msg = bus.getMsg(id, topic, subtopic);
        if (msg != null) {
            // print the number, Topic.decode only knows the motion topics and throws on the rest
            IO.println("--- TOPIC = " + topic + " ---");
            IO.println(msg);
        }
        return msg;
    }
}
