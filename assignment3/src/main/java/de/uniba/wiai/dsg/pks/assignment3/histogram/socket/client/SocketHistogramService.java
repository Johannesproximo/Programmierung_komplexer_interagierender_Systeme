package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.client;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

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

@ThreadSafe
public class SocketHistogramService implements HistogramService {
    @GuardedBy( value = "BlockingQueue")
    private final BlockingQueue<ParseDirectory> messageQueueToServer = new LinkedBlockingQueue<>();
    @GuardedBy( value = "final")
    private final SocketAddress address;
    private ExecutorService executor;
    private Future<Histogram> resultHistogramServer;


    public SocketHistogramService(String hostname, int port) {
        // REQUIRED FOR GRADING - DO NOT CHANGE SIGNATURE
        // but you can add code below
        Objects.requireNonNull(hostname, "hostname should not be null");
        address = new InetSocketAddress(hostname, port);
    }

    @Override
    public Histogram calculateHistogram(String rootDirectory,
                                        String fileExtension) throws HistogramServiceException {
        try {
            Objects.requireNonNull(fileExtension, "File extension should not be null");
            Path rootDirectoryPath = getValidDirectoryPath(rootDirectory);

            try{
                connectToServer(address);
            }catch(IOException e){
                System.err.println("Failure when connecting to server");
                throw new HistogramServiceException("Failure when connecting to server", e);
            }

            Queue<Path> detectedDirectories = traverseDirectoryTreeForDirectories(rootDirectoryPath);

            // Send detectedDirectories to Server with support of messageQueueToServer
            addDirectoryPathsToMessageQueue(fileExtension, detectedDirectories);


            return resultHistogramServer.get();
        }catch(HistogramServiceException e){
            throw new HistogramServiceException("Missing returned histogram from server", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
            throw new HistogramServiceException("Histogram Thread was interrupted while waiting for the Histogram from Server: " + e);
        } catch (ExecutionException e) {
            throw new HistogramServiceException("TCPServerConnection throw exception: " + e);
        } finally {
            shutDownExecutor();
        }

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

    private void connectToServer(SocketAddress serverAddress) throws IOException{
            Socket server = new Socket();
            server.connect(serverAddress);
            TCPServerConnection serverConnection = new TCPServerConnection(server, this.messageQueueToServer);

            this.executor = Executors.newSingleThreadExecutor();
            resultHistogramServer = executor.submit(serverConnection);

    }



    private void addDirectoryPathsToMessageQueue(String fileExtension,
                                                 Queue<Path> detectedDirectories) throws HistogramServiceException {
        for (Path path : detectedDirectories) {
            ParseDirectory parseDirectory = new ParseDirectory(path, fileExtension);
            messageQueueToServer.add(parseDirectory);

            if (Thread.currentThread().isInterrupted()) {
                throw new HistogramServiceException("Thread was interrupted while add DirectoryPaths to MessageQueue");
            }
        }
        ParseDirectory parseDirectoryEnde = new ParseDirectory(Path.of("ENDE"), "QUEUE-ENDE");
        messageQueueToServer.add(parseDirectoryEnde);
    }

    private Queue<Path> traverseDirectoryTreeForDirectories(Path rootDirectoryPath) throws HistogramServiceException {
        Queue<Path> temporaryDirectoryList = new LinkedList<>();
        temporaryDirectoryList.add(rootDirectoryPath);
        Queue<Path> detectedDirectories = new LinkedList<>();

        while (!temporaryDirectoryList.isEmpty()) {
            //take next directory out of tempDirectoryQueue
            Path currentDirectory = temporaryDirectoryList.poll();
            detectedDirectories.add(currentDirectory);

            try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
                for (Path file : stream) {
                    if (Files.isDirectory(file)) {
                        temporaryDirectoryList.add(file);
                    }
                    if (Thread.currentThread().isInterrupted()) {
                        throw new HistogramServiceException("Thread was interrupted while traversing DirectoryTree");
                    }
                }
            } catch (IOException e) {
                throw new HistogramServiceException("IOException while traversing DirectoryTree", e);
            }
        }
        return detectedDirectories;
    }

    @Override
    public String toString() {
        return "SocketHistogramService";
    }

    public void shutDownExecutor() throws HistogramServiceException {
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
            throw new HistogramServiceException("Interrupted while shutdown Executor " + e);
        }
    }
}
