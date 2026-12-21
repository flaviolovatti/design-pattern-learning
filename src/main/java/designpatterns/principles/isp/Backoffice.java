package designpatterns.principles.isp;

import java.util.ArrayList;
import java.util.List;

/** O sistema da loja: o que ele acredita que foi estornado. */
public final class Backoffice {

    private final List<ReturnRequest> markedRefunded = new ArrayList<>();

    public void markRefunded(ReturnRequest r) {
        markedRefunded.add(r);
    }

    public List<ReturnRequest> markedRefunded() {
        return List.copyOf(markedRefunded);
    }

    public long markedCents() {
        return markedRefunded.stream().mapToLong(ReturnRequest::amountCents).sum();
    }
}
