package taxi;

record Event(double time, double tie, EventType type, int smo, Request request) implements Comparable<Event> {

    enum EventType {
        EXTERNAL_ARRIVAL,
        SERVICE_END
    }

    @Override
    public int compareTo(Event o) {
        int c = Double.compare(time, o.time);
        return c != 0 ? c : Double.compare(tie, o.tie);
    }
}
