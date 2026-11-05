package dev.hrutishaa.tokenspend.pricing;

import dev.hrutishaa.tokenspend.config.GuardianProperties;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ModelPriceCatalog {

    private final GuardianProperties properties;

    public ModelPriceCatalog(GuardianProperties properties) {
        this.properties = properties;
    }

    public ResolvedPrice resolve(String model) {
        Map<String, GuardianProperties.ModelPrice> models = properties.getPricing().getModels();
        GuardianProperties.ModelPrice exact = models.get(model);
        if (exact != null) {
            return new ResolvedPrice(exact, false);
        }
        for (Map.Entry<String, GuardianProperties.ModelPrice> entry : models.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(model)) {
                return new ResolvedPrice(entry.getValue(), false);
            }
        }
        return new ResolvedPrice(properties.getPricing().getDefaultModel(), true);
    }
}
