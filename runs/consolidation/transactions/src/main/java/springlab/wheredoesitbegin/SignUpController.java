package springlab.wheredoesitbegin;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SignUpController {

    private final SignUp signUps;

    SignUpController(SignUp signUps) {
        this.signUps = signUps;
    }

    @PostMapping("/enrolments")
    void signUp(@RequestParam String student) {
        signUps.signUp(student);
    }
}
