package springlab.finditagain.asrecord;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Not for a project: an entity that is a record, to see why the page says not to. */
@Entity
public record Book(@Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id, String title) {}
