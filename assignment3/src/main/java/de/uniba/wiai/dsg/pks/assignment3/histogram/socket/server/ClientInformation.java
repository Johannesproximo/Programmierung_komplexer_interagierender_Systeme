package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import java.nio.file.Path;
import java.util.LinkedList;
import java.util.List;

public class ClientInformation {
    private TCPClientHandler clientID;
    private List<Path> clientDirectories = new LinkedList();

    public ClientInformation(TCPClientHandler clientID) {
        this.clientID = clientID;
    }

    public TCPClientHandler getClientID() {
        return clientID;
    }

    public List<Path> getClientDirectories() {
        return clientDirectories;
    }
}
