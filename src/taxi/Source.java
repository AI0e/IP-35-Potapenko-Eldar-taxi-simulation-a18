package taxi;

import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

public final class Source extends NetworkElement {

    private final DoubleSupplier interArrivalTime;
    private int generatedCount;

    public Source(
            String name,
            DoubleSupplier interArrivalTime,
            EventScheduler scheduler,
            Supplier<NetState> stateSupplier,
            Runnable onViolation) {
        super(0, name, scheduler, stateSupplier, onViolation);
        this.interArrivalTime = interArrivalTime;
    }

    public void start() {
        scheduleEvent(interArrivalTime.getAsDouble(), null);
    }

    @Override
    public void inAct(Request r, double t) {
        throw new UnsupportedOperationException("Джерело не приймає вхідні запити з мережі");
    }

    @Override
    public void outAct(Request ignored, double t) {
        scheduleEvent(t + interArrivalTime.getAsDouble(), null);
        generatedCount++;
        Request r = new Request(generatedCount);
        r.tFirst = t;
        route(r, t);
    }

    public int generatedCount() {
        return generatedCount;
    }

    public void resetStats() {
        generatedCount = 0;
    }
}