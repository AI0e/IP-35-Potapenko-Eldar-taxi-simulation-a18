package taxi;

import java.util.Random;

public final class Rng {
    private final Random rnd;

    public Rng(long seed) {
        rnd = new Random(seed);
    }

    public double next() {
        double r;
        do {
            r = rnd.nextDouble();
        } while (r == 0.0);
        return r;
    }

    public double unif(double d, double s) {
        return d + s * (2 * next() - 1);
    }

    public double erlang(double mean, int k) {
        double prod = 1.0;
        for (int i = 0; i < k; i++) {
            prod *= next();
        }
        return -(mean / k) * Math.log(prod);
    }

    public int discrete(double[] prob) {
        double r = next();
        double cum = 0;
        for (int i = 0; i < prob.length; i++) {
            cum += prob[i];
            if (r < cum) {
                return i;
            }
        }
        return prob.length - 1;
    }
}
