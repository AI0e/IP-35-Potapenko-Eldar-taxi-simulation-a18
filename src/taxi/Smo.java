package taxi;

import java.util.ArrayDeque;

final class Smo {
    enum Kind {
        DIAL,
        PAUSE,
        FLEET
    }

    final int id;
    final Kind kind;
    final String name;
    final int devices;
    final int queueMax;
    int busy;
    final ArrayDeque<Request> queue = new ArrayDeque<>();

    Smo(int id, Kind kind, String name, int devices, int queueMax) {
        this.id = id;
        this.kind = kind;
        this.name = name;
        this.devices = devices;
        this.queueMax = queueMax;
    }

    boolean hasFreeDevice() {
        return busy < devices;
    }

    int queueLength() {
        return queue.size();
    }
}
