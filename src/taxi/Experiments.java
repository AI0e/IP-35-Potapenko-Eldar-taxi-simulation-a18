package taxi;

import java.util.function.ToDoubleFunction;

public final class Experiments {
    private Experiments() {
    }

    public static long seedFor(long base, int i) {
        long z = base + (i + 1) * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static Results[] replicate(Params base, int runs) {
        Results[] out = new Results[runs];
        for (int i = 0; i < runs; i++) {
            Params q = base.copy();
            q.seed = seedFor(base.seed, i);
            out[i] = new TaxiModel(q).run();
        }
        return out;
    }

    public static double[] column(Results[] rs, ToDoubleFunction<Results> f) {
        double[] a = new double[rs.length];
        for (int i = 0; i < rs.length; i++)
            a[i] = f.applyAsDouble(rs[i]);
        return a;
    }

    public static double mean(double[] a) {
        double s = 0;
        for (double x : a)
            s += x;
        return s / a.length;
    }

    public static double std(double[] a) {
        double m = mean(a), s = 0;
        for (double x : a)
            s += (x - m) * (x - m);
        return Math.sqrt(s / (a.length - 1));
    }

    public static double tCrit(int df) {
        double[] t = { 12.706, 4.303, 3.182, 2.776, 2.571, 2.447, 2.365, 2.306, 2.262, 2.228,
                2.201, 2.179, 2.160, 2.145, 2.131, 2.120, 2.110, 2.101, 2.093, 2.086,
                2.080, 2.074, 2.069, 2.064, 2.060, 2.056, 2.052, 2.048, 2.045, 2.042 };
        return df >= 1 && df <= 30 ? t[df - 1] : 1.96;
    }

    public static double halfWidth(double[] a) {
        return tCrit(a.length - 1) * std(a) / Math.sqrt(a.length);
    }
}
