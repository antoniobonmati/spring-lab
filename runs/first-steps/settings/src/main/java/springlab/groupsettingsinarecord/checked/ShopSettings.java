package springlab.groupsettingsinarecord.checked;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("shop")
public record ShopSettings(
        @NotBlank String name,
        @Min(1) int maxBooks) {}
