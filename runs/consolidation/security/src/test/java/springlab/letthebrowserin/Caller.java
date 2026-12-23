package springlab.letthebrowserin;

import java.net.http.HttpResponse;
import org.springframework.context.ConfigurableApplicationContext;
import springlab.security.Client;

/**
 * Who asks for the orders, with a password. A page has an origin, and its browser follows the web's
 * rules: before a request with an Authorization header it asks with OPTIONS whether the page may
 * send it, sends it only if the answer says yes, and hands the answer to the page only if that
 * names the page's origin. A script has none of those rules.
 */
final class Caller {

    /** The preflight's status, or null without one; the request's status, or null if not sent. */
    record Result(Integer preflight, Integer status, boolean gets) {}

    static Result page(ConfigurableApplicationContext app, String path, String origin,
            String authorization) throws Exception {
        var preflight = preflight(app, path, origin);
        boolean may = preflight.statusCode() / 100 == 2
                && allows(preflight, "Access-Control-Allow-Origin", origin)
                && allows(preflight, "Access-Control-Allow-Headers", "authorization");
        if (!may) {
            return new Result(preflight.statusCode(), null, false);
        }
        var response = Client.send(
                app, "GET", path, "Origin", origin, "Authorization", authorization);
        return new Result(
                preflight.statusCode(),
                response.statusCode(),
                response.statusCode() == 200
                        && allows(response, "Access-Control-Allow-Origin", origin));
    }

    static Result script(ConfigurableApplicationContext app, String path, String authorization)
            throws Exception {
        int status = Client.send(app, "GET", path, "Authorization", authorization).statusCode();
        return new Result(null, status, status == 200);
    }

    static HttpResponse<String> preflight(
            ConfigurableApplicationContext app, String path, String origin) throws Exception {
        return Client.send(app, "OPTIONS", path,
                "Origin", origin,
                "Access-Control-Request-Method", "GET",
                "Access-Control-Request-Headers", "authorization");
    }

    private static boolean allows(HttpResponse<?> response, String header, String value) {
        return response.headers()
                .firstValue(header)
                .map(allowed -> allowed.equalsIgnoreCase(value))
                .orElse(false);
    }
}
