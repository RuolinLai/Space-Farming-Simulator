import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.stream.Stream;

/**
 * Builds dist/SpaceFarm.jar — a double-clickable, runnable JAR.
 *
 * Usage (from the project folder, needs a JDK 17+):
 *     java tools/BuildJar.java
 *
 * Written in Java so it works the same on Windows, macOS and Linux and only
 * needs the `java` command (not `jar`, which is often missing from PATH).
 */
public class BuildJar {
    static final String MAIN_CLASS = "spacefarm.SpaceFarmSimulator";
    static final Path SRC     = Paths.get("src");
    static final Path CLASSES = Paths.get("build", "classes");
    static final Path JAR     = Paths.get("dist", "SpaceFarm.jar");

    public static void main(String[] args) throws IOException {
        if (!Files.isDirectory(SRC)) fail("Run this from the project folder (src/ not found).");

        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        if (javac == null) fail("No Java compiler found. Install a JDK (not just a JRE), version 17 or newer.");

        // 1. Clean and compile. --release 17 makes the JAR run on any Java 17+.
        deleteRecursively(CLASSES);
        Files.createDirectories(CLASSES);
        List<String> cmd = new ArrayList<>(List.of(
            "-encoding", "UTF-8", "--release", "17", "-d", CLASSES.toString()));
        try (Stream<Path> files = Files.walk(SRC)) {
            files.filter(p -> p.toString().endsWith(".java")).forEach(p -> cmd.add(p.toString()));
        }
        System.out.println("Compiling " + (cmd.size() - 6) + " source files...");
        if (javac.run(null, null, null, cmd.toArray(new String[0])) != 0) fail("Compilation failed.");

        // 2. Package with a manifest that names the main class.
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, MAIN_CLASS);

        Files.createDirectories(JAR.getParent());
        try (OutputStream out = Files.newOutputStream(JAR);
             JarOutputStream jar = new JarOutputStream(out, manifest);
             Stream<Path> classes = Files.walk(CLASSES)) {
            for (Path p : (Iterable<Path>) classes.filter(Files::isRegularFile).sorted()::iterator) {
                String name = CLASSES.relativize(p).toString().replace('\\', '/');
                jar.putNextEntry(new JarEntry(name));
                Files.copy(p, jar);
                jar.closeEntry();
            }
        }
        System.out.printf("Built %s (%d KB)%n", JAR.toAbsolutePath(), Files.size(JAR) / 1024);
        System.out.println("Run it with:  java -jar " + JAR + "   (or double-click it)");
    }

    static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : (Iterable<Path>) walk.sorted(Comparator.reverseOrder())::iterator) Files.delete(p);
        }
    }

    static void fail(String msg) {
        System.err.println("ERROR: " + msg);
        System.exit(1);
    }
}
