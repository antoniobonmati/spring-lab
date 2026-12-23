package springlab.whatmaycallwhat.helper;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/** This variant's classes, and the service and the data that both variants share. */
@SpringBootApplication(scanBasePackages = {
    "springlab.whatmaycallwhat.helper",
    "springlab.whatmaycallwhat.service",
    "springlab.whatmaycallwhat.data"
})
public class ShopApp {}
