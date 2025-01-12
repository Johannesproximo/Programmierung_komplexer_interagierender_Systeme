package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.TerminateConnection;

public class ProcessTerminateConnection implements Runnable {
    private final TCPClientHandler tcpClientHandler;
    private final TerminateConnection terminateConnection;

    public ProcessTerminateConnection(TerminateConnection terminateConnection, TCPClientHandler tcpClientHandler) {
        this.terminateConnection = terminateConnection;
        this.tcpClientHandler = tcpClientHandler;
    }

    @Override
    public void run() {
        tcpClientHandler.process(terminateConnection);
    }
}
