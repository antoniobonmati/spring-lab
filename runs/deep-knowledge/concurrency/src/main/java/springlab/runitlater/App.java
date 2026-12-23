package springlab.runitlater;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootConfiguration
@EnableAutoConfiguration
@EnableAsync // without it, @Async does nothing
public class App {}
