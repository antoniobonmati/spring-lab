package springlab.oneprofileforeachplace;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("shop")
public record ShopSettings(String name, String payments) {}
