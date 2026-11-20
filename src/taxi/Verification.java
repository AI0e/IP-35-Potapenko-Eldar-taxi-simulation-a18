package taxi;

import java.util.Locale;

public final class Verification {
    private static int failed = 0;
    private static int totalViolations = 0;

    public static void main(String[] args) {
        System.setOut(new java.io.PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        if (args.length > 0)
            redirect(args[0]);
        generatorsTest();
        System.out.println();
        System.out.println(String.format(Locale.ROOT, "%-58s %10s %20s  %s", "Сценарій / величина", "Аналітично",
                "Імітація (середнє ± ДІ)", "Висновок"));

        for (int k = 1; k <= 2; k++) {
            Params p = new Params();
            p.arrivalOrder = 1;
            p.maxAttempts = 1;
            p.operators = k;
            p.cars = 10000;
            p.queueMax = 100000;
            p.warmup = 100;
            p.horizon = 200000;
            double a = p.dialTime / p.arrivalMean;
            double num = Math.pow(a, k) / factorial(k), den = 0;
            for (int i = 0; i <= k; i++)
                den += Math.pow(a, i) / factorial(i);
            Results[] rs = Experiments.replicate(p, 30);
            row("Формула Ерланга B, K = " + k + ": Pвтр", num / den, Experiments.column(rs, r -> r.pLoss), 0);
            count(rs);
        }

        double tdrive = 60 * 9.98 * Math.log(40.0 / 30.0) / 10.0;
        double tTrip = tdrive + 40;
        {
            Params p = new Params();
            p.operators = 50;
            p.cars = 100;
            p.warmup = 600;
            p.horizon = 20000;
            Results[] rs = Experiments.replicate(p, 100);
            row("K = 50, M = 100: Tвик, хв", tTrip, Experiments.column(rs, r -> r.meanTotal), 0);
            row("K = 50, M = 100: Tоч, хв", 0.0, Experiments.column(rs, r -> r.meanWait), 0.01);
            row("K = 50, M = 100: Uт", tTrip / (3.0 * 100), Experiments.column(rs, r -> r.utilCars), 0);
            row("K = 50, M = 100: Pвтр", 0.0, Experiments.column(rs, r -> r.pLoss), 0.0005);
            count(rs);
        }

        {
            Params p = new Params();
            p.operators = 50;
            p.cars = 0;
            p.queueMax = 0;
            p.warmup = 100;
            p.horizon = 20000;
            Results[] rs = Experiments.replicate(p, 30);
            row("M = 0, max = 0: спроб на одного втраченого абонента", 4.0,
                    Experiments.column(rs, r -> (double) r.attempts / r.lost), 0.01);
            row("M = 0, max = 0: Pвтр", 1.0, Experiments.column(rs, r -> r.pLoss), 0.001);
            count(rs);
        }

        {
            Params p = new Params();
            p.warmup = 600;
            p.horizon = 1440;
            Results[] rs = Experiments.replicate(p, 30);
            double bound = 1440.0 * 10 / tTrip;
            row("K = 5, M = 10: Nвик за добу (верхня межа 1440·M / (tд+tп))", bound,
                    Experiments.column(rs, r -> r.completed * 1440.0 / r.observation), bound * 0.03);
            row("K = 5, M = 10: Uт", 1.0, Experiments.column(rs, r -> r.utilCars), 0.02);
            row("K = 5, M = 10: Lср / (λ·Tоч), закон Літтла", 1.0,
                    Experiments.column(rs, r -> r.meanQueue / (r.accepted / r.observation * r.meanWait)), 0.03);
            count(rs);
        }

        System.out.println();
        System.out.println(
                "Порушень умов маршрутизації та інваріантів (Nblocked) за всіма прогонами: " + totalViolations);
        if (totalViolations != 0)
            failed++;
        System.out.println(failed == 0 ? "ВЕРИФІКАЦІЮ ПРОЙДЕНО" : "Є розбіжності: " + failed);
    }

    static void redirect(String file) {
        try {
            java.nio.file.Path p = java.nio.file.Path.of(file);
            if (p.getParent() != null)
                java.nio.file.Files.createDirectories(p.getParent());
            System.setOut(new java.io.PrintStream(new java.io.FileOutputStream(file), true,
                    java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void row(String name, double expected, double[] sim, double tol) {
        double m = Experiments.mean(sim), h = Experiments.halfWidth(sim);
        boolean ok = Math.abs(m - expected) <= h + tol;
        if (!ok)
            failed++;
        System.out.println(String.format(Locale.ROOT, "%-58s %10.4f %12.4f ± %-7.4f  %s", name, expected, m, h,
                ok ? "збігається" : "РОЗБІЖНІСТЬ"));
    }

    private static void count(Results[] rs) {
        for (Results r : rs)
            totalViolations += r.violations;
    }

    private static double factorial(int n) {
        double f = 1;
        for (int i = 2; i <= n; i++)
            f *= i;
        return f;
    }

    private static void generatorsTest() {
        Params p = new Params();
        Rng rng = new Rng(12345);
        int n = 1_000_000;
        double sa = 0, sa2 = 0, sd = 0, sv = 0, sinv = 0, sr = 0;
        int[] cnt = new int[p.distanceKm.length];
        for (int i = 0; i < n; i++) {
            double a = rng.erlang(3.0, 2);
            sa += a;
            sa2 += a * a;
            int k = rng.discrete(p.distanceProb);
            cnt[k]++;
            sd += p.distanceKm[k];
            double v = rng.unif(35, 5);
            sv += v;
            sinv += 1.0 / v;
            sr += rng.unif(40, 10);
        }
        double ma = sa / n, sda = Math.sqrt(sa2 / n - ma * ma);
        double chi = 0;
        for (int k = 0; k < cnt.length; k++) {
            double e = n * p.distanceProb[k];
            chi += (cnt[k] - e) * (cnt[k] - e) / e;
        }
        System.out.println("Перевірка генераторів (10^6 значень):");
        System.out.println(String.format(Locale.ROOT,
                "  Ерланг-2: середнє %.4f (очікується 3,0000), СКВ %.4f (очікується 2,1213)", ma, sda));
        System.out.println(String.format(Locale.ROOT,
                "  Відстань: середнє %.4f км (очікується 9,9800), χ² = %.2f (критичне значення 11,07 при 5 ступенях свободи)",
                sd / n, chi));
        System.out.println(String.format(Locale.ROOT,
                "  Швидкість: середнє %.4f км/год (35,0000), M[1/v] = %.6f год/км (0,028768)", sv / n, sinv / n));
        System.out.println(String.format(Locale.ROOT, "  Тривалість поїздки: середнє %.4f хв (40,0000)", sr / n));
    }
}
