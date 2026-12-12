package za.co.neroland.nerocreatures.command;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Minecraft 26.4 (and Fabric API's command mixin for it) accepts only a permission check in a server command's
 * {@code requires(...)}: the result of {@code Commands.hasPermission(...)}. A lambda, a method reference or a
 * composed predicate throws while the command tree is built, which stops a world from being created or loaded.
 * On lines below 1.21.6 {@code gamemasters()} returns a lambda; that is fine, since only 26.4 validates it.
 * Every {@code .requires(...)} in the main sources must therefore be one of the allowed permission helpers;
 * anything else (a player check, a config switch) belongs in the command's body.
 */
class CommandRequirementsScanTest {

    /** The only arguments a {@code .requires(...)} may start with. */
    private static final List<String> ALLOWED = List.of("gamemasters()", "Commands.hasPermission(");

    private static final List<String> SOURCE_ROOTS = List.of(
            "common/src/main/java", "fabric/src/main/java", "neoforge/src/main/java", "forge/src/main/java");

    private static Path repoRoot() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (Path p = dir; p != null; p = p.getParent()) {
            if (Files.isDirectory(p.resolve("common/src/main/java/za/co/neroland/nerocreatures"))) {
                return p;
            }
        }
        throw new IllegalStateException("repository root not found above " + dir);
    }

    @Test
    @DisplayName("every command requires(...) is a plain permission check")
    void requiresArePermissionChecks() throws IOException {
        Path root = repoRoot();
        List<String> bad = new ArrayList<>();
        int checked = 0;
        for (String rel : SOURCE_ROOTS) {
            Path dir = root.resolve(rel);
            if (!Files.isDirectory(dir)) {
                continue;
            }
            List<Path> files;
            try (Stream<Path> walk = Files.walk(dir)) {
                files = walk.filter(p -> p.toString().endsWith(".java")).sorted().toList();
            }
            for (Path file : files) {
                String src = Files.readString(file, StandardCharsets.UTF_8);
                int from = 0;
                while (true) {
                    int at = src.indexOf(".requires(", from);
                    if (at < 0) {
                        break;
                    }
                    int open = at + ".requires(".length();
                    int close = matchingParen(src, open);
                    from = open;
                    if (close < 0) {
                        bad.add(where(root, file, src, at) + ": unbalanced requires(");
                        continue;
                    }
                    String arg = src.substring(open, close).strip();
                    if (arg.isEmpty()) {
                        continue; // an accessor such as kind.requires(), not a command requirement
                    }
                    checked++;
                    boolean allowed = ALLOWED.stream().anyMatch(arg::startsWith)
                            && !arg.contains("->") && !arg.contains("::");
                    if (!allowed) {
                        bad.add(where(root, file, src, at) + ": requires(" + arg.replaceAll("\\s+", " ") + ")");
                    }
                }
            }
        }
        assertTrue(checked > 0, "no command requires(...) found; is the source root right?");
        assertTrue(bad.isEmpty(), "requires(...) must be a permission check on Minecraft 26.4; move the rest into "
                + "the command body: " + bad);
    }

    /** Index of the ')' closing the '(' just before {@code open}, or -1. */
    private static int matchingParen(String src, int open) {
        int depth = 1;
        for (int i = open; i < src.length(); i++) {
            char c = src.charAt(i);
            if (c == '"') {
                i = skipString(src, i);
            } else if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    private static int skipString(String src, int quote) {
        for (int i = quote + 1; i < src.length(); i++) {
            char c = src.charAt(i);
            if (c == '\\') {
                i++;
            } else if (c == '"' || c == '\n') {
                return i;
            }
        }
        return src.length();
    }

    private static String where(Path root, Path file, String src, int at) {
        int line = 1;
        for (int i = 0; i < at; i++) {
            if (src.charAt(i) == '\n') {
                line++;
            }
        }
        return root.relativize(file).toString().replace('\\', '/') + ":" + line;
    }
}
