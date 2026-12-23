package springlab.whowaitsforwhom.buildit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import springlab.whowaitsforwhom.AuthorRepository;

@Service
public class LockedAuthor {

    private final AuthorRepository authors;

    LockedAuthor(AuthorRepository authors) {
        this.authors = authors;
    }

    @Transactional
    public void whileLocked(Runnable work) {
        // FOR NO KEY UPDATE on PostgreSQL: other writers wait, new books do not.
        authors.findWithLockById(1).orElseThrow();
        work.run();
    }
}
