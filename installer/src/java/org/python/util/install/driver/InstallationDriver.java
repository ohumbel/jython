package org.python.util.install.driver;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.python.util.install.ConsoleInstaller;
import org.python.util.install.Installation;
import org.python.util.install.InstallerCommandLine;
import org.python.util.install.JavaHomeHandler;

public class InstallationDriver {
    private final List<SilentAutotest> silentTests;
    private final List<ConsoleAutotest> consoleTests;
    private final InstallerCommandLine commandLine;

    /**
     * construct the driver
     * 
     * @param commandLine the console arguments
     * 
     * @throws IOException
     * @throws DriverException
     */
    public InstallationDriver(InstallerCommandLine commandLine) throws DriverException {
        this.commandLine = commandLine;
        try {
            silentTests = buildSilentTests();
            consoleTests = buildConsoleTests();
        } catch (IOException ioe) {
            throw new DriverException(ioe);
        }
    }

    /**
     * execute all the automatic tests
     * 
     * @throws DriverException
     */
    public void drive() throws DriverException {
        try {
            // silent tests
            for (SilentAutotest silentTest : silentTests) {
                driveSilentTest(silentTest);
            }
            // console tests
            for (ConsoleAutotest consoleTest: consoleTests) {
                driveConsoleTest(consoleTest);
            }
        } catch (IOException ioe) {
            throw new DriverException(ioe);
        }
    }

    /**
     * execute a single console test
     * 
     * @param consoleTest
     * @throws DriverException
     * @throws IOException
     * @throws IOException
     */
    private void driveConsoleTest(ConsoleAutotest consoleTest) throws DriverException, IOException {
        Tunnel _tunnel;
        _tunnel = new Tunnel();
        // have to fork off the driver thread first
        ConsoleDriver driver = new ConsoleDriver(_tunnel, consoleTest.getAnswers());
        driver.start();
        // now do the installation
        Installation.driverMain(consoleTest.getCommandLineArgs(), consoleTest, _tunnel);
        _tunnel.close();
        validate(consoleTest);
    }

    /**
     * execute a single silent test
     * 
     * @param silentTest
     * @throws DriverException
     */
    private void driveSilentTest(SilentAutotest silentTest) throws DriverException {
        Installation.driverMain(silentTest.getCommandLineArgs(), silentTest, null); // only a thin wrapper
        validate(silentTest);
    }

    /**
     * perform validations after the test was run
     * 
     * @param autoTest
     * @throws DriverException
     */
    private void validate(Autotest autoTest) throws DriverException {
        autoTest.assertTargetDirNotEmpty();
        if (autoTest.getVerifier() != null) {
            System.out.println("verifying installation - this can take a while ...");
            autoTest.getVerifier().verify();
            System.out.println("... installation ok.\n");
        }
    }

    /**
     * @return the command line the autotest session was started with
     */
    private InstallerCommandLine getOriginalCommandLine() {
        return commandLine;
    }

    /**
     * build all the silent tests
     * 
     * @throws IOException
     * @throws DriverException
     */
    private List<SilentAutotest> buildSilentTests() throws IOException, DriverException {
        List<SilentAutotest> silentTestList = new ArrayList<>();
        InstallerCommandLine originalCommandLine = getOriginalCommandLine();
        boolean isVerbose = originalCommandLine.hasVerboseOption();

        SilentAutotest test1 = new SilentAutotest(originalCommandLine);
        String[] arguments = new String[] { "-s" };
        test1.setCommandLineArgs(arguments);
        test1.addAdditionalArguments(); // this also adds target directory
        test1.setVerifier(new NormalVerifier(isVerbose));
        silentTestList.add(test1);

        SilentAutotest test2 = new SilentAutotest(originalCommandLine);
        arguments = new String[] { "-s", "-t", "minimum" };
        test2.setCommandLineArgs(arguments);
        test2.addAdditionalArguments();
        test2.setVerifier(new NormalVerifier(isVerbose));
        silentTestList.add(test2);

        SilentAutotest test3 = new SilentAutotest(originalCommandLine);
        arguments = new String[] { "-s", "-t", "standalone" };
        test3.setCommandLineArgs(arguments);
        test3.addAdditionalArguments();
        test3.setVerifier(new StandaloneVerifier(isVerbose));
        silentTestList.add(test3);

        return silentTestList;
    }

