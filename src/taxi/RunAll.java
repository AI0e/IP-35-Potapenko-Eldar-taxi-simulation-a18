package taxi;

import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class RunAll {

    public static void main(String[] args) throws Exception {
        Files.createDirectories(Path.of("results"));
        PrintStream console = System.out;

        console.println("=== 1/3. ВЕРИФІКАЦІЯ МОДЕЛІ ===");
        Verification.main(new String[] { "results/verification.txt" });
        System.setOut(console);
        console.println(Files.readString(Path.of("results/verification.txt")));

        console.println("=== 2/3. ПРОТОКОЛ ПОДІЙ (K=1, M=1, max=2) ===");
        Main.main(new String[] { "log", "results/protocol.txt" });
        System.setOut(console);
        console.println("Протокол збережено у results/protocol.txt");

        console.println("=== 3/3. УСІ СЕРІЇ ЕКСПЕРИМЕНТІВ (Study) ===");
        String[] commands = {
                "transient",
                "pilot",
                "task1",
                "task2",
                "task3",
                "refine",
                "proposals",
                "sensitivity"
        };

        for (String cmd : commands) {
            console.println("\n--- Запуск серії: " + cmd + " ---");
            Study.main(new String[] { cmd, "results" });
        }

        console.println("\nГОТОВО! Усі файли збережено в папку results/");
    }
}