package dev.hrutishaa.tokenspend.config;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "guardian")
public class GuardianProperties {

    private final Security security = new Security();
    private final Alerts alerts = new Alerts();
    private final Rules rules = new Rules();
    private final Pricing pricing = new Pricing();
    private final Digest digest = new Digest();

    public Security getSecurity() {
        return security;
    }

    public Alerts getAlerts() {
        return alerts;
    }

    public Rules getRules() {
        return rules;
    }

    public Pricing getPricing() {
        return pricing;
    }

    public Digest getDigest() {
        return digest;
    }

    public static class Security {
        private String ingestApiKey = "";

        public String getIngestApiKey() {
            return ingestApiKey;
        }

        public void setIngestApiKey(String ingestApiKey) {
            this.ingestApiKey = ingestApiKey;
        }
    }

    public static class Alerts {
        private String webhookUrl = "";
        private String emailTo = "";
        private String emailFrom = "";

        public String getWebhookUrl() {
            return webhookUrl;
        }

        public void setWebhookUrl(String webhookUrl) {
            this.webhookUrl = webhookUrl;
        }

        public String getEmailTo() {
            return emailTo;
        }

        public void setEmailTo(String emailTo) {
            this.emailTo = emailTo;
        }

        public String getEmailFrom() {
            return emailFrom;
        }

        public void setEmailFrom(String emailFrom) {
            this.emailFrom = emailFrom;
        }
    }

    public static class Rules {
        private final HugeSystemPrompt hugeSystemPrompt = new HugeSystemPrompt();
        private final NearDuplicate nearDuplicate = new NearDuplicate();
        private final LowCacheReuse lowCacheReuse = new LowCacheReuse();

        public HugeSystemPrompt getHugeSystemPrompt() {
            return hugeSystemPrompt;
        }

        public NearDuplicate getNearDuplicate() {
            return nearDuplicate;
        }

        public LowCacheReuse getLowCacheReuse() {
            return lowCacheReuse;
        }
    }

    public static class HugeSystemPrompt {
        private boolean enabled = true;
        private int maxSystemPromptTokens = 2000;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getMaxSystemPromptTokens() {
            return maxSystemPromptTokens;
        }

        public void setMaxSystemPromptTokens(int maxSystemPromptTokens) {
            this.maxSystemPromptTokens = maxSystemPromptTokens;
        }
    }

    public static class NearDuplicate {
        private boolean enabled = true;
        private Duration window = Duration.ofHours(24);
        private int maxHammingDistance = 3;
        private int minOccurrences = 2;
        private int scanLimit = 200;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public Duration getWindow() {
            return window;
        }

        public void setWindow(Duration window) {
            this.window = window;
        }

        public int getMaxHammingDistance() {
            return maxHammingDistance;
        }

        public void setMaxHammingDistance(int maxHammingDistance) {
            this.maxHammingDistance = maxHammingDistance;
        }

        public int getMinOccurrences() {
            return minOccurrences;
        }

        public void setMinOccurrences(int minOccurrences) {
            this.minOccurrences = minOccurrences;
        }

        public int getScanLimit() {
            return scanLimit;
        }

        public void setScanLimit(int scanLimit) {
            this.scanLimit = scanLimit;
        }
    }

    public static class LowCacheReuse {
        private boolean enabled = true;
        private int minPromptTokens = 1024;
        private double minCacheRatio = 0.5;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getMinPromptTokens() {
            return minPromptTokens;
        }

        public void setMinPromptTokens(int minPromptTokens) {
            this.minPromptTokens = minPromptTokens;
        }

        public double getMinCacheRatio() {
            return minCacheRatio;
        }

        public void setMinCacheRatio(double minCacheRatio) {
            this.minCacheRatio = minCacheRatio;
        }
    }

    public static class Pricing {
        private final ModelPrice defaultModel = new ModelPrice();
        private Map<String, ModelPrice> models = new LinkedHashMap<>();

        public ModelPrice getDefaultModel() {
            return defaultModel;
        }

        public Map<String, ModelPrice> getModels() {
            return models;
        }

        public void setModels(Map<String, ModelPrice> models) {
            this.models = models;
        }
    }

    public static class ModelPrice {
        private BigDecimal inputPerMillion = new BigDecimal("1.00");
        private BigDecimal outputPerMillion = new BigDecimal("3.00");
        private BigDecimal cachedInputPerMillion = new BigDecimal("0.50");

        public BigDecimal getInputPerMillion() {
            return inputPerMillion;
        }

        public void setInputPerMillion(BigDecimal inputPerMillion) {
            this.inputPerMillion = inputPerMillion;
        }

        public BigDecimal getOutputPerMillion() {
            return outputPerMillion;
        }

        public void setOutputPerMillion(BigDecimal outputPerMillion) {
            this.outputPerMillion = outputPerMillion;
        }

        public BigDecimal getCachedInputPerMillion() {
            return cachedInputPerMillion;
        }

        public void setCachedInputPerMillion(BigDecimal cachedInputPerMillion) {
            this.cachedInputPerMillion = cachedInputPerMillion;
        }
    }

    public static class Digest {
        private boolean schedulerEnabled = true;
        private String zone = "UTC";
        private String dailyCron = "0 15 0 * * *";
        private String weeklyCron = "0 30 0 * * MON";

        public boolean isSchedulerEnabled() {
            return schedulerEnabled;
        }

        public void setSchedulerEnabled(boolean schedulerEnabled) {
            this.schedulerEnabled = schedulerEnabled;
        }

        public String getZone() {
            return zone;
        }

        public void setZone(String zone) {
            this.zone = zone;
        }

        public String getDailyCron() {
            return dailyCron;
        }

        public void setDailyCron(String dailyCron) {
            this.dailyCron = dailyCron;
        }

        public String getWeeklyCron() {
            return weeklyCron;
        }

        public void setWeeklyCron(String weeklyCron) {
            this.weeklyCron = weeklyCron;
        }
    }
}
