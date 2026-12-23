package springlab.whichsettingwins;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class GreetingLog implements CommandLineRunner {

    private final String greeting;

    GreetingLog(@Value("${greeting}") String greeting) {
        this.greeting = greeting;
    }

    @Override
    public void run(String... args) {
        System.out.println("greeting = " + greeting);
    }
}
