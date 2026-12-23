package springlab.bornuseddestroyed;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;

public class EveryCallback implements BeanNameAware, InitializingBean, DisposableBean {

    private final Calls calls;

    EveryCallback(Calls calls) {
        this.calls = calls;
        calls.add("constructor");
    }

    @Override
    public void setBeanName(String name) {
        calls.add("setBeanName()");
    }

    @PostConstruct
    void postConstruct() {
        calls.add("@PostConstruct");
    }

    @Override
    public void afterPropertiesSet() {
        calls.add("afterPropertiesSet()");
    }

    void initMethod() {
        calls.add("initMethod");
    }

    @PreDestroy
    void preDestroy() {
        calls.add("@PreDestroy");
    }

    @Override
    public void destroy() {
        calls.add("destroy()");
    }

    void destroyMethod() {
        calls.add("destroyMethod");
    }
}
