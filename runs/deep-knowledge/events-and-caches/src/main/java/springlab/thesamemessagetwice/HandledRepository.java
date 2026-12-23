package springlab.thesamemessagetwice;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HandledRepository extends JpaRepository<Handled, String> {}
