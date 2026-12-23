package springlab.followonerequest;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import springlab.followonerequest.shop.OfferController;
import springlab.followonerequest.shop.ShopApp;
import springlab.followonerequest.shop.ThreadStock;
import springlab.followonerequest.stock.StockController;

/** Proves that the "Now build it" solution does what "You are done when" says. */
@ExtendWith(OutputCaptureExtension.class)
class BuildItTest {

    private static int freePort() {
        try (var socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String traceOf(String output, String said) {
        var line = Pattern.compile("\\[[^\\]]*?([0-9a-f]{32})-[0-9a-f]{16}].*: " + said).matcher(output);
        assertThat(line.find()).as("a line saying " + said).isTrue();
        return line.group(1);
    }

    /** One application that calls itself, as in the task. */
    @Test
    void bothLinesShowTheSameTraceId(CapturedOutput output) {
        int port = freePort();
        try (var app = new SpringApplicationBuilder(ShopApp.class)
                .sources(OfferController.class, ThreadStock.class, StockController.class)
                .run(FollowOneRequestTest.settings(
                        "--server.port=" + port,
                        "--stock.url=http://127.0.0.1:" + port,
                        "--spring.config.additional-location=classpath:carry.properties"))) {
            assertThat(FollowOneRequestTest.get(port, "/offer").statusCode()).isEqualTo(200);
        }
        assertThat(traceOf(output.getOut(), "offer asked")).isEqualTo(traceOf(output.getOut(), "stock asked"));
    }
}
