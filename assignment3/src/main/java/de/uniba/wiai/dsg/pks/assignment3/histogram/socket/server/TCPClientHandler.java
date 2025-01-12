package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import de.uniba.wiai.dsg.pks.assignment.helpers.DistributionCalculator;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.GetResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ReturnResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.TerminateConnection;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class TCPClientHandler implements ClientHandler {
    private final Socket client;
    private final TCPDirectoryServer server;
    private final Histogram clientHistogram = new Histogram();
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    Semaphore clientHistogramLock = new Semaphore(1, true);
    private ExecutorService executor;

    public TCPClientHandler(Socket client, TCPDirectoryServer server) {
        this.client = client;
        this.server = server;
    }

    @Override
    public void run() {
        this.executor = Executors.newCachedThreadPool();
        try (client;
             ObjectInputStream in = new ObjectInputStream(client.getInputStream());
             ObjectOutputStream out = new ObjectOutputStream(client.getOutputStream())
        ) {

            isRunning.set(true);
            System.out.println("TCPClientHandler: connected");

            try {
                Object clientMessage;
                while (true) {
                    clientMessage = in.readObject();

                    if (clientMessage instanceof ParseDirectory) {
                        ParseDirectory parseDirectory = (ParseDirectory) clientMessage;
                        System.out.println("TCPClientHandler: received ParseDirectory " + parseDirectory.getDirektoryPath());

                        ProcessParseDirectory processParseDirectory = new ProcessParseDirectory(parseDirectory, this);
                        executor.execute(processParseDirectory);
                    }

                    if (clientMessage instanceof GetResult) {
                        GetResult getResult = (GetResult) clientMessage;
                        System.out.println("TCPClientHandler: received GetResult");

                        ReturnResult returnResult = process(getResult);
                        out.writeObject(returnResult);
                        out.flush();
                        System.out.println("TcpClientHandler: sent ReturnResult");
                    }

                    if (clientMessage instanceof TerminateConnection) {
                        TerminateConnection terminateConnection = (TerminateConnection) clientMessage;
                        System.out.println("TCPClientHandler: received TerminateConnection");
                        process(terminateConnection);
                        break;
                    }

                }
            } catch (ClassNotFoundException e) {
                System.err.println("Class of a serialized object cannot be found: " + e.getMessage());
            } catch (IOException e) {
                System.err.println("Error by receiving and sending Messages: " + e);
            } finally {
                System.out.println("TCPClientHandler: Terminated");
            }

        } catch (IOException e) {
            System.err.println("Error by establishing input/outputStream: " + e);
        } finally {
            shutdownClientHandler();
        }
    }

    @Override
    public void process(ParseDirectory parseDirectory) {
        System.out.println("Processing: ParseDirectory " + parseDirectory.getDirektoryPath());
        Optional<Histogram> optionalHistogram = server.getCachedResult(parseDirectory);

        // Histogram available in catch -> update clientHistogram
        if (optionalHistogram.isPresent()) {
            addHistogramThreadSave(optionalHistogram.get());
        }

        // Histogram not in catch -> calculate Histogram -> put in catch -> update clintHistogram
        Histogram currentDirectoryHistogram = calculateHistogramForPath(parseDirectory.getDirektoryPath(), parseDirectory.getFileExtension());
        server.putInCache(parseDirectory, currentDirectoryHistogram);
        addHistogramThreadSave(currentDirectoryHistogram);
    }

    private Histogram calculateHistogramForPath(Path currentDirectory, String fileExtension) {
        Histogram currentDirectoryHistogram = new Histogram();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
            for (Path file : stream) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException();
                }
                if (Files.isDirectory(file)) {
                    continue;
                }
                if (file.getFileName().toString().endsWith(fileExtension)) {
                    // Process File, which has required fileExtension
                    List<String> linesInFile = Files.readAllLines(file, StandardCharsets.UTF_8);
                    long[] distributionInFile = DistributionCalculator.calculateDistributionInFile(linesInFile);

                    // update Histogram -> with distribution from processed file with fileExtension
                    currentDirectoryHistogram.updateHistogram(
                            distributionInFile, 1, 1,
                            0, linesInFile.size());
                } else {
                    // update Histogram -> fileExtension was not present
                    currentDirectoryHistogram.updateHistogram(
                            null, 1, 0,
                            0, 0);
                }
            }
            // update Histogram -> processed directory
            currentDirectoryHistogram.updateHistogram(null, 0,
                    0, 1, 0);
        } catch (IOException e) {
            System.err.println("IOException by calculate Histogram for Files in Directory" + e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Interruption by calculate Histogram for Files in Directory" + e);
        }
        return currentDirectoryHistogram;
    }

    @Override
    public ReturnResult process(GetResult getResult) {
        return new ReturnResult(getHistogramThreadSave());
    }

    @Override
    public void process(TerminateConnection terminateConnection) {
        server.disconnect(this);
        isRunning.set(false);
    }

    private void addHistogramThreadSave(Histogram histogram) {
        try {
            clientHistogramLock.acquire();
            clientHistogram.add(histogram);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Threat interrupted while adding histogram in TCPClientHandler");
        } finally {
            clientHistogramLock.release();
        }
    }

    private Histogram getHistogramThreadSave() {
        Histogram currentHistogram = new Histogram();
        try {
            clientHistogramLock.acquire();
            currentHistogram = clientHistogram;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Threat interrupted while getting histogram in TCPClientHandler");
        } finally {
            clientHistogramLock.release();
        }
        return currentHistogram;
    }

    public void shutdownClientHandler() {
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
            System.out.println("TCPClientHandler: interrupted while shutdown executor" + e);
        }
    }

}
