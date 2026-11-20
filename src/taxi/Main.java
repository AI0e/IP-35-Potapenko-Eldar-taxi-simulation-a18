package taxi;

import java.util.Locale;

public final class Main {
    public static void main(String[] args) {
        System.setOut(new java.io.PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        if (args.length > 0 && args[0].equals("log")) {
            if (args.length > 1)
                redirect(args[1]);
            Params p = new Params();
            p.operators = 1;
            p.cars = 1;
            p.queueMax = 2;
            p.horizon = 40;
            p.seed = 7;
            p.logLimit = 60;
            Results r = new TaxiModel(p).run();
            System.out.println("  Час, хв    Подія      Запит  K1   L3   K3   Зміна стану");
            r.log.forEach(System.out::println);
            return;
        }
        Params p = new Params();
        p.warmup = 600;
        Results r = new TaxiModel(p).run();
        System.out.println(String.format(Locale.ROOT,
                "K=%d, M=%d, T=%.0f хв: Tвик=%.2f хв, Tоч=%.2f хв, Pвтр=%.3f, Uоп=%.3f, Uт=%.3f, Lср=%.2f, Nвик=%d, Пр=%.0f грн",
                p.operators, p.cars, r.observation, r.meanTotal, r.meanWait, r.pLoss,
                r.utilOperators, r.utilCars, r.meanQueue, r.completed, r.profitPerDay));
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
}
