package taxi;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class Study {
    static final double HORIZON_DAY = 1440;
    static final double TPP = 240;
    static final int RUNS = 80;

    public static void main(String[] args) throws IOException {
        System.setOut(new java.io.PrintStream(System.out, true, StandardCharsets.UTF_8));
        String cmd = args.length > 0 ? args[0] : "transient";
        Path dir = Path.of(args.length > 1 ? args[1] : "results");
        Files.createDirectories(dir);
        switch (cmd) {
            case "transient" -> transientStudy(dir);
            case "pilot" -> pilot(dir);
            case "task1" -> task1(dir);
            case "task2" -> task2(dir);
            case "task3" -> task3(dir);
            case "refine" -> refine(dir);
            case "proposals" -> proposals(dir);
            case "sensitivity" -> sensitivity(dir);
            default -> throw new IllegalArgumentException("невідома команда " + cmd);
        }
    }

    static void transientStudy(Path dir) throws IOException {
        int trials = 5;
        double step = 60, length = 4000;
        Results[] rs = new Results[trials];
        for (int i = 0; i < trials; i++) {
            Params p = new Params();
            p.warmup = 0;
            p.horizon = length;
            p.sampleStep = step;
            p.collectTimes = true;
            p.seed = Experiments.seedFor(101, i);
            rs[i] = new TaxiModel(p).run();
        }
        int n = (int) (length / step);
        try (PrintWriter w = new PrintWriter(dir.resolve("transient_runs.csv").toFile(), StandardCharsets.UTF_8)) {
            StringBuilder h = new StringBuilder("t");
            for (int i = 1; i <= trials; i++)
                h.append(",T").append(i);
            for (int i = 1; i <= trials; i++)
                h.append(",Q").append(i);
            w.println(h);
            for (int k = 1; k <= n; k++) {
                double t = k * step;
                StringBuilder row = new StringBuilder(String.format(Locale.ROOT, "%.0f", t));
                for (int i = 0; i < trials; i++)
                    row.append(',').append(String.format(Locale.ROOT, "%.4f", cumulativeT(rs[i], t)));
                for (int i = 0; i < trials; i++)
                    row.append(',').append(String.format(Locale.ROOT, "%.4f", rs[i].queueArea[k - 1] / t));
                w.println(row);
            }
        }
        int runs = 400;
        double[] sumT = new double[n];
        long[] cntT = new long[n];
        double[] sumQ = new double[n];
        for (int i = 0; i < runs; i++) {
            Params p = new Params();
            p.warmup = 0;
            p.horizon = length;
            p.sampleStep = step;
            p.collectTimes = true;
            p.seed = Experiments.seedFor(202, i);
            Results r = new TaxiModel(p).run();
            for (int j = 0; j < r.times.length; j++) {
                int bin = (int) (r.acceptedAt[j] / step);
                if (bin < n) {
                    sumT[bin] += r.times[j];
                    cntT[bin]++;
                }
            }
            for (int k = 0; k < n; k++) {
                double prev = k == 0 ? 0 : r.queueArea[k - 1];
                sumQ[k] += (r.queueArea[k] - prev) / step;
            }
        }
        try (PrintWriter w = new PrintWriter(dir.resolve("transient_ensemble.csv").toFile(), StandardCharsets.UTF_8)) {
            w.println("t_start,meanT,count,meanQ");
            for (int k = 0; k < n; k++) {
                w.println(String.format(Locale.ROOT, "%.0f,%.4f,%d,%.4f", k * step,
                        cntT[k] > 0 ? sumT[k] / cntT[k] : Double.NaN, cntT[k], sumQ[k] / runs));
            }
        }
        System.out.println("transient: ok");
    }

    static double cumulativeT(Results r, double t) {
        double s = 0;
        int c = 0;
        for (int j = 0; j < r.times.length; j++) {
            if (r.deliveredAt[j] <= t) {
                s += r.times[j];
                c++;
            }
        }
        return c > 0 ? s / c : Double.NaN;
    }

    static Params base(int k, int m) {
        Params p = new Params();
        p.operators = k;
        p.cars = m;
        p.warmup = TPP;
        p.horizon = HORIZON_DAY;
        return p;
    }

    record Point(int k, int m, double t, double tSd, double waitT, double pLoss, double uOps, double uCars,
            double queue, double completed, double profit, double profitSd) {
        double eps() {
            return tSd / 2;
        }
    }

    static Point experiment(int k, int m, int runs, long seed) {
        Params p = base(k, m);
        p.seed = seed;
        Results[] rs = Experiments.replicate(p, runs);
        double[] t = Experiments.column(rs, r -> r.meanTotal);
        double[] pr = Experiments.column(rs, r -> r.profitPerDay);
        return new Point(k, m, Experiments.mean(t), Experiments.std(t),
                Experiments.mean(Experiments.column(rs, r -> r.meanWait)),
                Experiments.mean(Experiments.column(rs, r -> r.pLoss)),
                Experiments.mean(Experiments.column(rs, r -> r.utilOperators)),
                Experiments.mean(Experiments.column(rs, r -> r.utilCars)),
                Experiments.mean(Experiments.column(rs, r -> r.meanQueue)),
                Experiments.mean(Experiments.column(rs, r -> (double) r.completed)),
                Experiments.mean(pr), Experiments.std(pr));
    }

    static String csv(Point q) {
        return String.format(Locale.ROOT, "%d,%d,%.3f,%.3f,%.3f,%.4f,%.4f,%.4f,%.3f,%.2f,%.1f,%.1f",
                q.k(), q.m(), q.t(), q.tSd(), q.waitT(), q.pLoss(), q.uOps(), q.uCars(), q.queue(), q.completed(),
                q.profit(), q.profitSd());
    }

    static final String HEADER = "K,M,T,T_sd,T_wait,P_loss,U_ops,U_cars,L_mean,N_done,Profit,Profit_sd";

    static void pilot(Path dir) throws IOException {
        Params p = base(5, 10);
        p.seed = 31337;
        Results[] rs = Experiments.replicate(p, 30);
        double sT = Experiments.std(Experiments.column(rs, r -> r.meanTotal));
        double sP = Experiments.std(Experiments.column(rs, r -> r.profitPerDay));
        System.out.printf(Locale.ROOT,
                "Пілотна серія (30 прогонів, K=5, M=10): sigma(Tвик)=%.4f хв, sigma(Пр)=%.1f грн%n", sT, sP);
        for (double div : new double[] { 1, 2, 4 }) {
            System.out.printf(Locale.ROOT, "  eps = sigma/%.0f: p = 20*sigma^2/eps^2 = %.0f%n", div, 20 * div * div);
        }
        System.out.printf(Locale.ROOT, "  при p = %d: eps(Tвик) = %.3f хв, eps(Пр) = %.1f грн%n", RUNS, sT / 2, sP / 2);
        try (PrintWriter w = new PrintWriter(dir.resolve("pilot.csv").toFile(), StandardCharsets.UTF_8)) {
            w.println("sigma_T,sigma_Profit");
            w.println(String.format(Locale.ROOT, "%.4f,%.2f", sT, sP));
        }
    }

    static void task1(Path dir) throws IOException {
        Params p = base(5, 10);
        p.seed = 1001;
        Results[] rs = Experiments.replicate(p, RUNS);
        String[] names = { "Tвик, хв", "Tоч, хв", "Pвтр", "Uоп", "Uт", "Lср, шт.", "Nвик за добу", "Пр, грн/добу",
                "Час від першої спроби, хв" };
        double[][] cols = {
                Experiments.column(rs, r -> r.meanTotal), Experiments.column(rs, r -> r.meanWait),
                Experiments.column(rs, r -> r.pLoss), Experiments.column(rs, r -> r.utilOperators),
                Experiments.column(rs, r -> r.utilCars), Experiments.column(rs, r -> r.meanQueue),
                Experiments.column(rs, r -> (double) r.completed), Experiments.column(rs, r -> r.profitPerDay),
                Experiments.column(rs, r -> r.meanFromFirst) };
        System.out.println("Завдання 1: K = 5, M = 10, p = " + RUNS + ", T = " + HORIZON_DAY
                + " хв після перехідного періоду " + TPP + " хв");
        System.out.println("величина;середнє;СКВ прогону;eps=СКВ/2;ДІ Стьюдента (півширина)");
        try (PrintWriter w = new PrintWriter(dir.resolve("task1_summary.csv").toFile(), StandardCharsets.UTF_8)) {
            w.println("name;mean;sigma;eps;ci_half");
            for (int i = 0; i < names.length; i++) {
                double m = Experiments.mean(cols[i]), sd = Experiments.std(cols[i]);
                String line = String.format(Locale.ROOT, "%s;%.4f;%.4f;%.4f;%.4f", names[i], m, sd, sd / 2,
                        Experiments.halfWidth(cols[i]));
                System.out.println(line);
                w.println(line);
            }
        }
        java.util.Random pick = new java.util.Random(2024);
        int n = 2000;
        try (PrintWriter w = new PrintWriter(dir.resolve("task1_sample.csv").toFile(), StandardCharsets.UTF_8)) {
            w.println("T");
            for (int i = 0; i < n; i++) {
                Params q = base(5, 10);
                q.collectTimes = true;
                q.seed = Experiments.seedFor(777, i);
                Results r = new TaxiModel(q).run();
                w.println(String.format(Locale.ROOT, "%.4f", r.times[pick.nextInt(r.times.length)]));
            }
        }
    }

    static void task2(Path dir) throws IOException {
        try (PrintWriter w = new PrintWriter(dir.resolve("task2_k_plus_m_15.csv").toFile(), StandardCharsets.UTF_8)) {
            w.println(HEADER);
            for (int k = 1; k <= 14; k++) {
                Point q = experiment(k, 15 - k, RUNS, 2000 + k);
                w.println(csv(q));
                System.out.println(csv(q));
            }
        }
    }

    static void task3(Path dir) throws IOException {
        int kMax = 10, mMax = 45;
        Point[] pts = java.util.stream.IntStream.range(0, kMax * mMax).parallel().mapToObj(i -> {
            int k = i / mMax + 1, m = i % mMax + 1;
            return experiment(k, m, RUNS, 3000 + i);
        }).toArray(Point[]::new);
        try (PrintWriter w = new PrintWriter(dir.resolve("task3_grid.csv").toFile(), StandardCharsets.UTF_8)) {
            w.println(HEADER);
            for (Point q : pts)
                w.println(csv(q));
        }
        java.util.Arrays.sort(pts, (a, b) -> Double.compare(b.profit(), a.profit()));
        System.out.println("Найкращі 8 точок сітки (K від 1 до " + kMax + ", M від 1 до " + mMax + "):");
        for (int i = 0; i < 8; i++)
            System.out.println(csv(pts[i]));
    }

    static void refine(Path dir) throws IOException {
        int p = 1280;
        int[] ks = { 1, 2, 3 };
        int m0 = 15, m1 = 25;
        int cnt = ks.length * (m1 - m0 + 1);
        double[][] rows = new double[cnt][];
        java.util.stream.IntStream.range(0, cnt).parallel().forEach(i -> {
            int k = ks[i / (m1 - m0 + 1)], m = m0 + i % (m1 - m0 + 1);
            Params q = base(k, m);
            q.seed = 5000 + i;
            Results[] rs = Experiments.replicate(q, p);
            double[] pr = Experiments.column(rs, r -> r.profitPerDay);
            double[] tt = Experiments.column(rs, r -> r.meanTotal);
            rows[i] = new double[] { k, m, Experiments.mean(pr), Experiments.std(pr), Experiments.mean(tt),
                    Experiments.mean(Experiments.column(rs, r -> r.pLoss)),
                    Experiments.mean(Experiments.column(rs, r -> r.utilCars)),
                    Experiments.mean(Experiments.column(rs, r -> r.utilOperators)),
                    Experiments.mean(Experiments.column(rs, r -> (double) r.completed)) };
        });
        try (PrintWriter w = new PrintWriter(dir.resolve("task3_refine.csv").toFile(), StandardCharsets.UTF_8)) {
            w.println("K,M,Profit,Profit_sd,T,P_loss,U_cars,U_ops,N_done,runs");
            for (double[] r : rows) {
                w.println(String.format(Locale.ROOT, "%.0f,%.0f,%.1f,%.1f,%.3f,%.4f,%.4f,%.4f,%.2f,%d", r[0], r[1],
                        r[2], r[3], r[4], r[5], r[6], r[7], r[8], p));
            }
        }
        java.util.Arrays.sort(rows, (a, b) -> Double.compare(b[2], a[2]));
        System.out.println("Найкращі точки після уточнення (p = " + p + "): K, M, Пр, СКВ, Tвик, Pвтр");
        for (int i = 0; i < 8; i++) {
            System.out.printf(Locale.ROOT, "K=%.0f M=%.0f Пр=%.1f ±%.1f (СКВ %.1f) Tвик=%.2f Pвтр=%.3f%n",
                    rows[i][0], rows[i][1], rows[i][2], 1.96 * rows[i][3] / Math.sqrt(p), rows[i][3], rows[i][4],
                    rows[i][5]);
        }
    }

    static void proposals(Path dir) throws IOException {
        int p = 1280;
        int[][] variants = { { 5, 10 }, { 1, 14 }, { 1, 19 }, { 2, 19 } };
        long[] seeds = { 1001, 2001, 5004, 5015 };
        try (PrintWriter w = new PrintWriter(dir.resolve("proposals.csv").toFile(), StandardCharsets.UTF_8)) {
            w.println("K,M,T,T_ci,T_wait,P_loss,U_ops,U_cars,L_mean,N_done,Profit,Profit_ci,staff");
            for (int v = 0; v < variants.length; v++) {
                Params q = base(variants[v][0], variants[v][1]);
                q.seed = seeds[v];
                Results[] rs = Experiments.replicate(q, p);
                double[] t = Experiments.column(rs, r -> r.meanTotal);
                double[] pr = Experiments.column(rs, r -> r.profitPerDay);
                String line = String.format(Locale.ROOT, "%d,%d,%.2f,%.2f,%.2f,%.4f,%.4f,%.4f,%.2f,%.1f,%.0f,%.0f,%d",
                        variants[v][0], variants[v][1], Experiments.mean(t), Experiments.halfWidth(t),
                        Experiments.mean(Experiments.column(rs, r -> r.meanWait)),
                        Experiments.mean(Experiments.column(rs, r -> r.pLoss)),
                        Experiments.mean(Experiments.column(rs, r -> r.utilOperators)),
                        Experiments.mean(Experiments.column(rs, r -> r.utilCars)),
                        Experiments.mean(Experiments.column(rs, r -> r.meanQueue)),
                        Experiments.mean(Experiments.column(rs, r -> (double) r.completed)),
                        Experiments.mean(pr), Experiments.halfWidth(pr), variants[v][0] + variants[v][1]);
                w.println(line);
                System.out.println(line);
            }
        }
    }

    static void sensitivity(Path dir) throws IOException {
        String[] names = { "базовий", "черга до 11 замовлень", "набір 1 хв", "доба починається з порожньої системи",
                "потік викликів на 10 % інтенсивніший" };
        int runs = 160;
        try (PrintWriter w = new PrintWriter(dir.resolve("sensitivity.csv").toFile(), StandardCharsets.UTF_8)) {
            w.println("variant;K;M;profit;T;P_loss");
            for (int v = 0; v < names.length; v++) {
                final int vv = v;
                int ks = 3, m0 = 12, m1 = 30, cnt = ks * (m1 - m0 + 1);
                double[][] res = new double[cnt][];
                java.util.stream.IntStream.range(0, cnt).parallel().forEach(i -> {
                    int k = 1 + i / (m1 - m0 + 1), m = m0 + i % (m1 - m0 + 1);
                    Params q = base(k, m);
                    q.seed = 9000 + i;
                    if (vv == 1)
                        q.queueMax = 11;
                    if (vv == 2)
                        q.dialTime = 1.0;
                    if (vv == 3)
                        q.warmup = 0;
                    if (vv == 4)
                        q.arrivalMean = 3.0 / 1.1;
                    Results[] rs = Experiments.replicate(q, runs);
                    res[i] = new double[] { k, m, Experiments.mean(Experiments.column(rs, r -> r.profitPerDay)),
                            Experiments.mean(Experiments.column(rs, r -> r.meanTotal)),
                            Experiments.mean(Experiments.column(rs, r -> r.pLoss)) };
                });
                double[] best = res[0];
                for (double[] r : res)
                    if (r[2] > best[2])
                        best = r;
                String line = String.format(Locale.ROOT, "%s;%.0f;%.0f;%.0f;%.2f;%.3f", names[v], best[0], best[1],
                        best[2], best[3], best[4]);
                System.out.println(line);
                w.println(line);
            }
        }
    }
}
