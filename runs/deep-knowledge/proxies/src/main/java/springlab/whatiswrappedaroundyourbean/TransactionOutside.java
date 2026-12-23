package springlab.whatiswrappedaroundyourbean;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableCaching(order = 20)
@EnableTransactionManagement(order = 10)
public class TransactionOutside {}
