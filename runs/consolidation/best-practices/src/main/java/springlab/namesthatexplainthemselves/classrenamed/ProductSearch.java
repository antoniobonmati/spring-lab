package springlab.namesthatexplainthemselves.classrenamed;

import java.util.List;
import java.util.stream.Stream;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProductSearch {

    @GetMapping("/products")
    List<String> productsNamedLike(@RequestParam String q) {
        return Stream.of("Mug", "Teapot", "Travel mug")
                .filter(name -> name.toLowerCase().contains(q))
                .toList();
    }
}
