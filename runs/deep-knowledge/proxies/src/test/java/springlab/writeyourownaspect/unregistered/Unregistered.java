package springlab.writeyourownaspect.unregistered;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

/** A package for component scanning: a component, and an aspect that is not one. */
public class Unregistered {

    @Component
    public static class Service {
        public void place() {}
    }

    @Aspect
    public static class Silent {
        @Before("execution(* springlab.writeyourownaspect.unregistered.Unregistered.Service.place())")
        void before() {}
    }
}
