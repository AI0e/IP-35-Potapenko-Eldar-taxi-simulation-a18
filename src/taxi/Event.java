package taxi;

public record Event(
        double time,
        double tie,
        NetworkElement element,
        Request request) implements Comparable<Event> {

    public void execute() {
        element.outAct(request, time);
    }

    public String sourceLabel() {
        return element.id() == 0 ? "ЗОВНІ" : "СМО" + element.id();
    }

    @Override
    public int compareTo(Event o) {
        int c = Double.compare(time, o.time);
        return c != 0 ? c : Double.compare(tie, o.tie);
    }
}