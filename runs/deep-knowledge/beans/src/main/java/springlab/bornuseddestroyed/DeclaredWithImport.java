package springlab.bornuseddestroyed;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import(MailClient.class)
public class DeclaredWithImport {}
