package dev.gclab.support;

public final class ProbeMain {
    private ProbeMain() {
    }

    public static void main(String[] args) {
        ExperimentResult result = new ExperimentResult();
        result.setTaskId("00");
        result.setExperimentId("probe");
        result.setStatus(ExperimentStatus.PASS);
        result.metric("answer", 42);
        System.out.println(ForkedJvmRunner.JSON_PREFIX + Jsons.write(result).replace("\n", " "));
    }
}
