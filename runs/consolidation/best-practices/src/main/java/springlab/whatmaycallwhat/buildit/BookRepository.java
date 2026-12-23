package springlab.whatmaycallwhat.buildit;

import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class BookRepository {

    public List<String> titles() {
        return List.of("Dune");
    }
}
