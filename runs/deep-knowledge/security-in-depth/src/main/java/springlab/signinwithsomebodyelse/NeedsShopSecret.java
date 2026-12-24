package springlab.signinwithsomebodyelse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NeedsShopSecret {

    // With no SHOP_SECRET the application does not start. The yaml alone would take the text.
    NeedsShopSecret(@Value("${SHOP_SECRET}") String secret) {}
}
