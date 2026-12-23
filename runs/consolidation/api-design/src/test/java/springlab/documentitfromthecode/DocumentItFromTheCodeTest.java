package springlab.documentitfromthecode;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;

/** Three ways to say "no such product". Records what each answers and what its document says. */
class DocumentItFromTheCodeTest {

    /** What GET /products/99 really answered, and what the document promises for each address. */
    record Run(int unknown, Map<String, List<String>> promises) {}

    @Test
    void recordsWhatEachDocumentPromises() throws Exception {
        Run status = run(ThrowsStatus.class);
        Run handler = run(ThrowsItsOwn.class, NoSuchProductHandler.class);
        Run annotated = run(Annotated.class);

        var list = "/products";
        var one = "/products/{id}";
        assertThat(List.of(status.unknown(), handler.unknown(), annotated.unknown()))
                .containsExactly(404, 404, 404);
        assertThat(status.promises())
                .containsExactlyEntriesOf(ordered(list, List.of("200"), one, List.of("200")));
        // A handler's status is written on every address, also the list, which never says 404.
        assertThat(handler.promises()).containsExactlyEntriesOf(
                ordered(list, List.of("200", "404"), one, List.of("200", "404")));
        assertThat(annotated.promises()).containsExactlyEntriesOf(
                ordered(list, List.of("200"), one, List.of("200", "404")));

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("status", status);
        runs.put("handler", handler);
        runs.put("annotated", annotated);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("runs", runs);
        recording.put("status", Recording.source(ThrowsStatus.class));
        recording.put("handler", Recording.source(ThrowsItsOwn.class));
        recording.put("advice", Recording.source(NoSuchProductHandler.class));
        recording.put("annotated", Recording.source(Annotated.class));
        recording.put("dependency", dependency());
        recording.put("bookController",
                Recording.source(springlab.documentitfromthecode.buildit.BookController.class));
        Recording.save("document-it-from-the-code", recording);
    }

    /** The lines of this module's pom.xml that add springdoc, without their indentation. */
    private static String dependency() throws Exception {
        var block = Pattern.compile(
                        "<dependency>\\s*<groupId>org.springdoc</groupId>.*?</dependency>",
                        Pattern.DOTALL)
                .matcher(Files.readString(Path.of("pom.xml")));
        assertThat(block.find()).isTrue();
        return block.group().replaceAll("\n\t\t\t", "\n    ").replace("\n\t\t", "\n");
    }

    private static Map<String, List<String>> ordered(
            String first, List<String> one, String second, List<String> two) {
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put(first, one);
        map.put(second, two);
        return map;
    }

    private static Run run(Class<?>... classes) throws Exception {
        List<Class<?>> sources = new java.util.ArrayList<>(List.of(classes));
        sources.addFirst(ShopApp.class);
        try (var app = Shop.start(sources)) {
            assertThat(Shop.get(app, "/products/1").statusCode()).isEqualTo(200);
            return new Run(
                    Shop.get(app, "/products/99").statusCode(),
                    Shop.promises(Shop.document(app)));
        }
    }
}
