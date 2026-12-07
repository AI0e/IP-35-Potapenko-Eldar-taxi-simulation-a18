package taxi;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;
import java.util.Random;
import taxi.Smo.Kind;

public final class TaxiModel {

    private final Params p;
    private final Rng rng;
    private final Random tieRnd;
    private final PriorityQueue<Event> calendar = new PriorityQueue<>();

    private final Source source;
    private final List<Smo> dialSmos = new ArrayList<>();
    private final List<Smo> allSmos = new ArrayList<>();
    private final Smo fleet;
    private final Exit exitCompleted;
    private final Exit exitLost;

    private double t = 0;
    private double lastT = 0;
    private double statStart = 0;

    private int attempts;
    private int accepted;
    private int violations;

    private double sumTotal;
    private double sumWait;
    private double sumFromFirst;
    private double sumRideKm;

    private final List<Double> times = new ArrayList<>();
    private final List<Double> accAt = new ArrayList<>();
    private final List<Double> delAt = new ArrayList<>();
    private final List<Double> kmList = new ArrayList<>();
    private final List<Double> qArea = new ArrayList<>();
    private double nextSample;

    private final List<String> log = new ArrayList<>();
    private String note = "";

    public TaxiModel(Params p) {
        this.p = p;
        this.rng = new Rng(p.seed);
        this.tieRnd = new Random(p.seed ^ 0x9E3779B97F4A7C15L);
        this.nextSample = p.sampleStep;

        int nd = p.maxAttempts;

        this.exitCompleted = new Exit(2 * nd + 1, "Вихід N_вик", (r, now) -> {
            r.tDelivered = now;
            sumTotal += now - r.tAccepted;
            sumWait += r.tStarted - r.tAccepted;
            sumFromFirst += now - r.tFirst;
            sumRideKm += r.rideKm;
            if (p.collectTimes) {
                times.add(now - r.tAccepted);
                accAt.add(r.tAccepted);
                delAt.add(now);
                kmList.add(r.rideKm);
            }
        });
        this.exitLost = new Exit(2 * nd + 2, "Вихід N_втр", null);

        this.source = new Source(
                "Абоненти",
                () -> rng.erlang(p.arrivalMean, p.arrivalOrder),
                this::schedule,
                this::state,
                () -> violations++);
        source.setOnBeforeRoute(() -> attempts++);

        this.fleet = new Smo(
                2 * nd,
                Kind.FLEET,
                "Автопарк",
                p.cars,
                p.queueMax,
                this::generateFleetServiceTime,
                this::schedule,
                this::state,
                () -> violations++);
        fleet.setOnEnter((r, now) -> {
            accepted++;
            r.tAccepted = now;
        });
        fleet.setOnAccepted((r, startedNow) -> {
            if (startedNow) {
                note = "замовлення прийнято в СМО" + fleet.id() + " -> автомобіль вирушає";
            } else {
                note = "замовлення прийнято в СМО" + fleet.id()
                        + " -> у чергу (довжина " + fleet.queueLength() + ")";
            }
        });
        fleet.setOnCompleted((r, tookFromQueue) -> {
            note = "клієнта доставлено (вихід вик)";
            if (tookFromQueue) {
                note += "; автомобіль бере замовлення з черги";
            }
        });
        fleet.addRoute(Route.unblocked(exitCompleted));
        allSmos.add(fleet);

        Smo[] dial = new Smo[nd + 1];
        for (int k = 1; k <= nd; k++) {
            dial[k] = new Smo(
                    k,
                    Kind.DIAL,
                    "Набір " + k,
                    p.operators,
                    0,
                    r -> p.dialTime,
                    this::schedule,
                    this::state,
                    () -> violations++);
            dialSmos.add(dial[k]);
            allSmos.add(dial[k]);
        }

        Smo[] pause = new Smo[nd];
        for (int k = 1; k < nd; k++) {
            pause[k] = new Smo(
                    nd + k,
                    Kind.PAUSE,
                    "Пауза " + k,
                    Integer.MAX_VALUE,
                    0,
                    r -> p.retryPause,
                    this::schedule,
                    this::state,
                    () -> violations++);
            pause[k].setOnBeforeRoute(() -> attempts++);
            allSmos.add(pause[k]);
        }

        connectAttemptRoutes(source, 1, nd, dial, pause);
        for (int k = 1; k < nd; k++) {
            connectAttemptRoutes(pause[k], k + 1, nd, dial, pause);
        }

        for (int k = 1; k <= nd; k++) {
            NetworkElement onFullTarget = (k < nd) ? pause[k] : exitLost;
            String onFullDesc = (k < nd)
                    ? "спроба " + k + ": черга СМО" + fleet.id() + " заповнена -> пауза (СМО" + (nd + k) + ")"
                    : "спроба 4: черга СМО" + fleet.id() + " заповнена -> ВТРАТА (втр)";

            dial[k].addRoute(new Route(
                    "замовлення прийнято в СМО" + fleet.id(),
                    fleet,
                    Blocking::b3,
                    d -> note = d));
            dial[k].addRoute(new Route(
                    onFullDesc,
                    onFullTarget,
                    Blocking::b4,
                    d -> note = d));
        }
    }

