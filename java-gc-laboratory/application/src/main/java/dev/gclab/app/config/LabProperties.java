package dev.gclab.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "lab")
public class LabProperties {
    private int payloadBytes = 1024;
    private long repositoryDelayNanos;
    private int contextBytes = 4096;
    private long productSeed = 42L;

    public int getPayloadBytes() {
        return payloadBytes;
    }

    public void setPayloadBytes(int payloadBytes) {
        this.payloadBytes = payloadBytes;
    }

    public long getRepositoryDelayNanos() {
        return repositoryDelayNanos;
    }

    public void setRepositoryDelayNanos(long repositoryDelayNanos) {
        this.repositoryDelayNanos = repositoryDelayNanos;
    }

    public int getContextBytes() {
        return contextBytes;
    }

    public void setContextBytes(int contextBytes) {
        this.contextBytes = contextBytes;
    }

    public long getProductSeed() {
        return productSeed;
    }

    public void setProductSeed(long productSeed) {
        this.productSeed = productSeed;
    }
}
