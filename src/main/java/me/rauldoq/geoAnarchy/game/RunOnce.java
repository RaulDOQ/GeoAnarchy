package me.rauldoq.geoAnarchy.game;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * Console commands to run once, at the next start: plugins/GeoAnarchy/run-once.txt, one command per line.
 * Lines starting with # are notes and blank lines are skipped. Once the server has finished starting (so
 * LuckPerms and every other plugin is ready), each command runs from the console, in order, and the file is
 * renamed to run-once-&lt;date&gt;.done with the result written next to each command. Nothing runs twice.
 * <p>
 * This lets setup steps that need the console (LuckPerms groups, for example) be prepared as a file.
 * Whoever can upload files to the server could already replace plugins, so it gives nobody new powers.
 */
public final class RunOnce {

    public static final String FILE = "run-once.txt";

    private RunOnce() {
    }

    /** The commands in the file's lines: no notes, no blank lines, no leading "/". */
    public static List<String> commands(List<String> lines) {
        List<String> commands = new ArrayList<>();
        for (String line : lines) {
            String command = line.strip();
            if (command.isEmpty() || command.startsWith("#")) {
                continue;
            }
            while (command.startsWith("/")) {
                command = command.substring(1).strip();
            }
            if (!command.isEmpty()) {
                commands.add(command);
            }
        }
        return commands;
    }

    /**
     * Runs the file, if there is one, and moves it out of the way. {@code console} runs one command and says
     * whether the server knew it. Returns how many commands ran.
     */
    public static int run(Path folder, Predicate<String> console, Logger log) {
        Path file = folder.resolve(FILE);
        if (!Files.isRegularFile(file)) {
            return 0;
        }
        int ran = 0;
        try {
            List<String> lines = new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8));
            int next = 1;
            if (!lines.isEmpty() && lines.getFirst().startsWith(CURSOR))
                next = Integer.parseInt(lines.getFirst().substring(CURSOR.length()));
            else lines.addFirst(CURSOR + next);
            if (next < 1 || next > lines.size()) throw new IOException("invalid run-once cursor");
            for (int i = next; i < lines.size(); i++) {
                List<String> parsed = commands(List.of(lines.get(i)));
                if (parsed.isEmpty()) continue;
                String command = parsed.getFirst();
                lines.add(++i, INTERRUPTED);
                lines.set(0, CURSOR + (i + 1));
                save(file, lines); // Claim before dispatch. A crash leaves this line visible and the tail runnable.
                boolean known = false;
                try {
                    known = console.test(command);
                } catch (RuntimeException error) {
                    log.warning("run-once: '" + command + "' failed: " + error.getMessage());
                }
                ran++;
                lines.set(i, known ? OK : UNKNOWN);
                log.info("run-once: " + command + (known ? "" : "  <- unknown command"));
            }
            save(file, lines);
            String when = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss_SSS"));
            Files.move(file, folder.resolve("run-once-" + when + ".done"));
        } catch (IOException | NumberFormatException error) {
            log.warning("Could not finish " + FILE + ": " + error.getMessage());
        }
        return ran;
    }

    private static final String CURSOR = "# GeoAnarchy run-once next line: ";
    private static final String INTERRUPTED = "#   interrupted: check the console before retrying manually";
    private static final String OK = "#   ok (see the console for what it printed)";
    private static final String UNKNOWN = "#   the server did not know this command";

    private static void save(Path file, List<String> lines) throws IOException {
        Path temp = file.resolveSibling(FILE + ".tmp");
        Files.writeString(temp, String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
        Files.move(temp, file, java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }
}
