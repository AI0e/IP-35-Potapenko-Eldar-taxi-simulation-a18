package taxi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public abstract class NetworkElement {

    @FunctionalInterface
    public interface EventScheduler {
        void schedule(double time, NetworkElement element, Request request);
    }

    private final int id;
    private final String name;
    private final List<Route> outRoutes = new ArrayList<>();
    private final EventScheduler scheduler;
    private final Supplier<NetState> stateSupplier;
    private final Runnable onViolation;
    private Runnable onBeforeRoute;

    protected NetworkElement(
            int id,
            String name,
            EventScheduler scheduler,
            Supplier<NetState> stateSupplier,
            Runnable onViolation) {
        this.id = id;
        this.name = name;
        this.scheduler = scheduler;
        this.stateSupplier = stateSupplier;
        this.onViolation = onViolation;
    }

    public int id() {
        return id;
    }

    public String name() {
        return name;
    }

    public void addRoute(Route route) {
        outRoutes.add(route);
    }

    public List<Route> outRoutes() {
        return Collections.unmodifiableList(outRoutes);
    }

    public void setOnBeforeRoute(Runnable onBeforeRoute) {
        this.onBeforeRoute = onBeforeRoute;
    }

    public abstract void inAct(Request r, double t);

    public void outAct(Request r, double t) {
        route(r, t);
    }

    protected void scheduleEvent(double time, Request r) {
        scheduler.schedule(time, this, r);
    }

    protected void route(Request r, double t) {
        if (onBeforeRoute != null) {
            onBeforeRoute.run();
        }
        if (outRoutes.isEmpty()) {
            return;
        }
        NetState state = stateSupplier.get();
        Route selected = null;
        int openCount = 0;

        for (Route candidate : outRoutes) {
            if (candidate.isOpen(state)) {
                openCount++;
                selected = candidate;
            }
        }

        if (openCount != 1 && onViolation != null) {
            onViolation.run();
        }

        if (selected != null) {
            selected.notifyTraversed();
            selected.target().inAct(r, t);
        }
    }
}