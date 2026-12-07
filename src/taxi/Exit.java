package taxi;

import java.util.function.BiConsumer;

public final class Exit extends NetworkElement {

    private int count;
    private final BiConsumer<Request, Double> onExit;

    public Exit(int id, String name, BiConsumer<Request, Double> onExit) {
        super(id, name, null, null, null);
        this.onExit = onExit;
    }

    @Override
    public void inAct(Request r, double t) {
        count++;
        if (onExit != null) {
            onExit.accept(r, t);
        }
    }

    public int count() {
        return count;
    }

    public void resetStats() {
        count = 0;
    }
}