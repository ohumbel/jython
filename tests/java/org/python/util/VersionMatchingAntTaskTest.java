package org.python.util;

import static java.nio.file.Files.exists;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.python.util.VersionMatchingAntTask.calculateGradleArtefacts;
import static org.python.util.VersionMatchingAntTask.checkAntArtefact;
import static org.python.util.VersionMatchingAntTask.unquote;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VersionMatchingAntTaskTest {

    private VersionMatchingAntTask task;

    @BeforeEach
    void setUp() throws Exception {
        task = new VersionMatchingAntTask();
        setLocationToBuildXml();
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
        assertEquals(20, gradleArtefacts.size());
    }

    @Test
    void testParseAntArtefacts() throws IOException {
        Set<String> antArtefacts = task.parseAntArtefacts();
        assertNotNull(antArtefacts);
        assertEquals(39, antArtefacts.size());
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

    @Test
    void testCalculateGradleArtefact() {
        assertEquals(List.of("ant-1.10.15.jar"), calculateGradleArtefacts("rev_ant", "1.10.15"));
        assertEquals(List.of("antlr-complete-5.4.3.jar"), calculateGradleArtefacts("rev_antlr", "5.4.3"));
        assertEquals(List.of("asm-9.8.7.jar"), calculateGradleArtefacts("rev_asm", "9.8.7"));
        assertEquals(List.of("bcpkix-jdk18on-8.7.6.jar"), calculateGradleArtefacts("rev_bouncycastle", "8.7.6"));
        assertEquals(List.of("commons-compress-78.1.jar"), calculateGradleArtefacts("rev_commons_compress", "78.1"));
        assertEquals(List.of("commons-io-1.2.3.4.jar"), calculateGradleArtefacts("rev_commons_io", "1.2.3.4"));
        assertEquals(List.of("guava-33.3.3-jre.jar"), calculateGradleArtefacts("rev_guava", "33.3.3-jre"));
        assertEquals(List.of("icu4j-78.7.jar"), calculateGradleArtefacts("rev_icu4j", "78.7"));
        assertEquals(List.of("jdbc-15.3.2.1.jar"), calculateGradleArtefacts("rev_informix", "15.3.2.1"));
        assertEquals(List.of("jakarta.servlet-api-6.1.0.jar"),
                        calculateGradleArtefacts("rev_jakarta_servlet_api", "6.1.0"));
        assertEquals(List.of("java-sizeof-0.1.2.jar"), calculateGradleArtefacts("rev_java_sizeof", "0.1.2"));
        assertEquals(List.of("jffi-1.3.15.jar"), calculateGradleArtefacts("rev_jffi", "1.3.15"));
        assertEquals(List.of("jline-3.30.4.jar"), calculateGradleArtefacts("rev_jline", "3.30.4"));
        assertEquals(List.of("jnr-constants-0.10.4.jar"), calculateGradleArtefacts("rev_jnr_constants", "0.10.4"));
        assertEquals(List.of("jnr-ffi-2.2.19.jar"), calculateGradleArtefacts("rev_jnr_ffi", "2.2.19"));
        assertEquals(List.of("jnr-netdb-1.2.3.jar"), calculateGradleArtefacts("rev_jnr_netdb", "1.2.3"));
        assertEquals(List.of("jnr-posix-3.1.22.jar"), calculateGradleArtefacts("rev_jnr_posix", "3.1.22"));
        assertEquals(List.of("junit-jupiter-6.1.3.jar"), calculateGradleArtefacts("rev_junit", "6.1.3"));
        assertEquals(List.of("netty-buffer-5.4.3.Final.jar"), calculateGradleArtefacts("rev_netty", "5.4.3.Final"));
        assertEquals(List.of("ojdbc8-23.26.1.2.3.jar"), calculateGradleArtefacts("rev_oracle", "23.26.1.2.3"));
    }

    @Test
    void testCheckAntArtefact() {
        Set<String> antArtefacts = new HashSet<>();
        antArtefacts.add("junit-jupiter-6.1.3.jar");
        antArtefacts.add("additiona.jar");
        antArtefacts.add("asm-9.8.7.jar");

        checkAntArtefact("junit-jupiter-6.1.3.jar", antArtefacts);
        checkAntArtefact("asm-9.8.7.jar", antArtefacts);
        try {
            checkAntArtefact("icu4j-78.1.jar", antArtefacts);
        } catch (BuildException be) {
            assertEquals("Gradle artefact 'icu4j-78.1.jar' is missing from build.xml. Please synchronize extlibs and build.xml with libs.versions.toml.",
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
