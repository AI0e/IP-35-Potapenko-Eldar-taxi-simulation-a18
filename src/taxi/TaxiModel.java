package taxi;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;
import java.util.Random;

import taxi.Event.EventType;
import taxi.Smo.Kind;

public final class TaxiModel {
    private final Params p;
    private final Rng rng;
    private final Random tieRnd;
    private final PriorityQueue<Event> calendar = new PriorityQueue<>();

    private final int nd;

    private final Smo[] smo;
    private final Smo fleet;

    private double t = 0;
    private int nextId = 1;

    private double lastT = 0, statStart = 0;
    private int newCalls, attempts, accepted, completed, lost, violations;
    private double sumTotal, sumWait, sumFromFirst, sumRideKm;
    private double areaOps, areaCars, areaQueue;
    private final List<Double> times = new ArrayList<>();
    private final List<Double> accAt = new ArrayList<>(), delAt = new ArrayList<>(), kmList = new ArrayList<>();
    private final List<Double> qArea = new ArrayList<>();
    private double nextSample;
    private final List<String> log = new ArrayList<>();
    private String note = "";

    public TaxiModel(Params p) {
        this.p = p;
        this.rng = new Rng(p.seed);
        this.tieRnd = new Random(p.seed ^ 0x9E3779B97F4A7C15L);
        this.nextSample = p.sampleStep;

        this.nd = p.maxAttempts;
        this.smo = new Smo[2 * nd + 1];
        for (int k = 1; k <= nd; k++)
            smo[k] = new Smo(k, Kind.DIAL, "Набір " + k, p.operators, 0);
        for (int k = 1; k < nd; k++)
            smo[nd + k] = new Smo(nd + k, Kind.PAUSE, "Пауза " + k, Integer.MAX_VALUE, 0);
        this.fleet = new Smo(2 * nd, Kind.FLEET, "Автопарк", p.cars, p.queueMax);
        smo[2 * nd] = fleet;
    }

