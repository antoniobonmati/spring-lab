package springlab.letthedatabasesayno;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SignUpController {

    private final CheckThenSave signUps;

    SignUpController(CheckThenSave signUps) {
        this.signUps = signUps;
    }

    @PostMapping("/accounts")
    ResponseEntity<Void> signUp(
            @RequestParam String email) {
        boolean created = signUps.register(email);
        return ResponseEntity
                .status(created ? 201 : 409)
                .build();
    }
}
