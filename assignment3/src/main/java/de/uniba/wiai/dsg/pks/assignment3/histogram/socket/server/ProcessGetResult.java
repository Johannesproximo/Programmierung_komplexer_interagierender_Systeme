package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.GetResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ReturnResult;

import java.util.concurrent.Callable;

public class ProcessGetResult implements Callable<ReturnResult> {
    private final TCPClientHandler tcpClientHandler;
    private final GetResult getResult;

    public ProcessGetResult(GetResult getResult, TCPClientHandler tcpClientHandler) {
        this.getResult = getResult;
        this.tcpClientHandler = tcpClientHandler;
    }

    @Override
    public Histogram call() throws Exception {
        return tcpClientHandler.process(getResult);;
    }
}
