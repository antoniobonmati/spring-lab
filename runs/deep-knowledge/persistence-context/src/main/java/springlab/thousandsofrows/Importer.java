package springlab.thousandsofrows;

import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Importer {

    private final EntityManager entities;

    Importer(EntityManager entities) {
        this.entities = entities;
    }

    @Transactional
    public <T> void atOnce(JpaRepository<T, Long> products, List<T> rows) {
        products.saveAll(rows);
    }

    @Transactional
    public <T> void inChunks(JpaRepository<T, Long> products, List<T> rows) {
        for (int start = 0; start < rows.size(); start += 50) {
            int end = Math.min(start + 50, rows.size());
            products.saveAll(rows.subList(start, end));
            entities.flush(); // send what is waiting
            entities.clear(); // and let go of those 50 objects
        }
    }
}
