package springlab.whatdoestheapishow;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.Recording;
import springlab.Web;
import springlab.whatdoestheapishow.buildit.MembersApplication;

/** Asks for Emma before the entity had a borrower, after it got one, and through a record. */
class WhatDoesTheApiShowTest {

    record Run(String version, int status, String body) {}

    private static final String BORROWER = "Ana";

    @Test
    void recordsWhatAStrangerSees() throws Exception {
        Run before;
        try (var app = Web.start(springlab.whatdoestheapishow.before.LibraryApplication.class)) {
            app.getBean(springlab.whatdoestheapishow.before.BookRepository.class)
                    .save(new springlab.whatdoestheapishow.before.Book("Emma"));
            before = ask("before", app);
        }
        Run after;
        try (var app = Web.start(springlab.whatdoestheapishow.after.LibraryApplication.class)) {
            var book = new springlab.whatdoestheapishow.after.Book("Emma");
            book.lendTo(BORROWER);
            app.getBean(springlab.whatdoestheapishow.after.BookRepository.class).save(book);
            after = ask("after", app);
        }
        Run view;
        try (var app = Web.start(springlab.whatdoestheapishow.view.LibraryApplication.class)) {
            var book = new springlab.whatdoestheapishow.view.Book("Emma");
            book.lendTo(BORROWER);
            app.getBean(springlab.whatdoestheapishow.view.BookRepository.class).save(book);
            view = ask("view", app);
        }

        assertThat(before).isEqualTo(new Run("before", 200, "{\"title\":\"Emma\",\"id\":1}"));
        assertThat(after)
                .isEqualTo(new Run("after", 200, "{\"title\":\"Emma\",\"id\":1,\"lentTo\":\"Ana\"}"));
        assertThat(view).isEqualTo(new Run("view", 200, "{\"id\":1,\"title\":\"Emma\"}"));
        // The controller is the one thing that did not change between before and after.
        String controller = Recording.source(springlab.whatdoestheapishow.before.BookController.class);
        assertThat(Recording.source(springlab.whatdoestheapishow.after.BookController.class))
                .isEqualTo(controller);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("borrower", BORROWER);
        recording.put("runs", List.of(before, after, view));
        recording.put("bookBefore", Recording.source(springlab.whatdoestheapishow.before.Book.class));
        recording.put("book", Recording.source(springlab.whatdoestheapishow.after.Book.class));
        recording.put("controller", controller);
        recording.put("bookView", Recording.source(springlab.whatdoestheapishow.view.BookView.class));
        recording.put("viewController", Recording.source(springlab.whatdoestheapishow.view.BookController.class));
        recording.put("solutionMember", Recording.source(springlab.whatdoestheapishow.buildit.Member.class));
        recording.put("solutionNewMember", Recording.source(springlab.whatdoestheapishow.buildit.NewMember.class));
        recording.put("solutionView", Recording.source(springlab.whatdoestheapishow.buildit.MemberView.class));
        recording.put("solutionController", Recording.source(springlab.whatdoestheapishow.buildit.MemberController.class));
        Recording.save("what-does-the-api-show", recording);
    }

    /** "In depth": a method that receives the entity lets the client fill any field, the id too. */
    @Test
    void anEntityAsTheBodyLetsTheClientChooseEverything() throws Exception {
        try (var app = Web.start(springlab.whatdoestheapishow.inward.LibraryApplication.class)) {
            var books = app.getBean(springlab.whatdoestheapishow.inward.BookRepository.class);
            post(app, "/books", "{\"title\":\"Emma\",\"lentTo\":\"Eve\"}");
            assertThat(books.findById(1L).orElseThrow().getLentTo()).isEqualTo("Eve");

            post(app, "/books", "{\"id\":1,\"title\":\"Gone\"}");
            assertThat(books.findAll()).singleElement()
                    .satisfies(book -> assertThat(book.getTitle()).isEqualTo("Gone"));
        }
    }

    /** "Now build it": the answers have no email. */
    @Test
    void theSolutionKeepsTheEmailToItself() throws Exception {
        try (var app = Web.start(MembersApplication.class)) {
            String ana = "{\"id\":1,\"name\":\"Ana\"}";
            assertThat(post(app, "/members", "{\"name\":\"Ana\",\"email\":\"ana@example.org\"}"))
                    .isEqualTo(ana);
            assertThat(Web.get(app, "/members/1")).isEqualTo(ana);
            assertThat(app.getBean(springlab.whatdoestheapishow.buildit.MemberRepository.class)
                            .findById(1L).orElseThrow().getEmail())
                    .isEqualTo("ana@example.org");
        }
    }

    private static Run ask(String version, ConfigurableApplicationContext app) throws Exception {
        var response = Web.send(app, "GET", "/books/1");
        return new Run(version, response.statusCode(), response.body());
    }

    private static String post(ConfigurableApplicationContext app, String path, String body) throws Exception {
        var response = Web.post(app, path, "application/json", body);
        assertThat(response.statusCode()).isEqualTo(200);
        return response.body();
    }
}
