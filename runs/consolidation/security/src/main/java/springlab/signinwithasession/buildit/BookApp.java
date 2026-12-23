package springlab.signinwithasession.buildit;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;
import springlab.signinwithasession.SessionRules;

@SpringBootConfiguration
@EnableAutoConfiguration
@Import({SessionRules.class, VisitsController.class})
public class BookApp {}
