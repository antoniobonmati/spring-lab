package springlab.startfaster;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty("app.reports")
public class Reports {

    @GetMapping("/reports")
    public String report() {
        return "sales: 1";
    }
}
