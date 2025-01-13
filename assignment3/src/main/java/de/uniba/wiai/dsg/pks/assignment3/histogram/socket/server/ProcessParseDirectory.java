package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

@ThreadSafe
public class ProcessParseDirectory implements Runnable {
    @GuardedBy( value = "final")
    final ParseDirectory parseDirectory;
    @GuardedBy( value = "final")
    final TCPClientHandler tcpClientHandler;

    public ProcessParseDirectory(ParseDirectory parseDirectory, TCPClientHandler tcpClientHandler) {
        this.parseDirectory = parseDirectory;
        this.tcpClientHandler = tcpClientHandler;
    }

    @Override
    public void run() {
        this.tcpClientHandler.incrementCounterForRunningParsers();
        tcpClientHandler.process(parseDirectory);
        this.tcpClientHandler.decrementCounterForRunningParsers();
    }
}
