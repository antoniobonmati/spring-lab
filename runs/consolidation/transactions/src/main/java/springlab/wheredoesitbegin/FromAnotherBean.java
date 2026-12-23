package springlab.wheredoesitbegin;

import org.springframework.stereotype.Service;

@Service
public class FromAnotherBean implements SignUp {

    private final Enroller enroller;

    FromAnotherBean(Enroller enroller) {
        this.enroller = enroller;
    }

    @Override
    public void signUp(String student) {
        enroller.enrol(student);
    }
}
