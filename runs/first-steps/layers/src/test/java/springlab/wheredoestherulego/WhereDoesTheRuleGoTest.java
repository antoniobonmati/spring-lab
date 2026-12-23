package springlab.wheredoestherulego;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.Web;
import tools.jackson.databind.json.JsonMapper;

/** Sends the same requests with the rule in the controller and with the rule in the service. */
class WhereDoesTheRuleGoTest {

    /** "titles" are the books of the library once the request was answered. */
    record Step(String request, String sent, int status, String body, List<String> titles) {}

    record Run(String rule, List<Step> steps) {}

    private static final String EMMA = "{\"title\":\"Emma\"}";
    private static final String LIST = "[\"Emma\",\"Dune\"]";

    @Test
    void recordsWhatEachDoorLetsIn() throws Exception {
        Run controller = run("controller", springlab.wheredoestherulego.controller.LibraryApplication.class);
        Run service = run("service", springlab.wheredoestherulego.service.LibraryApplication.class);

        Step first = new Step("POST /books", EMMA, 201, "", List.of("Emma"));
        Step again = new Step("POST /books", EMMA, 409, "", List.of("Emma"));
        assertThat(controller.steps().subList(0, 2)).containsExactly(first, again);
        assertThat(service.steps().subList(0, 2)).containsExactly(first, again);
        assertThat(controller.steps().get(2))
                .isEqualTo(new Step("POST /imports", LIST, 200, "{\"added\":2}", List.of("Emma", "Emma", "Dune")));
        assertThat(service.steps().get(2))
                .isEqualTo(new Step("POST /imports", LIST, 200, "{\"added\":1}", List.of("Emma", "Dune")));

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", List.of(controller, service));
        recording.put("ruleInController", Recording.source(springlab.wheredoestherulego.controller.BookController.class));
        recording.put("plainImport", Recording.source(springlab.wheredoestherulego.controller.ImportController.class));
        recording.put("service", Recording.source(springlab.wheredoestherulego.service.BookService.class));
        recording.put("askingController", Recording.source(springlab.wheredoestherulego.service.BookController.class));
        recording.put("askingImport", Recording.source(springlab.wheredoestherulego.service.ImportController.class));
        recording.put("repository", Recording.source(springlab.wheredoestherulego.service.BookRepository.class));
        recording.put("solutionService", Recording.source(springlab.wheredoestherulego.buildit.BookService.class));
        recording.put("solutionRepository", Recording.source(springlab.wheredoestherulego.buildit.BookRepository.class));
        Recording.save("where-does-the-rule-go", recording);
    }

    /** "In depth": to the rule as written, "emma" is another title. */
    @Test
    void capitalsAreAnotherTitle() throws Exception {
        try (var app = Web.start(springlab.wheredoestherulego.service.LibraryApplication.class)) {
            assertThat(post(app, "/books", EMMA).status()).isEqualTo(201);
            assertThat(post(app, "/books", "{\"title\":\"emma\"}").status()).isEqualTo(201);
        }
    }

    /** "Now build it": capitals no longer get a title in twice, through either door. */
    @Test
    void theSolutionRefusesCapitalsToo() throws Exception {
        try (var app = Web.start(springlab.wheredoestherulego.buildit.LibraryApplication.class)) {
            assertThat(post(app, "/books", EMMA).status()).isEqualTo(201);
            assertThat(post(app, "/books", "{\"title\":\"emma\"}").status()).isEqualTo(409);

            Step imported = post(app, "/imports", "[\"EMMA\"]");
            assertThat(imported.body()).isEqualTo("{\"added\":0}");
            assertThat(imported.titles()).containsExactly("Emma");
        }
    }

    private static Run run(String rule, Class<?> application) throws Exception {
        try (var app = Web.start(application)) {
            List<Step> steps = new ArrayList<>();
            steps.add(post(app, "/books", EMMA));
            steps.add(post(app, "/books", EMMA));
            steps.add(post(app, "/imports", LIST));
            return new Run(rule, steps);
        }
    }

    private static Step post(ConfigurableApplicationContext app, String path, String sent) throws Exception {
        var response = Web.post(app, path, "application/json", sent);
        // An error's body holds the time of the request, which would differ in every run.
        String body = response.statusCode() < 400 ? response.body() : "";
        List<String> titles = JsonMapper.shared().readTree(Web.get(app, "/books")).valueStream()
                .map(book -> book.get("title").asString())
                .toList();
        return new Step("POST " + path, sent, response.statusCode(), body, titles);
    }
}
