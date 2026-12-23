package springlab.afterthecommit;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A notification whose id the database gives on insert. */
@Entity
public class IdentityNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
}
