package springlab.whowaitsforwhom;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface AuthorRepository extends JpaRepository<Author, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Author> findWithLockById(int id);
}
