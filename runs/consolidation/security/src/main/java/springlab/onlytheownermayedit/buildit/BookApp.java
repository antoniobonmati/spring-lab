package springlab.onlytheownermayedit.buildit;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;

@SpringBootConfiguration
@EnableAutoConfiguration
@Import({DraftSecurity.class, DraftController.class, Drafts.class})
public class BookApp {}
