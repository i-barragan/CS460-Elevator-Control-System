
public record CabinArrivalMessage(int floor, boolean stopped, Direction directionOfTravel) implements BusMessage {
    @Override
    public int topic() {
        return Topics.ARRIVED;
    }

    // The rest of the system (Control Center, Command Center, panels) reads the ARRIVED body as
    // just the floor number, so that's all we send. stopped and directionOfTravel stay local.
    @Override
    public int body() {
        return floor;
    }

    public CabinArrivalMessage fromBody(int body){
        return new CabinArrivalMessage(body, true, Direction.UP);
    }

}
