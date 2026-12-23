package springlab.rejectanemptyname.checked;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import springlab.rejectanemptyname.Guest;

@RestController
public class GuestController {

    @PostMapping("/guests")
    String welcome(@Valid @RequestBody Guest guest) {
        return "Welcome, " + guest.name() + "!";
    }
}
