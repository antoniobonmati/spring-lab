package springlab.apackageforeachfeature;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringBootVersion;
import springlab.Recording;
import springlab.bestpractices.Javac;

/** Billing tries to read the orders' repository, in three layouts of the same shop. */
class APackageForEachFeatureTest {

    record File(String path, boolean isPublic) {}

    /** The classes of a layout, and what the shortcut gives: a bill, or the compiler's no. */
    record Run(List<File> files, Integer bill, String error) {}

    private static final String SHORTCUT =
            "src/test/resources/apackageforeachfeature/BillingController.java";

    @Test
    void recordsWhatBecomesOfTheShortcut(@TempDir Path into) throws Exception {
        List<String> complaints = Javac.compile(Path.of(SHORTCUT), into);
        // The code that did not compile is, line for line, the code the other layouts run.
        assertThat(java.nio.file.Files.readString(Path.of(SHORTCUT))).contains(Recording.source(
                springlab.apackageforeachfeature.open.billing.BillingController.class));

        Run layers = new Run(files(
                springlab.apackageforeachfeature.layers.controller.BillingController.class,
                springlab.apackageforeachfeature.layers.controller.OrderController.class,
                springlab.apackageforeachfeature.layers.model.Order.class,
                springlab.apackageforeachfeature.layers.repository.OrderRepository.class,
                springlab.apackageforeachfeature.layers.service.OrderService.class),
                Integer.valueOf(Shop.get(
                        springlab.apackageforeachfeature.layers.ShopApp.class, "/bill")),
                null);
        Run open = new Run(files(
                springlab.apackageforeachfeature.open.billing.BillingController.class,
                named("open.orders.Order"),
                named("open.orders.OrderController"),
                named("open.orders.OrderRepository"),
                named("open.orders.OrderService")),
                Integer.valueOf(Shop.get(
                        springlab.apackageforeachfeature.open.ShopApp.class, "/bill")),
                null);
        Run closed = new Run(files(
                springlab.apackageforeachfeature.closed.billing.BillingController.class,
                named("closed.orders.Order"),
                named("closed.orders.OrderController"),
                named("closed.orders.OrderRepository"),
                named("closed.orders.OrderService")),
                null,
                complaints.stream().filter(text -> text.startsWith("springlab.")
                        && text.contains("OrderRepository")).findFirst().orElse(null));

        assertThat(layers.bill()).isEqualTo(90);
        assertThat(open.bill()).isEqualTo(90);
        assertThat(layers.files()).filteredOn(File::isPublic).hasSize(5);
        assertThat(open.files()).filteredOn(File::isPublic).hasSize(5);
        assertThat(closed.error()).contains("is not public", "cannot be accessed from outside");
        assertThat(closed.files()).filteredOn(File::isPublic).extracting(File::path)
                .containsExactly("billing/BillingController", "orders/OrderService");

        // Through the one public door, the same shop bills what it should.
        int rightBill = Integer.parseInt(Shop.get(
                springlab.apackageforeachfeature.closed.ShopApp.class, "/bill"));
        assertThat(rightBill).isEqualTo(60);

        Map<String, Object> runs = new LinkedHashMap<>();
        runs.put("layers", layers);
        runs.put("open", open);
        runs.put("closed", closed);

        Map<String, Object> recording = new LinkedHashMap<>();
        recording.put("springBoot", SpringBootVersion.getVersion());
        recording.put("rightBill", rightBill);
        recording.put("runs", runs);
        recording.put("shortcut", Recording.source(
                springlab.apackageforeachfeature.open.billing.BillingController.class));
        recording.put("service", Recording.source(
                springlab.apackageforeachfeature.closed.orders.OrderService.class));
        recording.put("repository", Recording.source(named("closed.orders.OrderRepository")));
        recording.put("openRepository", Recording.source(named("open.orders.OrderRepository")));
        recording.put("layeredRepository", Recording.source(
                springlab.apackageforeachfeature.layers.repository.OrderRepository.class));
        recording.put("buildRepository", Recording.source(
                named("buildit.books.BookRepository")));
        recording.put("buildService", Recording.source(
                springlab.apackageforeachfeature.buildit.books.BookService.class));
        recording.put("buildController", Recording.source(
                springlab.apackageforeachfeature.buildit.shop.ShopController.class));
        Recording.save("a-package-for-each-feature", recording);
    }

    /** A class that may be package-private, and so cannot be written as a literal here. */
    private static Class<?> named(String name) throws ClassNotFoundException {
        return Class.forName("springlab.apackageforeachfeature." + name);
    }

    private static List<File> files(Class<?>... classes) {
        return java.util.Arrays.stream(classes).map(type -> {
            // The path inside the layout: what follows "layers.", "open." or "closed.".
            String inside = type.getName()
                    .replaceFirst("springlab\\.apackageforeachfeature\\.\\w+\\.", "");
            return new File(inside.replace('.', '/'), Modifier.isPublic(type.getModifiers()));
        }).toList();
    }
}
