package springlab.bornuseddestroyed;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import springlab.Recording;

/** The order of every callback one bean can ask for. */
record EveryCallbackRun(List<String> starting, List<String> stopping, String code, String config) {

    static EveryCallbackRun run() throws Exception {
        var app = new AnnotationConfigApplicationContext();
        app.register(Calls.class, EveryCallbackConfig.class);
        app.refresh();
        Calls calls = app.getBean(Calls.class);
        List<String> starting = calls.names();
        app.close();
        List<String> stopping = calls.names().subList(starting.size(), calls.names().size());

        assertThat(starting).containsExactly(
                "constructor", "setBeanName()", "@PostConstruct", "afterPropertiesSet()", "initMethod");
        assertThat(stopping).containsExactly("@PreDestroy", "destroy()", "destroyMethod");

        return new EveryCallbackRun(starting, stopping,
                Recording.source(EveryCallback.class), Recording.source(EveryCallbackConfig.class));
    }
}
