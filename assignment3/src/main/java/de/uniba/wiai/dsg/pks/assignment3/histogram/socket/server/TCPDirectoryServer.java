package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class TCPDirectoryServer implements DirectoryServer {
    ExecutorService executor;
    AtomicBoolean isRunning = new AtomicBoolean(false);
    // ClientsOrganisation clients = new ClientsOrganisation();
    ConcurrentLinkedQueue<TCPClientHandler> connectedClients = new ConcurrentLinkedQueue<TCPClientHandler>();
    ConcurrentHashMap<Integer, Histogram> cache = new ConcurrentHashMap();
    private int port;

    @Override
    public void startServer(int port) throws DirectoryServerException {
        // TODO: implement me
        this.executor = Executors.newCachedThreadPool();
        isRunning.set(true);
        this.port = port;

        executor.submit(this);
    }

    @Override
    public void disconnect(ClientHandler clientHandler) {
        // TODO implement me
        if( connectedClients.contains(clientHandler) ) {
            connectedClients.remove(clientHandler);
            System.out.println("TCPDirectoryServer: TCPClientHandler removed - " + clientHandler);
        } else {
            System.err.println("TCPDirectoryServer: clientHandler does not exist - " + clientHandler);
        }
    }

    @Override
    public void shutdownServer() throws DirectoryServerException {
        // TODO: implement me
        this.isRunning.set(false);

        executor.shutdown();
        try {
            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                System.err.println("Executor did not terminate");
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            throw new DirectoryServerException("interrupted while shutdown executor", e);
        }
    }

    @Override
    public void run() {
        // TODO: implement me
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            serverSocket.setSoTimeout(1000);
            while (isRunning.get()) {
                try {
                    connect(serverSocket.accept());
                } catch (IOException e) {
                    // swallow Exception after 1000 ms waiting if no connection was established
                }
            }
        } catch (IllegalArgumentException e) {
            System.err.println("Port is outside valid port values, which is between 0 and 65535, inclusive " + e.getMessage());
        } catch (IOException e) {
            System.err.println("Could not listen on port: " + port + " " + e.getMessage());
        }
    }

    @Override
    public Optional<Histogram> getCachedResult(ParseDirectory request) {
        // TODO: implement me
        int keyHash = request.getDirektoryPath().hashCode();
        Optional<Histogram> optionalHistogram = Optional.ofNullable(cache.get(keyHash));
        return optionalHistogram;
    }

    @Override
    public void putInCache(ParseDirectory request, Histogram result) {
        // TODO: implement me
        int keyHash = request.getDirektoryPath().hashCode();
        cache.putIfAbsent(keyHash, result);
    }

    @Override
    public ClientHandler connect(Socket socket) {
        // TODO: implement me
        TCPClientHandler incomingClient = new TCPClientHandler(socket, this);
        connectedClients.add(incomingClient);
        System.out.println("TCPDirectoryServer: TCPClientHandler added - " + incomingClient);

        // ClientInformation client = new ClientInformation(incomingClient);
        // clients.addClient(client);

        executor.submit(incomingClient);

        return incomingClient;
    }

}
