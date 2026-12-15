package dev.gclab.launcher;

import dev.gclab.support.ExperimentResult;
import dev.gclab.support.ForkedJvmRunner;
import dev.gclab.support.Jsons;

public final class ResultEmitter {
    private ResultEmitter() {
    }

    public static void emit(ExperimentResult result) {
        String json = Jsons.write(result).replace("\n", "");
        System.out.println(ForkedJvmRunner.JSON_PREFIX + json);
    }

    public static void emitOutOfMemory() {
        System.out.println(ForkedJvmRunner.JSON_PREFIX
                + "{\"status\":\"PASS\",\"metrics\":{\"oom\":true},\"notes\":[\"OutOfMemoryError\"],\"unavailableMetrics\":[]}");
    }
}
