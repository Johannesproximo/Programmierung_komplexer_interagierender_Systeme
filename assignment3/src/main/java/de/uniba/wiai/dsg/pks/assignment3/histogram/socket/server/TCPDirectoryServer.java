package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@ThreadSafe
public class TCPDirectoryServer implements DirectoryServer {
    @GuardedBy( value = "AtomicBoolean")
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    @GuardedBy( value = "CocurrentLinkedQueue")
    private final ConcurrentLinkedQueue<TCPClientHandler> connectedClients = new ConcurrentLinkedQueue<>();
    @GuardedBy( value = "CocurrentHashMap")
    private final ConcurrentHashMap<Integer, Histogram> cache = new ConcurrentHashMap<>();
    private ExecutorService executor;
    private ServerSocket serverSocket;

    @Override
    public void startServer(int port) throws DirectoryServerException {
        isRunning.set(true);
        try{
            this.serverSocket = new ServerSocket(port);
        }
        catch(IOException exc){
            throw new DirectoryServerException("TCPDirectoryServer: Failed to setup new ServerSocket", exc);
        }

        this.executor = Executors.newCachedThreadPool();
        executor.submit(this);
    }

    @Override
    public void disconnect(ClientHandler clientHandler) {
        if (connectedClients.remove(clientHandler)) {
            System.out.println("TCPDirectoryServer: TCPClientHandler removed - " + clientHandler);
        } else {
            System.err.println("TCPDirectoryServer: clientHandler does not exist - " + clientHandler);
        }
    }

    @Override
    public void shutdownServer() throws DirectoryServerException {
        this.isRunning.set(false);

        // Disconnect TCPClients
        if (connectedClients.size() > 0) {
            System.out.println("TCPDirectoryServer: cleaning connected TCPClients");
            for (TCPClientHandler client : connectedClients) {
                disconnect(client);
            }
        }

        executor.shutdown();
        try {
            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                System.err.println("TCPDirectoryServer: Executor did not terminate");
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            throw new DirectoryServerException("TCPDirectoryServer: interrupted while shutdown executor", e);
        }
    }

    @Override
    public void run() {
        try {
            this.serverSocket.setSoTimeout(1000);
        }catch(SocketException exc){
            this.isRunning.set(false);
            System.out.println("TCPDirectoryServer: Return from TCPDirectoryServer-Thread");
            return;
        }

        while (isRunning.get()) {
            try {
                connect(serverSocket.accept());
            } catch (SocketTimeoutException e) {
                // swallow Exception after 1000 ms waiting if no connection was established
            } catch(IOException e){
                this.isRunning.set(false);
            }
        }
    }

    @Override
    public Optional<Histogram> getCachedResult(ParseDirectory request) {
        int keyHash = request.getDirektoryPath().hashCode();
        return Optional.ofNullable(cache.get(keyHash));
    }

    @Override
    public void putInCache(ParseDirectory request, Histogram result) {
        int keyHash = request.getDirektoryPath().hashCode();
        cache.putIfAbsent(keyHash, result.copy());
    }

    @Override
    public ClientHandler connect(Socket socket) {
        TCPClientHandler incomingClient = new TCPClientHandler(socket, this);
        executor.execute(incomingClient);
        connectedClients.add(incomingClient);
        System.out.println("TCPDirectoryServer: TCPClientHandler added - " + incomingClient);
        return incomingClient;
    }

}
