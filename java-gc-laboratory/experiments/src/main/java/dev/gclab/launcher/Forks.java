package dev.gclab.launcher;

import dev.gclab.support.ForkedJvmRequest;
import dev.gclab.support.ForkedJvmResult;
import dev.gclab.support.ForkedJvmRunner;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

public final class Forks {
    private Forks() {
    }

    public static ForkedJvmResult run(Path outputDirectory, Duration timeout, List<String> jvmArguments, String... applicationArguments)
            throws Exception {
        ForkedJvmRequest request = new ForkedJvmRequest()
                .classpath(System.getProperty("java.class.path"))
                .mainClass(ExperimentMain.class.getName())
                .outputDirectory(outputDirectory)
                .timeout(timeout)
                .gcLog(true);
        jvmArguments.forEach(request::jvmArgument);
        for (String argument : applicationArguments) {
            request.applicationArgument(argument);
        }
        return new ForkedJvmRunner().run(request);
    }
}
