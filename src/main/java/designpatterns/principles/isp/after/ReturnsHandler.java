package designpatterns.principles.isp.after;

import designpatterns.principles.isp.ReturnRequest;

import java.util.List;

/** Papel: listar as reclamações de devolução e estornar pela API. Só quem estorna de verdade implementa. */
public interface ReturnsHandler {

    List<ReturnRequest> pendingReturns();

    void processReturn(ReturnRequest r);
}
