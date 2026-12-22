package springlab.howmanyobjects;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CartController {

    private final CartPanel panel;
    private final CartHeader header;

    CartController(CartPanel panel, CartHeader header) {
        this.panel = panel;
        this.header = header;
    }

    @PostMapping("/cart")
    Answer add() {
        int panelStore = panel.add("apple");
        return new Answer(panelStore, header.storeNumber(), header.count());
    }

    /** Which store each one used, and how many items the header shows. */
    record Answer(int panelStore, int headerStore, int shown) {}
}
