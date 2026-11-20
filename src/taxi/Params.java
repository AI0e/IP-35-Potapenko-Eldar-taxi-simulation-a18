package taxi;

public final class Params {
    public int operators = 5;
    public int cars = 10;
    public int arrivalOrder = 2;
    public double arrivalMean = 3.0;
    public double[] distanceKm = { 5, 8, 9, 11, 12, 20 };
    public double[] distanceProb = { 0.10, 0.20, 0.25, 0.17, 0.23, 0.05 };
    public double speedMean = 35, speedHalf = 5;
    public double rideMean = 40, rideHalf = 10;

    public int queueMax = 10;
    public int maxAttempts = 4;
    public double dialTime = 0.5;
    public double retryPause = 1.0;
    public double orderPrice = 20;
    public double kmPrice = 3;
    public double wage = 1000;

    public double warmup = 0;
    public double horizon = 1440;
    public long seed = 1;
    public int logLimit = 0;
    public boolean collectTimes = false;
    public double sampleStep = 0;

    public Params copy() {
        Params c = new Params();
        c.operators = operators;
        c.cars = cars;
        c.arrivalOrder = arrivalOrder;
        c.arrivalMean = arrivalMean;
        c.distanceKm = distanceKm.clone();
        c.distanceProb = distanceProb.clone();
        c.speedMean = speedMean;
        c.speedHalf = speedHalf;
        c.rideMean = rideMean;
        c.rideHalf = rideHalf;
        c.queueMax = queueMax;
        c.maxAttempts = maxAttempts;
        c.dialTime = dialTime;
        c.retryPause = retryPause;
        c.orderPrice = orderPrice;
        c.kmPrice = kmPrice;
        c.wage = wage;
        c.warmup = warmup;
        c.horizon = horizon;
        c.seed = seed;
        c.logLimit = logLimit;
        c.collectTimes = collectTimes;
        c.sampleStep = sampleStep;
        return c;
    }
}
