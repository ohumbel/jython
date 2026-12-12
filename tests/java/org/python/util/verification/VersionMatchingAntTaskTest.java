package org.python.util.verification;

import static java.nio.file.Files.exists;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.python.util.verification.VersionMatchingAntTask.calculateGradleArtefacts;
import static org.python.util.verification.VersionMatchingAntTask.checkAntArtefact;
import static org.python.util.verification.VersionMatchingAntTask.unquote;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class VersionMatchingAntTaskTest {

    static Set<String> antArtefacts = new HashSet<>();

    private VersionMatchingAntTask task;

    @BeforeEach
    void setUp() throws Exception {
        task = new VersionMatchingAntTask();
        setLocationToBuildXml();
        // add all ant artefacts to a static collection (for parameterized tests
        antArtefacts.addAll(task.parseAntArtefacts());
    }



    @Test
    void testGetLocation() {
        Location location = task.getLocation();
        String fileName = location.getFileName();
        assertTrue(fileName.endsWith("build.xml"));
    }

    @Test
    void testParseGradleAretfacts() throws IOException {
        Set<String> gradleArtefacts = task.parseGradleArtefacts();
        assertNotNull(gradleArtefacts);
        assertEquals(42, gradleArtefacts.size());
    }

    @Test
    void testParseAntArtefacts() throws IOException {
        // these are live artefacts - replace when upgrading
        Set<String> expectedAntArtefacts = Set.of(//
                        "ant-1.10.18.jar", //
                        "ant-jarjar-1.18.1.jar", // "
                        "antlr-complete-3.5.3.jar", //
                        "antlr-runtime-3.5.3.jar", //
                        "asm-9.11.1.jar", //
                        "asm-commons-9.11.1.jar", //
                        "asm-util-9.11.1.jar", //
                        "assertj-core-3.27.7.jar", // "
                        "bcpkix-jdk18on-1.87.jar", //
                        "bcprov-jdk18on-1.87.jar", //
                        "commons-compress-1.28.0.jar", //
                        "commons-io-2.22.0.jar", //
                        "failureaccess-1.0.3.jar", //
                        "guava-33.8.0-jre.jar", //
                        "icu4j-79.1.jar", //
                        "jakarta.servlet-api-6.1.0.jar", //
                        "jarjar-1.18.1.jar", //
                        "java-sizeof-0.0.5.jar", //
                        "jdbc-15.0.1.4.jar", //
                        "jffi-1.4.7-native.jar", //
                        "jffi-1.4.7.jar", //
                        "jline-4.7.1.jar", //
                        "jnr-constants-0.11.4.jar", //
                        "jnr-ffi-2.3.7.jar", //
                        "jnr-netdb-1.2.0.jar", //
                        "jnr-posix-3.2.9.jar", //
                        "junit-jupiter-6.1.3.jar", //
                        "junit-jupiter-api-6.1.3.jar", //
                        "junit-jupiter-engine-6.1.3.jar", //
                        "junit-jupiter-params-6.1.3.jar", //
                        "junit-platform-commons-6.1.3.jar", //
                        "junit-platform-engine-6.1.3.jar", //
                        "junit-platform-launcher-6.1.3.jar", //
                        "mysql-connector-j-9.7.0.jar", //
                        "netty-buffer-4.2.22.Final.jar", //
                        "netty-codec-base-4.2.22.Final.jar", //
                        "netty-common-4.2.22.Final.jar", //
                        "netty-handler-4.2.22.Final.jar", //
                        "netty-resolver-4.2.22.Final.jar", //
                        "netty-transport-4.2.22.Final.jar", //
                        "netty-transport-native-unix-common-4.2.22.Final.jar", //
                        "ojdbc8-23.26.4.0.0.jar", //
                        "opentest4j-1.3.0.jar", //
                        "postgresql-42.7.13.jar", //
                        "xercesImpl-2.12.2.jar");
        Set<String> antArtefacts = task.parseAntArtefacts();
        assertEquals(expectedAntArtefacts, antArtefacts);
    }

    @Test
    void testUnquote() {
        assertEquals("x", unquote("\"x"));
        assertEquals("x", unquote("x\""));
        assertEquals("x", unquote("\"x\""));
        assertEquals("", unquote("\"\""));
    }

    @Test
    void testUnquoteNoAction() {
        assertEquals("x", unquote("x"));
        assertEquals("'x'", unquote("'x'"));
        assertEquals(null, unquote(null));
    }

    @Test
    void testCalculateUnknownGradleArtefact() {
        try {
            calculateGradleArtefacts("rev_unknown", "1.2.3");
        } catch (BuildException be) {
            assertEquals("Missing artefact name format(s) for 'rev_unknown'", be.getMessage());
        }
    }
    
    @ParameterizedTest
    @MethodSource("provideAntArtefacts")
    void testCheckAntArtefact(String antArtefact) throws IOException {
        checkAntArtefact(antArtefact, antArtefacts);
    }

    private static Stream<Arguments> provideAntArtefacts() throws IOException {
        return antArtefacts.stream().sorted().map(a -> Arguments.of(a));
    }

    @ParameterizedTest
    @MethodSource("provideMissingAntArtefacts")
    void testCheckAntArtefactMissingVersion(String missingAntArtefact) throws IOException {
        try {
            checkAntArtefact(missingAntArtefact, antArtefacts);
        } catch (BuildException be) {
            assertEquals(String.format("Gradle artefact '%s' is missing from build.xml. " + //
                            "Please synchronize extlibs and build.xml with libs.versions.toml.", //
                            missingAntArtefact), //
                            be.getMessage());
        }
    }

    private static Stream<Arguments> provideMissingAntArtefacts() throws IOException {
        return antArtefacts.stream().sorted().map(a -> Arguments.of(a.substring(0, a.length() - 4) + ".999.jar"));
    }

    @ParameterizedTest
    @MethodSource("provideGradleArtefacts")
    void testCalculateGradleArtefact(String revisionName, String revision, List<String> expectedGradleArtefacts) {
        assertEquals(expectedGradleArtefacts, calculateGradleArtefacts(revisionName, revision));
    }

    private static Stream<Arguments> provideGradleArtefacts() {
        return Stream.of( //
                        Arguments.of("rev_ant", "1.10.15.Test", List.of("ant-1.10.15.Test.jar")), //
                        Arguments.of("rev_antlr", "5.4.3.Test", //
                                        List.of("antlr-complete-5.4.3.Test.jar", "antlr-runtime-5.4.3.Test.jar")), //
                        Arguments.of("rev_asm", "9.8.7.Test",
                                        List.of("asm-9.8.7.Test.jar", //
                                                        "asm-commons-9.8.7.Test.jar", //
                                                        "asm-util-9.8.7.Test.jar")), //
                        Arguments.of("rev_bouncycastle", "8.7.6.Test", //
                                        List.of("bcpkix-jdk18on-8.7.6.Test.jar", //
                                                        "bcprov-jdk18on-8.7.6.Test.jar")), //
                        Arguments.of("rev_commons_compress", "78.1.Test", List.of("commons-compress-78.1.Test.jar")), //
                        Arguments.of("rev_commons_io", "1.2.3.4.Test", List.of("commons-io-1.2.3.4.Test.jar")), //
                        Arguments.of("rev_guava", "33.3.3-jre.Test", //
                                        List.of("guava-33.3.3-jre.Test.jar", //
                                                        "failureaccess-1.0.3.jar")), //
                        Arguments.of("rev_icu4j", "78.7.Test", List.of("icu4j-78.7.Test.jar")), //
                        Arguments.of("rev_informix", "15.3.2.1.Test", List.of("jdbc-15.3.2.1.Test.jar")), //
                        Arguments.of("rev_jakarta_servlet_api", "6.1.0.Test",
                                        List.of("jakarta.servlet-api-6.1.0.Test.jar")), //
                        Arguments.of("rev_java_sizeof", "0.1.2.Test", List.of("java-sizeof-0.1.2.Test.jar")), //
                        Arguments.of("rev_jffi", "1.3.15.Test", //
                                        List.of("jffi-1.3.15.Test.jar", //
                                                        "jffi-1.3.15.Test-native.jar")), //
                        Arguments.of("rev_jline", "3.30.4.Test", List.of("jline-3.30.4.Test.jar")), //
                        Arguments.of("rev_jnr_constants", "0.10.4.Test", List.of("jnr-constants-0.10.4.Test.jar")), //
                        Arguments.of("rev_jnr_ffi", "2.2.19.Test", List.of("jnr-ffi-2.2.19.Test.jar")), //
                        Arguments.of("rev_jnr_netdb", "1.2.3.Test", List.of("jnr-netdb-1.2.3.Test.jar")), //
                        Arguments.of("rev_jnr_posix", "3.1.22.Test", List.of("jnr-posix-3.1.22.Test.jar")), //
                        Arguments.of("rev_junit", "6.1.3.Test", //
                                        List.of("junit-jupiter-6.1.3.Test.jar", //
                                                        "junit-jupiter-api-6.1.3.Test.jar", //
                                                        "junit-jupiter-engine-6.1.3.Test.jar", //
                                                        "junit-jupiter-params-6.1.3.Test.jar", //
                                                        "junit-platform-commons-6.1.3.Test.jar", //
                                                        "junit-platform-engine-6.1.3.Test.jar", //
                                                        "junit-platform-launcher-6.1.3.Test.jar", //
                                                        "opentest4j-1.3.0.jar")), //
                        Arguments.of("rev_netty", "5.4.3.Final.Test", //
                                        List.of("netty-buffer-5.4.3.Final.Test.jar", //
                                                        "netty-codec-base-5.4.3.Final.Test.jar", //
                                                        "netty-common-5.4.3.Final.Test.jar", //
                                                        "netty-handler-5.4.3.Final.Test.jar", //
                                                        "netty-resolver-5.4.3.Final.Test.jar", //
                                                        "netty-transport-5.4.3.Final.Test.jar", //
                                        "netty-transport-native-unix-common-5.4.3.Final.Test.jar")), //
                        Arguments.of("rev_oracle", "23.26.1.2.3.Test", List.of("ojdbc8-23.26.1.2.3.Test.jar")) //
        );
    }

    @Test
    void testCheckAntArtefact() {
        Set<String> antArtefacts = new HashSet<>();
        antArtefacts.add("junit-jupiter-6.1.3.Test.jar");
        antArtefacts.add("additional.Test.jar");
        antArtefacts.add("asm-9.8.7.Test.jar");

        checkAntArtefact("junit-jupiter-6.1.3.Test.jar", antArtefacts);
        checkAntArtefact("asm-9.8.7.Test.jar", antArtefacts);
        try {
            checkAntArtefact("icu4j-78.1.Test.jar", antArtefacts);
        } catch (BuildException be) {
            assertEquals("Gradle artefact 'icu4j-78.1.Test.jar' is missing from build.xml. Please synchronize extlibs and build.xml with libs.versions.toml.",
                            be.getMessage());
        }
    }

    private void setLocationToBuildXml() throws URISyntaxException {
        // in test mode, we need to set the location to the build.xml file
        URL actualURL = VersionMatchingAntTask.class.getResource("VersionMatchingAntTask.class");
        assertNotNull(actualURL);
        Path actualPath = Paths.get(actualURL.toURI());
        while (actualPath != null && !actualPath.getFileName().toString().equals("jython")) {
            actualPath = actualPath.getParent();
        }
        Path buildXml = actualPath.resolve("build.xml");
        assertTrue(exists(buildXml));
        task.setLocation(new Location(buildXml.toString()));
    }

}
