package springlab.whatiswrappedaroundyourbean;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(1)
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    @Around("execution(* springlab.whatiswrappedaroundyourbean.PriceService.price(..))")
    Object around(ProceedingJoinPoint call) throws Throwable {
        log.info("aspect: before");
        try {
            return call.proceed();
        } finally {
            log.info("aspect: after");
        }
    }
}
