package springlab.controllerservicerepository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import springlab.Recording;
import springlab.Web;
import springlab.controllerservicerepository.buildit.MembersApplication;

/** The same three classes, with @Service, with @Component and with nothing on the middle one. */
class ControllerServiceRepositoryTest {

    /** "problem" is why the application did not start, and empty when it did. */
    record Run(String above, boolean started, String problem, int status, String body) {}

    private static final String SENT = "{\"title\":\"  Dune  \"}";
    private static final String DUNE = "{\"title\":\"Dune\",\"id\":1}";

    @Test
    void recordsWhatTheMiddleClassNeeds() throws Exception {
        Run service = run("@Service", springlab.controllerservicerepository.service.LibraryApplication.class);
        Run component = run("@Component", springlab.controllerservicerepository.component.LibraryApplication.class);
        Run plain = run("nothing", springlab.controllerservicerepository.plain.LibraryApplication.class);

        assertThat(service).isEqualTo(new Run("@Service", true, "", 200, DUNE));
        assertThat(component).isEqualTo(new Run("@Component", true, "", 200, DUNE));
        assertThat(plain.started()).isFalse();
        assertThat(plain.problem()).isEqualTo("No qualifying bean of type 'BookService' available");

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("sent", SENT);
        recording.put("runs", List.of(service, component, plain));
        recording.put("controller", Recording.source(springlab.controllerservicerepository.service.BookController.class));
        recording.put("service", Recording.source(springlab.controllerservicerepository.service.BookService.class));
        recording.put("component", Recording.source(springlab.controllerservicerepository.component.BookService.class));
        recording.put("plain", Recording.source(springlab.controllerservicerepository.plain.BookService.class));
        recording.put("repository", Recording.source(springlab.controllerservicerepository.service.BookRepository.class));
        recording.put("solutionService", Recording.source(springlab.controllerservicerepository.buildit.MemberService.class));
        recording.put("solutionController", Recording.source(springlab.controllerservicerepository.buildit.MemberController.class));
        Recording.save("controller-service-repository", recording);
    }

    /** "Nothing more": @Service is a @Component, and Spring makes a plain object of either. */
    @Test
    void springTreatsAServiceAsAComponent() {
        assertThat(Service.class.isAnnotationPresent(Component.class)).isTrue();
        try (var app = Web.start(springlab.controllerservicerepository.service.LibraryApplication.class)) {
            var type = springlab.controllerservicerepository.service.BookService.class;
            assertThat(app.getBean(type).getClass()).isSameAs(type);
        }
        try (var app = Web.start(springlab.controllerservicerepository.component.LibraryApplication.class)) {
            var type = springlab.controllerservicerepository.component.BookService.class;
            assertThat(app.getBean(type).getClass()).isSameAs(type);
        }
    }

    /** "In depth": the repository is a bean although nothing is written above it. */
    @Test
    void theRepositoryNeedsNoAnnotation() {
        var type = springlab.controllerservicerepository.service.BookRepository.class;
        assertThat(type.isAnnotationPresent(Repository.class)).isFalse();
        try (var app = Web.start(springlab.controllerservicerepository.service.LibraryApplication.class)) {
            assertThat(app.getBeanNamesForType(type)).hasSize(1);
        }
    }

    /** "Now build it": members work through a service, which strips the name. */
    @Test
    void theSolutionGoesThroughAService() throws Exception {
        try (var app = Web.start(MembersApplication.class)) {
            String ana = "{\"name\":\"Ana\",\"id\":1}";
            assertThat(Web.post(app, "/members", "application/json", "{\"name\":\" Ana \"}").body())
                    .isEqualTo(ana);
            assertThat(Web.get(app, "/members")).isEqualTo("[" + ana + "]");
        }
    }

    private static Run run(String above, Class<?> application) throws Exception {
        ConfigurableApplicationContext app = null;
        Throwable failure = null;
        try {
            app = Web.start(application);
        } catch (RuntimeException thrown) {
            failure = thrown;
        }
        if (app == null) {
            String problem = NestedExceptionUtils.getMostSpecificCause(failure)
                    .getMessage()
                    .replace(application.getPackageName() + ".", "")
                    .split(":")[0];
            return new Run(above, false, problem, 0, "");
        }
        try (var running = app) {
            var response = Web.post(running, "/books", "application/json", SENT);
            return new Run(above, true, "", response.statusCode(), response.body());
        }
    }
}
