package dev.gclab.support;

/**
 * Used by runner tests to confirm a hung child is destroyed when the timeout expires.
 */
public final class SleepMain {
    private SleepMain() {
    }

    public static void main(String[] args) throws InterruptedException {
        long millis = args.length == 0 ? 60_000L : Long.parseLong(args[0]);
        Thread.sleep(millis);
        ExperimentResult result = new ExperimentResult();
        result.setExperimentId("sleep");
        result.setStatus(ExperimentStatus.PASS);
        System.out.println(ForkedJvmRunner.JSON_PREFIX + Jsons.write(result).replace("\n", ""));
    }
}
