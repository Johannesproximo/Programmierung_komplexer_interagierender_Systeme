package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;

public class ProcessParseDirectory implements Runnable {
    final ParseDirectory parseDirectory;
    final TCPClientHandler tcpClientHandler;

    public ProcessParseDirectory(ParseDirectory parseDirectory, TCPClientHandler tcpClientHandler) {
        this.parseDirectory = parseDirectory;
        this.tcpClientHandler = tcpClientHandler;
    }

    @Override
    public void run() {
        tcpClientHandler.process(parseDirectory);
    }
}
