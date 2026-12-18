package gov.nasa.jpl.ammos.asec.kmc.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * Tests the Java version check in the appassembler launcher template ({@code appassembler/apptemplate}), which becomes
 * {@code bin/kmc-sa-mgmt}. The filtered template is taken from the classpath, appassembler's tokens are substituted
 * the way the plugin would, and the resulting script is run against a stub {@code java} that reports a chosen version.
 */
@EnabledOnOs({OS.LINUX, OS.MAC})
public class LauncherScriptTest {

    private static final String TEMPLATE = "/appassembler/apptemplate";
    private static final String LAUNCHED = "LAUNCHED";

    // Scratch space lives under target/ rather than java.io.tmpdir: /tmp is often mounted noexec, which would stop
    // the stub java from running.
    private Path tmp;

    private Path script;
    private Path stubJava;

    @BeforeEach
    void setUp() throws IOException {
        Path target = Path.of(System.getProperty("basedir", "."), "target");
        Files.createDirectories(target);
        tmp = Files.createTempDirectory(target, "launcher-test-");

        String template;
        try (InputStream in = LauncherScriptTest.class.getResourceAsStream(TEMPLATE)) {
            assertNotNull(in, "launcher template not found on classpath: " + TEMPLATE);
            template = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String body = template
                .replace("@LICENSE_HEADER@", "")
                .replace("@ENV_SETUP@", "")
                .replace("@ENDORSED_DIR@", "")
                .replace("@EXTRA_JVM_ARGUMENTS@", "")
                .replace("@APP_ARGUMENTS@", "")
                .replace("@UNIX_BACKGROUND@", "")
                .replace("@REPO@", "lib")
                .replace("@APP_NAME@", "kmc-sa-mgmt")
                .replace("@MAINCLASS@", "Main");
        assertFalse(body.matches("(?s).*@[A-Z_]+@.*"), "unreplaced appassembler token in template");

        Path bin = Files.createDirectories(tmp.resolve("app/bin"));
        script = bin.resolve("kmc-sa-mgmt");
        Files.writeString(script, body);

        // Stub java: "-version" prints $FAKE_JAVA_VERSION_OUTPUT to stderr; anything else is a successful launch.
        Path jdkBin = Files.createDirectories(tmp.resolve("fakejdk/bin"));
        stubJava = jdkBin.resolve("java");
        Files.writeString(stubJava, "#!/bin/sh\n"
                + "if [ \"$1\" = \"-version\" ]; then\n"
                + "  printf '%s\\n' \"$FAKE_JAVA_VERSION_OUTPUT\" >&2\n"
                + "  exit 0\n"
                + "fi\n"
                + "echo " + LAUNCHED + "\n");
        Files.setPosixFilePermissions(stubJava, PosixFilePermissions.fromString("rwxr-xr-x"));
    }

    @AfterEach
    void tearDown() throws IOException {
        if (tmp != null) {
            try (Stream<Path> files = Files.walk(tmp)) {
                files.sorted(Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
            }
        }
    }

    private record Result(int exitCode, String stdout, String stderr) {
    }

    private Result run(String versionOutput, boolean useJavacmd) throws Exception {
        ProcessBuilder pb = new ProcessBuilder("bash", script.toString());
        pb.environment().put("FAKE_JAVA_VERSION_OUTPUT", versionOutput);
        pb.environment().remove("JAVACMD");
        pb.environment().remove("JAVA_HOME");
        pb.environment().remove("CLASSPATH_PREFIX");
        if (useJavacmd) {
            pb.environment().put("JAVACMD", stubJava.toString());
        } else {
            pb.environment().put("JAVA_HOME", tmp.resolve("fakejdk").toString());
        }
        Path out = tmp.resolve("stdout.txt");
        Path err = tmp.resolve("stderr.txt");
        pb.redirectOutput(out.toFile());
        pb.redirectError(err.toFile());
        Process p = pb.start();
        assertTrue(p.waitFor(30, TimeUnit.SECONDS), "launcher script timed out");
        return new Result(p.exitValue(), Files.readString(out), Files.readString(err));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "openjdk version \"21.0.13.1\" 2026-11-17 LTS",
            "openjdk version \"21.0.5\" 2024-10-15 LTS",
            "openjdk version \"21\" 2023-09-19",
            "openjdk version \"22-ea\" 2024-03-19",
            "openjdk version \"25\" 2025-09-16 LTS",
            "Picked up JAVA_TOOL_OPTIONS: -Xmx1g\nopenjdk version \"21.0.5\" 2024-10-15 LTS"
    })
    void acceptsJava21OrNewer(String versionOutput) throws Exception {
        Result r = run(versionOutput, true);
        assertEquals(0, r.exitCode(), r.stderr());
        assertTrue(r.stdout().contains(LAUNCHED), "java was not launched: " + r.stdout());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "openjdk version \"17.0.21.1\" 2026-11-17 LTS",
            "openjdk version \"17\" 2021-09-14",
            "openjdk version \"11.0.21\" 2023-10-17",
            "openjdk version \"1.8.0_392\"",
            "java version \"1.8.0_392\""
    })
    void rejectsOlderJava(String versionOutput) throws Exception {
        Result r = run(versionOutput, true);
        assertEquals(1, r.exitCode());
        assertTrue(r.stderr().contains("Java 21 or newer is required"), r.stderr());
        assertFalse(r.stdout().contains(LAUNCHED), "java was launched despite the version check");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "something went wrong",
            "openjdk version \"\" 2024-01-01"
    })
    void failsClosedWhenVersionCannotBeParsed(String versionOutput) throws Exception {
        Result r = run(versionOutput, true);
        assertEquals(1, r.exitCode());
        assertTrue(r.stderr().contains("unable to determine Java version"), r.stderr());
        assertFalse(r.stdout().contains(LAUNCHED), "java was launched despite the version check");
    }

    @Test
    void usesJavaHomeWhenJavacmdIsNotSet() throws Exception {
        Result r = run("openjdk version \"21.0.5\" 2024-10-15 LTS", false);
        assertEquals(0, r.exitCode(), r.stderr());
        assertTrue(r.stdout().contains(LAUNCHED), "java was not launched via JAVA_HOME: " + r.stdout());
    }

    @Test
    void javaHomeJavaIsVersionChecked() throws Exception {
        Result r = run("openjdk version \"17.0.21.1\" 2026-11-17 LTS", false);
        assertEquals(1, r.exitCode());
        assertTrue(r.stderr().contains("Java 21 or newer is required"), r.stderr());
    }
}
