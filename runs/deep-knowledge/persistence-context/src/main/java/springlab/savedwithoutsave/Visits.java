package springlab.savedwithoutsave;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Visits {

    private final VisitRepository visits;

    Visits(VisitRepository visits) {
        this.visits = visits;
    }

    @Transactional
    public void count(String page) {
        visits.save(new Visit(page));
    }
}
