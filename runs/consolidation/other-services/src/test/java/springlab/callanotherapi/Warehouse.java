package springlab.callanotherapi;

import springlab.otherservices.OtherSide;

/** The warehouse: it has product 1 and nothing else. */
final class Warehouse {

    static OtherSide start() {
        return OtherSide.start(exchange -> exchange.getRequestURI().getPath().equals("/stock/1")
                ? new OtherSide.Reply(200, "{\"product\":1,\"left\":4}")
                : new OtherSide.Reply(404, "{\"message\":\"No such product\"}"));
    }

    /** The settings that tell each kind of client where the warehouse is. */
    static String[] at(OtherSide warehouse) {
        return new String[] {
            "warehouse.url=" + warehouse.url(),
            "spring.http.serviceclient.warehouse.base-url=" + warehouse.url()
        };
    }
}
