package taxi;

record Event(double time, double tie, EventType type, Request request) implements Comparable<Event> {

    enum EventType {
        ARRIVAL, DIAL_END, PAUSE_END, TRIP_END
    }

    @Override
    public int compareTo(Event o) {
        int c = Double.compare(time, o.time);
        return c != 0 ? c : Double.compare(tie, o.tie);
    }
}
