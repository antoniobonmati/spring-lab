package springlab.apackageforeachfeature.buildit.books;

import java.util.List;
import org.springframework.stereotype.Repository;

/** Not public: only the books package can use it. */
@Repository
class BookRepository {

    List<String> titles() {
        return List.of("Dune");
    }
}
