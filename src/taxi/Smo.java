package taxi;

import java.util.ArrayDeque;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;

public final class Smo extends NetworkElement {

    public enum Kind {
        DIAL,
        PAUSE,
        FLEET
    }

    private final Kind kind;
    private final int devices;
    private final int queueMax;
    private int busy;
    private final ArrayDeque<Request> queue = new ArrayDeque<>();

    private double busyArea;
    private double queueArea;

    private final ToDoubleFunction<Request> serviceTime;
    private BiConsumer<Request, Double> onEnter;
    private BiConsumer<Request, Boolean> onAccepted;
    private ConsumerWithFlag<Request> onCompleted;

    @FunctionalInterface
    public interface ConsumerWithFlag<T> {
        void accept(T item, boolean tookNextFromQueue);
    }

    public Smo(
            int id,
            Kind kind,
            String name,
            int devices,
            int queueMax,
            ToDoubleFunction<Request> serviceTime,
            EventScheduler scheduler,
            Supplier<NetState> stateSupplier,
            Runnable onViolation) {
        super(id, name, scheduler, stateSupplier, onViolation);
        this.kind = kind;
        this.devices = devices;
        this.queueMax = queueMax;
        this.serviceTime = serviceTime;
    }

    public void setOnEnter(BiConsumer<Request, Double> onEnter) {
        this.onEnter = onEnter;
    }

    public void setOnAccepted(BiConsumer<Request, Boolean> onAccepted) {
        this.onAccepted = onAccepted;
    }

    public void setOnCompleted(ConsumerWithFlag<Request> onCompleted) {
        this.onCompleted = onCompleted;
    }

    @Override
    public void inAct(Request r, double t) {
        if (onEnter != null) {
            onEnter.accept(r, t);
        }
        if (hasFreeDevice()) {
            startService(r, t);
            if (onAccepted != null) {
                onAccepted.accept(r, true);
            }
        } else if (queue.size() < queueMax) {
            queue.addLast(r);
            if (onAccepted != null) {
                onAccepted.accept(r, false);
            }
        }
    }

    @Override
    public void outAct(Request r, double t) {
        busy--;
        boolean tookFromQueue = false;
        if (!queue.isEmpty()) {
            startService(queue.pollFirst(), t);
            tookFromQueue = true;
        }
        if (onCompleted != null) {
            onCompleted.accept(r, tookFromQueue);
        }
        route(r, t);
    }

    private void startService(Request r, double t) {
        busy++;
        double duration = serviceTime.applyAsDouble(r);
        scheduleEvent(t + duration, r);
    }

    public void accumulate(double dt) {
        busyArea += busy * dt;
        queueArea += queue.size() * dt;
    }

    public void resetStats() {
        busyArea = 0;
        queueArea = 0;
    }

    public Kind kind() {
        return kind;
    }

    public int busy() {
        return busy;
    }

    public boolean hasFreeDevice() {
        return busy < devices;
    }

    public int queueLength() {
        return queue.size();
    }

    public double busyArea() {
        return busyArea;
    }

    public double queueArea() {
        return queueArea;
    }
}