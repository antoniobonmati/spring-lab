package springlab.whatiswrappedaroundyourbean;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableCaching(order = 10)
@EnableTransactionManagement(order = 20)
public class CacheOutside {}