    public Results run() {
        double tEnd = p.warmup + p.horizon;
        boolean warmDone = p.warmup <= 0;
        schedule(rng.erlang(p.arrivalMean, p.arrivalOrder), EventType.EXTERNAL_ARRIVAL, 0, null);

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
            handle(e);
            checkInvariants();
            writeLog(e);
        }
        accumulate(tEnd);
        t = tEnd;
        return results();
    }

    private void handle(Event e) {
        switch (e.type()) {
            case EXTERNAL_ARRIVAL -> {
                schedule(t + rng.erlang(p.arrivalMean, p.arrivalOrder), EventType.EXTERNAL_ARRIVAL, 0, null);
                Request r = new Request(nextId++);
                r.tFirst = t;
                newCalls++;
                branchBeforeDial(1, r);
            }
            case SERVICE_END -> serviceEnd(smo[e.smo()], e.request());
        }
    }

    private void serviceEnd(Smo s, Request r) {
        switch (s.kind) {
            case DIAL -> {
                s.busy--;
                branchAfterDial(s.id, r);
            }
            case PAUSE -> {
                s.busy--;
                branchBeforeDial(s.id - nd + 1, r);
            }
            case FLEET -> finishTrip(r);
        }
    }

    private NetState state() {
        return new NetState(dialBusy(), p.operators, fleet.queueLength(), p.queueMax);
    }

    private int dialBusy() {
        int sum = 0;
        for (int k = 1; k <= nd; k++)
            sum += smo[k].busy;
        return sum;
    }

    private void branchBeforeDial(int k, Request r) {
        attempts++;
        NetState s = state();
        boolean[] blocked = { Blocking.b1(s), Blocking.b2(s) };
        if (open(blocked) != 1)
            violations++;
        if (!blocked[0]) {
            smo[k].busy++;
            schedule(t + p.dialTime, EventType.SERVICE_END, k, r);
            note = "СМО" + k + ": канал вільний -> набір";
        } else {
            toPauseOrLoss(k, r, "усі канали зайняті");
        }
    }

    private void branchAfterDial(int k, Request r) {
        NetState s = state();
        boolean[] blocked = { Blocking.b3(s), Blocking.b4(s) };
        if (open(blocked) != 1)
            violations++;
        if (!blocked[0]) {
            accept(r);
        } else {
            toPauseOrLoss(k, r, "черга СМО" + fleet.id + " заповнена");
        }
    }

    private void toPauseOrLoss(int k, Request r, String reason) {
        if (k < nd) {
            Smo pause = smo[nd + k];
            pause.busy++;
            schedule(t + p.retryPause, EventType.SERVICE_END, pause.id, r);
            note = "спроба " + k + ": " + reason + " -> пауза (СМО" + pause.id + ")";
        } else {
            lost++;
            note = "спроба " + k + ": " + reason + " -> ВТРАТА (Nвтр)";
        }
    }

    private static int open(boolean[] blocked) {
        int n = 0;
        for (boolean b : blocked)
            if (!b)
                n++;
        return n;
    }

    private void accept(Request r) {
        r.tAccepted = t;
        accepted++;
        if (fleet.hasFreeDevice()) {
            startTrip(r);
            note = "замовлення прийнято в СМО" + fleet.id + " -> автомобіль вирушає";
        } else {
            fleet.queue.addLast(r);
            note = "замовлення прийнято в СМО" + fleet.id + " -> у чергу (довжина " + fleet.queueLength() + ")";
        }
    }

    private void startTrip(Request r) {
        fleet.busy++;
        r.tStarted = t;
        double d = p.distanceKm[rng.discrete(p.distanceProb)];
        double v1 = rng.unif(p.speedMean, p.speedHalf);
        r.driveMin = 60.0 * d / v1;
        r.rideMin = rng.unif(p.rideMean, p.rideHalf);
        double v2 = rng.unif(p.speedMean, p.speedHalf);
        r.rideKm = v2 * r.rideMin / 60.0;
        schedule(t + r.driveMin + r.rideMin, EventType.SERVICE_END, fleet.id, r);
    }

    private void finishTrip(Request r) {
        fleet.busy--;
        r.tDelivered = t;
        completed++;
        sumTotal += t - r.tAccepted;
        sumWait += r.tStarted - r.tAccepted;
        sumFromFirst += t - r.tFirst;
        sumRideKm += r.rideKm;
        if (p.collectTimes) {
            times.add(t - r.tAccepted);
            accAt.add(r.tAccepted);
            delAt.add(t);
            kmList.add(r.rideKm);
        }
        note = "клієнта доставлено (вихід Nвик)";
        if (!fleet.queue.isEmpty()) {
            startTrip(fleet.queue.pollFirst());
            note += "; автомобіль бере замовлення з черги";
        }
    }

    private void schedule(double time, EventType type, int smoId, Request r) {
        calendar.add(new Event(time, tieRnd.nextDouble(), type, smoId, r));
    }

    private void accumulate(double to) {
        while (p.sampleStep > 0 && nextSample <= to) {
            qArea.add(areaQueue + fleet.queueLength() * (nextSample - lastT));
            nextSample += p.sampleStep;
        }
        double dt = to - lastT;
        areaOps += dialBusy() * dt;
        areaCars += fleet.busy * dt;
        areaQueue += fleet.queueLength() * dt;
        lastT = to;
    }

    private void resetStatistics(double at) {
        newCalls = attempts = accepted = completed = lost = 0;
        sumTotal = sumWait = sumFromFirst = sumRideKm = 0;
        areaOps = areaCars = areaQueue = 0;
        times.clear();
        accAt.clear();
        delAt.clear();
        kmList.clear();
        lastT = at;
        statStart = at;
    }

    private void checkInvariants() {
        int ks = dialBusy();
        if (ks < 0 || ks > p.operators || fleet.busy < 0 || fleet.busy > p.cars
                || fleet.queueLength() > p.queueMax || (fleet.hasFreeDevice() && !fleet.queue.isEmpty())) {
            violations++;
        }
    }

    private void writeLog(Event e) {
        if (p.logLimit <= 0 || log.size() >= p.logLimit)
            return;
        int id = e.request() != null ? e.request().id : nextId - 1;
        String what = e.type() == EventType.EXTERNAL_ARRIVAL ? "ЗОВНІ" : "СМО" + e.smo();
        log.add(String.format(Locale.ROOT, "%10.4f  %-6s  №%-4d  KΣ=%d  L8=%-2d  K8=%-2d  %s",
                t, what, id, dialBusy(), fleet.queueLength(), fleet.busy, note));
    }

    private Results results() {
        Results r = new Results();
        double obs = t - statStart;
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
        r.utilCars = p.cars > 0 ? areaCars / (p.cars * obs) : 0;
        r.meanQueue = areaQueue / obs;
        r.revenue = completed * p.orderPrice + p.kmPrice * sumRideKm;
        r.profitPerDay = r.revenue * 1440.0 / obs - p.wage * (p.operators + p.cars);
        r.violations = violations;
        if (p.collectTimes) {
            r.times = times.stream().mapToDouble(Double::doubleValue).toArray();
            r.acceptedAt = accAt.stream().mapToDouble(Double::doubleValue).toArray();
            r.deliveredAt = delAt.stream().mapToDouble(Double::doubleValue).toArray();
            r.rideKm = kmList.stream().mapToDouble(Double::doubleValue).toArray();
        }
        if (p.sampleStep > 0)
            r.queueArea = qArea.stream().mapToDouble(Double::doubleValue).toArray();
        if (p.logLimit > 0)
            r.log = log;
        return r;
    }
}
