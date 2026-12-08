package org.python.util.verification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.stream.Stream;

import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.Project;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VerifyBytecodeTaskTest {

    private File jythonJar;

    @BeforeEach
    void setUp() {
        assertThatNoException().isThrownBy(() -> {
            try (Stream<Path> jarPaths = Files.find(Paths.get("build2", "libs"), 1, (p, _unused) -> isBinaryJar(p),
                            FileVisitOption.FOLLOW_LINKS)) {
                Optional<Path> pathCandidate = jarPaths.findFirst();
                assertThat(pathCandidate).isPresent();
                Path jarPath = pathCandidate.get();
                assertThat(jarPath).exists();
                jythonJar = jarPath.toFile();
            }
        });
    }

    @Test
    void testExpectedPackage() throws BuildException {
        VerifyBytecodeTask task = new VerifyBytecodeTask();
        task.setProject(new Project());
        task.setJarFile(jythonJar);
        task.setCallerClass("org.python.modules.bz2.bz2");
        // for testing here, we switch expected and forbidden (compared to ant full-build)
        task.setExpectedPackage("org.apache.commons.compress");
        task.setForbiddenPackage("org.python.commons.compress");

        assertThatNoException().isThrownBy(task::execute);
    }

    @Test
    void testMissingExpectedPackage() throws BuildException {
        VerifyBytecodeTask task = new VerifyBytecodeTask();
        task.setProject(new Project());
        task.setJarFile(jythonJar);
        task.setCallerClass("org.python.core.PySystemState");
        task.setExpectedPackage("not.existing.package");

        assertThatThrownBy(task::execute).isInstanceOf(BuildException.class)
                        .hasMessageContaining("does not statically reference expected package");
    }

    @Test
    void testForbiddenPackage() throws BuildException {
        VerifyBytecodeTask task = new VerifyBytecodeTask();
        task.setProject(new Project());
        task.setJarFile(jythonJar);
        task.setCallerClass("org.python.modules.bz2.bz2");
        // this would be the real life case in ant full-build - but we expect an exception here
        task.setExpectedPackage("org.python.commons.compress");
        task.setForbiddenPackage("org.apache.commons.compress");

        assertThatThrownBy(task::execute).isInstanceOf(BuildException.class)
                        .hasMessageContaining("still statically references forbidden package");
    }

    private static boolean isBinaryJar(Path path) {
        String fileName = path.getFileName().toString();
        return fileName.endsWith(".jar") && !fileName.endsWith("-sources.jar") && !fileName.endsWith("-javadoc.jar");
    }

}
