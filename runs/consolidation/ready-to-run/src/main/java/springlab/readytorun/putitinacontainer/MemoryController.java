package springlab.readytorun.putitinacontainer;

import java.lang.management.ManagementFactory;

import com.sun.management.HotSpotDiagnosticMXBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MemoryController {

    record Memory(long heapLimitMb) {}

    /** The largest the heap of this Java may grow: its MaxHeapSize. */
    @GetMapping("/memory")
    Memory memory() {
        var java = ManagementFactory
                .getPlatformMXBean(HotSpotDiagnosticMXBean.class);
        long bytes = Long.parseLong(
                java.getVMOption("MaxHeapSize").getValue());
        return new Memory(bytes / (1024 * 1024));
    }
}
