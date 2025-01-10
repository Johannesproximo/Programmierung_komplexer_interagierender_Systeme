package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import java.util.ArrayList;
import java.util.List;

public class ClientsOrganisation {
    private int numberOfClients = 0;
    private List<ClientInformation> clients = new ArrayList();

    public int getNumberOfClients() {
        return numberOfClients;
    }

    public List<ClientInformation> getClients() {
        return clients;
    }

    public ClientInformation getClientByID(TCPClientHandler tCPClientHandler) {
        for (ClientInformation client : clients) {
            if( client.getClientID() == tCPClientHandler){
                return client;
            }
        }
        throw new IllegalArgumentException("No such client found");
    }

    public void addClient(ClientInformation client) {
        clients.add(client);
        numberOfClients++;
    }

    public void removeClient(ClientInformation client) {
        if(clients.contains(client)) {
            clients.remove(client);
            numberOfClients--;
        } else {
            throw new IllegalArgumentException("Client not found");
        }
    }

    public boolean containsClient(ClientInformation client) {
        return clients.contains(client);
    }

}