    /**
     * build all the console tests
     * 
     * @throws IOException
     * @throws DriverException
     */
    private List<ConsoleAutotest> buildConsoleTests() throws IOException, DriverException {
        List<ConsoleAutotest> consoleTestList = new ArrayList<>();
        final String[] arguments;
        InstallerCommandLine originalCommandLine = getOriginalCommandLine();
        boolean isVerbose = originalCommandLine.hasVerboseOption();
        if (isVerbose) {
            arguments = new String[] { "-c", "-v" };
        } else {
            arguments = new String[] { "-c" };
        }
        // do NOT call addAdditionalArguments()

        ConsoleAutotest test1 = new ConsoleAutotest(originalCommandLine);
        test1.setCommandLineArgs(arguments);
        test1.addAnswer("e"); // language
        test1.addAnswer("n"); // no read of license
        test1.addAnswer("y"); // accept license
        test1.addAnswer("3"); // type: minimum
        test1.addAnswer("n"); // include: nothing
        test1.addAnswer(test1.getTargetDir().getAbsolutePath()); // target directory
        addJavaAndOSAnswers(test1);
        test1.addAnswer("y"); // confirm copying
        test1.addAnswer("n"); // no readme
        test1.setVerifier(new NormalVerifier(isVerbose));
        consoleTestList.add(test1);

        ConsoleAutotest test2 = new ConsoleAutotest(originalCommandLine);
        test2.setCommandLineArgs(arguments);
        test2.addAnswer("e"); // language
        test2.addAnswer("n"); // no read of license
        test2.addAnswer("y"); // accept license
        test2.addAnswer("3"); // type: minimum
        test2.addAnswer("y"); // include
        test2.addAnswer("mod"); // include
        test2.addAnswer("demo"); // include
        test2.addAnswer("src"); // include
        test2.addAnswer("n"); // no further includes
        test2.addAnswer("y"); // exclude
        test2.addAnswer("demo"); // exclude
        test2.addAnswer("wrongAnswer"); // wrong answer
        test2.addAnswer("n"); // no further excludes
        test2.addAnswer(test2.getTargetDir().getAbsolutePath()); // target directory
        addJavaAndOSAnswers(test2);
        test2.addAnswer("y"); // confirm copying
        test2.addAnswer("n"); // no readme
        test2.setVerifier(new NormalVerifier(isVerbose));
        consoleTestList.add(test2);

        ConsoleAutotest test3 = new ConsoleAutotest(originalCommandLine);
        test3.setCommandLineArgs(arguments);
        test3.addAnswer("e"); // language
        test3.addAnswer("n"); // no read of license
        test3.addAnswer("y"); // accept license
        test3.addAnswer("9"); // type: standalone
        test3.addAnswer(test3.getTargetDir().getAbsolutePath()); // target directory
        addJavaAndOSAnswers(test3);
        test3.addAnswer("y"); // confirm copying
        test3.addAnswer("n"); // no readme
        test3.setVerifier(new StandaloneVerifier(isVerbose));
        consoleTestList.add(test3);
        
        // test for bug 1783960
        ConsoleAutotest test4 = new ConsoleAutotest(originalCommandLine);
        test4.setCommandLineArgs(arguments);
        test4.addAnswer("e"); // language
        test4.addAnswer("n"); // no read of license
        test4.addAnswer("y"); // accept license
        test4.addAnswer("2"); // type: standard
        test4.addAnswer("n"); // no includes
        test4.addAnswer("y"); // exclude
        test4.addAnswer("n"); // no further excludes
        test4.addAnswer(test4.getTargetDir().getAbsolutePath()); // target directory
        addJavaAndOSAnswers(test4);
        test4.addAnswer("y"); // confirm copying
        test4.addAnswer("n"); // no readme
        test4.setVerifier(new NormalVerifier(isVerbose));
        consoleTestList.add(test4);

        return consoleTestList;
    }

    private void addJavaAndOSAnswers(ConsoleAutotest test) {
        JavaHomeHandler javaHomeHandler = test.getJavaHomeHandler();
        if (javaHomeHandler.isDeviation() && javaHomeHandler.isValidHome()) {
            test.addAnswer(javaHomeHandler.getHome().getAbsolutePath()); // different jre
        } else {
            test.addAnswer(ConsoleInstaller.CURRENT_JRE);
        }
        if (!Installation.isValidOs()) {
            test.addAnswer(""); // enter to proceed anyway
        }
    }
}