    private void connectAttemptRoutes(
            NetworkElement from,
            int attempt,
            int maxAttempts,
            Smo[] dial,
            Smo[] pause) {
        NetworkElement onBusyTarget = (attempt < maxAttempts) ? pause[attempt] : exitLost;
        String onBusyDesc = (attempt < maxAttempts)
                ? "спроба " + attempt + ": усі канали зайняті -> пауза (СМО" + (maxAttempts + attempt) + ")"
                : "спроба 4: усі канали зайняті -> ВТРАТА (втр)";

        from.addRoute(new Route(
                "СМО" + attempt + ": канал вільний -> набір",
                dial[attempt],
                Blocking::b1,
                d -> note = d));
        from.addRoute(new Route(
                onBusyDesc,
                onBusyTarget,
                Blocking::b2,
                d -> note = d));
    }

    public Results run() {
        double tEnd = p.warmup + p.horizon;
        boolean warmDone = p.warmup <= 0;
        source.start();

        while (!calendar.isEmpty() && calendar.peek().time() <= tEnd) {
            Event e = calendar.peek();
            if (!warmDone && e.time() >= p.warmup) {
                accumulate(p.warmup);
                resetStatistics(p.warmup);
                warmDone = true;
            }
            accumulate(e.time());
            calendar.poll();
            t = e.time();
            e.execute();
            checkInvariants();
            writeLog(e);
        }

        accumulate(tEnd);
        t = tEnd;
        return results();
    }

    private double generateFleetServiceTime(Request r) {
        r.tStarted = t;
        double d = p.distanceKm[rng.discrete(p.distanceProb)];
        double v1 = rng.unif(p.speedMean, p.speedHalf);
        r.driveMin = 60.0 * d / v1;
        r.rideMin = rng.unif(p.rideMean, p.rideHalf);
        double v2 = rng.unif(p.speedMean, p.speedHalf);
        r.rideKm = v2 * r.rideMin / 60.0;
        return r.driveMin + r.rideMin;
    }

    private NetState state() {
        return new NetState(dialBusy(), p.operators, fleet.queueLength(), p.queueMax);
    }

    private int dialBusy() {
        int sum = 0;
        for (Smo s : dialSmos) {
            sum += s.busy();
        }
        return sum;
    }

    private void schedule(double time, NetworkElement element, Request r) {
        calendar.add(new Event(time, tieRnd.nextDouble(), element, r));
    }

    private void accumulate(double to) {
        while (p.sampleStep > 0 && nextSample <= to) {
            qArea.add(fleet.queueArea() + fleet.queueLength() * (nextSample - lastT));
            nextSample += p.sampleStep;
        }
        double dt = to - lastT;
        for (Smo s : allSmos) {
            s.accumulate(dt);
        }
        lastT = to;
    }

    private void resetStatistics(double at) {
        source.resetStats();
        exitCompleted.resetStats();
        exitLost.resetStats();
        for (Smo s : allSmos) {
            s.resetStats();
        }
        attempts = accepted = 0;
        sumTotal = sumWait = sumFromFirst = sumRideKm = 0;
        times.clear();
        accAt.clear();
        delAt.clear();
        kmList.clear();
        lastT = at;
        statStart = at;
    }

    private void checkInvariants() {
        int ks = dialBusy();
        if (ks < 0 || ks > p.operators
                || fleet.busy() < 0 || fleet.busy() > p.cars
                || fleet.queueLength() > p.queueMax
                || (fleet.hasFreeDevice() && fleet.queueLength() > 0)) {
            violations++;
        }
    }

    private void writeLog(Event e) {
        if (p.logLimit <= 0 || log.size() >= p.logLimit) {
            return;
        }
        int id = e.request() != null ? e.request().id : source.generatedCount();
        log.add(String.format(
                Locale.ROOT,
                "%10.4f %-6s N%-4d KΣ=%d L8=%-2d K8=%-2d %s",
                t,
                e.sourceLabel(),
                id,
                dialBusy(),
                fleet.queueLength(),
                fleet.busy(),
                note));
    }

    private Results results() {
        Results r = new Results();
        double obs = t - statStart;
        int newCalls = source.generatedCount();
        int completed = exitCompleted.count();
        int lost = exitLost.count();
        double areaOps = 0;
        for (Smo s : dialSmos) {
            areaOps += s.busyArea();
        }

        r.observation = obs;
        r.newCalls = newCalls;
        r.attempts = attempts;
        r.accepted = accepted;
        r.completed = completed;
        r.lost = lost;
        r.meanTotal = completed > 0 ? sumTotal / completed : Double.NaN;
        r.meanWait = completed > 0 ? sumWait / completed : Double.NaN;
        r.meanFromFirst = completed > 0 ? sumFromFirst / completed : Double.NaN;
        r.pLoss = newCalls > 0 ? (double) lost / newCalls : 0;
        r.utilOperators = p.operators > 0 ? areaOps / (p.operators * obs) : 0;
        r.utilCars = p.cars > 0 ? fleet.busyArea() / (p.cars * obs) : 0;
        r.meanQueue = fleet.queueArea() / obs;
        r.revenue = completed * p.orderPrice + p.kmPrice * sumRideKm;
        r.profitPerDay = r.revenue * 1440.0 / obs - p.wage * (p.operators + p.cars);
        r.violations = violations;
        if (p.collectTimes) {
            r.times = times.stream().mapToDouble(Double::doubleValue).toArray();
            r.acceptedAt = accAt.stream().mapToDouble(Double::doubleValue).toArray();
            r.deliveredAt = delAt.stream().mapToDouble(Double::doubleValue).toArray();
            r.rideKm = kmList.stream().mapToDouble(Double::doubleValue).toArray();
        }
        if (p.sampleStep > 0) {
            r.queueArea = qArea.stream().mapToDouble(Double::doubleValue).toArray();
        }
        if (p.logLimit > 0) {
            r.log = log;
        }
        return r;
    }
}