package springlab.groupsettingsinarecord.plain;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("shop")
public record ShopSettings(String name, int maxBooks) {}
