package springlab.groupsettingsinarecord.buildit;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("library")
public record LibrarySettings(
        @NotBlank String name,
        @DefaultValue("14") @Min(1) int days) {}
