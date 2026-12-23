package springlab.readytorun.isithealthy.buildit;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/** Its name in health checks is "uploads": the class name without "HealthIndicator". */
@Component
public class UploadsHealthIndicator implements HealthIndicator {

    private final Path folder;

    UploadsHealthIndicator(@Value("${uploads.folder}") Path folder) {
        this.folder = folder;
    }

    @Override
    public Health health() {
        return Files.isWritable(folder)
                ? Health.up().build()
                : Health.down().build();
    }
}
