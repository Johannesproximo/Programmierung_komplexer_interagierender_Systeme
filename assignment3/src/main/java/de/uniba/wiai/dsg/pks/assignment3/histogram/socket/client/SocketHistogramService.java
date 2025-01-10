package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.client;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedList;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.*;

public class SocketHistogramService implements HistogramService {
    private final BlockingQueue<Path> messagesToServer = new LinkedBlockingQueue<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Future<Histogram> resultHistogramServer;


    public SocketHistogramService(String hostname, int port) {
        // REQUIRED FOR GRADING - DO NOT CHANGE SIGNATURE
        // but you can add code below
        Objects.requireNonNull(hostname, "hostname should not be null");
        SocketAddress serverAdress = new InetSocketAddress(hostname, port);

        connectToServer(serverAdress);
    }

    private static Path getValidDirectoryPath(String rootDirectory) throws HistogramServiceException {
        Objects.requireNonNull(rootDirectory, "Root directory should not be null");
        Path pathOfRootDirectory;
        try {
            pathOfRootDirectory = Path.of(rootDirectory);
        } catch (InvalidPathException e) {
            throw new HistogramServiceException("Invalid root directory path: " + rootDirectory, e);
        }

        if (Files.notExists(pathOfRootDirectory) || !Files.isDirectory(pathOfRootDirectory)) {
            throw new HistogramServiceException("Root directory does not exist or is not a directory: " + rootDirectory);
        }
        return pathOfRootDirectory;
    }

    private void connectToServer(SocketAddress serverAdress) {
        try {
            Socket server = new Socket();
            server.connect(serverAdress);

            TCPServerConnection serverConnection = new TCPServerConnection(server, this.messagesToServer);
            resultHistogramServer = executor.submit(serverConnection);
        } catch (IOException e) {
            System.err.println("Client Failed to connect to server " + e.getMessage());
        }
    }

    @Override
    public Histogram calculateHistogram(String rootDirectory,
                                        String fileExtension) throws HistogramServiceException {

        Objects.requireNonNull(fileExtension, "File extension should not be null");
        Path rootDirectoryPath = getValidDirectoryPath(rootDirectory);

        Queue<Path> detectedDirectorys = traverseDirectoryTreeForDirectorys(rootDirectoryPath);

        // Send detectedDirectory to Server
        for (Path path : detectedDirectorys) {
            messagesToServer.add(path);
        }
        messagesToServer.add(Path.of("ENDE"));

        Histogram result;
        try {
            result = resultHistogramServer.get();
        } catch (InterruptedException e) {
            throw new HistogramServiceException("Histogram Thread was interrupted while waiting for the Histogram from Server: " + e);
        } catch (ExecutionException e) {
            throw new HistogramServiceException("Histogram connection Thread throw exeption: " + e);
        } finally {
            shutdownServer();
        }
        return result;
    }

    private Queue<Path> traverseDirectoryTreeForDirectorys(Path rootDirectoryPath) throws HistogramServiceException {
        Queue<Path> temporaryDirectoryList = new LinkedList<>();
        temporaryDirectoryList.add(rootDirectoryPath);
        Queue<Path> detectedDirectorys = new LinkedList<>();

        while (!temporaryDirectoryList.isEmpty()) {
            //take next directory out of tempDirectoryQueue
            Path currentDirectory = temporaryDirectoryList.poll();
            detectedDirectorys.add(currentDirectory);

            try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
                for (Path file : stream) {
                    if (Files.isDirectory(file)) {
                        temporaryDirectoryList.add(file);
                    }
                }
            } catch (IOException e) {
                throw new HistogramServiceException(e);
            }
        }
        return detectedDirectorys;
    }

    @Override
    public String toString() {
        return "SocketHistogramService";
    }

    public void shutdownServer() {
        // TODO: implement me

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
        }
    }
}
