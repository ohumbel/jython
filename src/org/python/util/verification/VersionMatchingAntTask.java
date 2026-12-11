package org.python.util.verification;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.Task;

public class VersionMatchingAntTask extends Task {

    private static final Map<String, List<String>> ARTEFACT_NAME_FORMATS;

    static {
        ARTEFACT_NAME_FORMATS = new HashMap<>();
        ARTEFACT_NAME_FORMATS.put("rev_ant", List.of("ant-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_antlr", //
                        List.of("antlr-complete-%s.jar", //
                                        "antlr-runtime-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_asm", //
                        List.of("asm-%s.jar", //
                                        "asm-commons-%s.jar", //
                                        "asm-util-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_assertj", List.of("assertj-core-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_bouncycastle", //
                        List.of("bcpkix-jdk18on-%s.jar", //
                                        "bcprov-jdk18on-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_commons_compress", List.of("commons-compress-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_commons_io", List.of("commons-io-%s.jar"));
        // ATTN: failureaccess is related to google, but has a fixed version
        ARTEFACT_NAME_FORMATS.put("rev_guava", //
                        List.of("guava-%s.jar", //
                                        "failureaccess-1.0.3.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_icu4j", List.of("icu4j-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_informix", List.of("jdbc-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_jakarta_servlet_api", List.of("jakarta.servlet-api-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_java_sizeof", List.of("java-sizeof-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_jarjar", List.of("ant-jarjar-%s.jar", "jarjar-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_jffi", List.of("jffi-%s.jar", "jffi-%s-native.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_jline", List.of("jline-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_jnr_constants", List.of("jnr-constants-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_jnr_ffi", List.of("jnr-ffi-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_jnr_netdb", List.of("jnr-netdb-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_jnr_posix", List.of("jnr-posix-%s.jar"));
        // ATTN: opentest4j has a fixed version
        ARTEFACT_NAME_FORMATS.put("rev_junit", //
                        List.of("junit-jupiter-%s.jar", //
                                        "junit-jupiter-api-%s.jar", //
                                        "junit-jupiter-engine-%s.jar", //
                                        "junit-jupiter-params-%s.jar", //
                                        "junit-platform-commons-%s.jar", //
                                        "junit-platform-engine-%s.jar", //
                                        "junit-platform-launcher-%s.jar", //
                                        "opentest4j-1.3.0.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_netty", //
                        List.of("netty-buffer-%s.jar", //
                                        "netty-codec-base-%s.jar", //
                                        "netty-common-%s.jar", //
                                        "netty-handler-%s.jar", //
                                        "netty-resolver-%s.jar", //
                                        "netty-transport-%s.jar", //
                                        "netty-transport-native-unix-common-%s.jar"));
        ARTEFACT_NAME_FORMATS.put("rev_oracle", List.of("ojdbc8-%s.jar"));
    }

    @Override
    public void execute() throws BuildException {
        try {
            Set<String> gradleArtefacts = parseGradleArtefacts();
            Set<String> antArtefacts = parseAntArtefacts();
            gradleArtefacts.forEach(gradleArtefact -> checkAntArtefact(gradleArtefact, antArtefacts));
        } catch (IOException ioe) {
            throw new BuildException(ioe);
        }
    }

    Set<String> parseGradleArtefacts() throws IOException {
        Set<String> gradleArtefacts = new HashSet<>();
        Path buildXml = getBuildXmlPath();
        Path toml = buildXml.getParent().resolve("gradle").resolve("libs.versions.toml");
        if (Files.exists(toml)) {
            List<String> lines = Files.readAllLines(toml);
            lines.forEach(line -> addGradleArtefacts(line, gradleArtefacts));
        }
        return gradleArtefacts;
    }

    Set<String> parseAntArtefacts() throws IOException {
        Set<String> antArtefacts = new HashSet<>();
        Path buildXml = getBuildXmlPath();
        if (Files.exists(buildXml)) {
            List<String> lines = Files.readAllLines(buildXml);
            lines.forEach(line -> addAntArtefact(line, antArtefacts));
        }
        return antArtefacts;
    }

    static List<String> calculateGradleArtefacts(String revisionName, String revision) throws BuildException {
        List<String> artefactNames = new ArrayList<>();
        List<String> artefactNameFormats = ARTEFACT_NAME_FORMATS.get(revisionName);
        if (artefactNameFormats != null) {
            for (String artefactNameFormat : artefactNameFormats) {
                artefactNames.add(artefactNameFormat.formatted(revision));
            }
            return artefactNames;
        } else {
            throw new BuildException("Missing artefact name format(s) for '" + revisionName + "'");
        }
    }

    static String unquote(String input) {
        if (input != null) {
            if (input.startsWith("\"")) {
                input = input.substring(1);
            }
            if (input.endsWith("\"")) {
                input = input.substring(0, input.length() - 1);
            }
        }
        return input;
    }

    static void checkAntArtefact(String gradleArtefact, Set<String> antArtefacts) throws BuildException {
        if (!antArtefacts.contains(gradleArtefact)) {
            throw new BuildException("Gradle artefact '" + gradleArtefact
                            + "' is missing from build.xml. Please synchronize extlibs and build.xml with libs.versions.toml.");
        }
    }

    private static void addGradleArtefacts(String line, Set<String> gradleArtefacts) {
        line = line.trim();
        if (line.startsWith("rev_")) {
            int assignmentIndex = line.indexOf('=');
            if (assignmentIndex > 0) {
                String revisionName = line.substring(0, assignmentIndex - 1).trim();
                String revision = unquote(line.substring(assignmentIndex + 1).trim());
                for (String gradleArtefact : calculateGradleArtefacts(revisionName, revision)) {
                    gradleArtefacts.add(gradleArtefact);
                }
            }
        }
    }

    private static void addAntArtefact(String line, Set<String> artefacts) {
        line = line.trim();
        if (line.contains(".jar\"")) {
            if (line.startsWith("<file name=\"")) {
                int quoteIndex = line.indexOf('"');
                artefacts.add(line.substring(quoteIndex + 1, line.indexOf('"', quoteIndex + 2)));
            }
             String pathStart = "<pathelement path=\"extlibs/";
             if (line.startsWith(pathStart)) {
                 int startIndex = pathStart.length();
                 artefacts.add(line.substring(startIndex, line.indexOf('"', startIndex + 1)));
             }
            String zipfileStart = "<zipfileset src=\"extlibs/";
            if (line.startsWith(zipfileStart)) {
                int startIndex = zipfileStart.length();
                artefacts.add(line.substring(startIndex, line.indexOf('"', startIndex + 1)));
            }
        }
    }

    private Path getBuildXmlPath() {
        return Paths.get(getLocation().getFileName());
    }

}
