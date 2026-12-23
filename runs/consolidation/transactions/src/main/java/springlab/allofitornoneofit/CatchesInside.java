package springlab.allofitornoneofit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The same transaction, with a catch "so that nothing breaks". */
@Service
public class CatchesInside extends NoTransaction {

    private static final Logger LOG =
            LoggerFactory.getLogger(CatchesInside.class);

    CatchesInside(JdbcClient database) {
        super(database);
    }

    @Override
    @Transactional
    public void send(String from, String to, int amount) {
        try {
            super.send(from, to, amount);
        } catch (IllegalStateException failure) {
            LOG.warn("Transfer failed", failure);
        }
    }
}
