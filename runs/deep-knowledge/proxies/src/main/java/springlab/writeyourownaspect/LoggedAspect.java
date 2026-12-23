package springlab.writeyourownaspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class LoggedAspect {

    private static final Logger log = LoggerFactory.getLogger("aspect");

    @Around("@annotation(springlab.writeyourownaspect.Logged) || @within(springlab.writeyourownaspect.Logged)")
    Object around(ProceedingJoinPoint call) throws Throwable {
        log.info("logged {}()", call.getSignature().getName());
        return call.proceed();
    }
}
