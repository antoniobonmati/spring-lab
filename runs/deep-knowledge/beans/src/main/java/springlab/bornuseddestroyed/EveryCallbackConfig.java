package springlab.bornuseddestroyed;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EveryCallbackConfig {

    @Bean(initMethod = "initMethod", destroyMethod = "destroyMethod")
    EveryCallback everyCallback(Calls calls) {
        return new EveryCallback(calls);
    }
}
