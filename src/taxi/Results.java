package taxi;

import java.util.List;

public final class Results {
    public double observation;
    public int newCalls;
    public int attempts;
    public int accepted;
    public int completed;
    public int lost;
    public double meanTotal;
    public double meanWait;
    public double meanFromFirst;
    public double pLoss;
    public double utilOperators;
    public double utilCars;
    public double meanQueue;
    public double revenue;
    public double profitPerDay;
    public int violations;
    public double[] times;
    public double[] acceptedAt;
    public double[] deliveredAt;
    public double[] rideKm;
    public double[] queueArea;
    public List<String> log;
}
