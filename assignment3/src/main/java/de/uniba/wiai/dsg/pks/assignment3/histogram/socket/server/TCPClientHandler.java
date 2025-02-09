package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import de.uniba.wiai.dsg.pks.assignment.helpers.DistributionCalculator;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.GetResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ReturnResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.TerminateConnection;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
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
import java.util.concurrent.atomic.LongAdder;

@ThreadSafe
public class TCPClientHandler implements ClientHandler {
    @GuardedBy(value = "final")
    private final Socket client;
    @GuardedBy(value = "final")
    private final TCPDirectoryServer server;
    @GuardedBy(value = "AtomicBoolean")
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    @GuardedBy(value = "clientHistogramLock")
    private final Histogram clientHistogram = new Histogram();
    Semaphore clientHistogramLock = new Semaphore(1, true);
    private ExecutorService executor;
    private final LongAdder counterRunningParseDirectories = new LongAdder();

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



                client.setSoTimeout(500);
                Object clientMessage;

                // readObject in loop for possibility to interrupt Thread
                while (isRunning.get()) {
                    try{
                        clientMessage = in.readObject();

                        if (clientMessage instanceof ParseDirectory parseDirectory) {
                            System.out.println("TCPClientHandler: received ParseDirectory " + parseDirectory.getDirektoryPath());

                            ProcessParseDirectory processParseDirectory = new ProcessParseDirectory(parseDirectory, this);
                            executor.execute(processParseDirectory);
                        }
                        else if (clientMessage instanceof GetResult getResult) {
                            System.out.println("TCPClientHandler: received GetResult");

                            ReturnResult returnResult = process(getResult);
                            if(returnResult == null){
                                this.isRunning.set(false);
                            }
                            else{
                                out.writeObject(returnResult);
                                out.flush();
                                System.out.println("TcpClientHandler: sent ReturnResult");
                            }

                        }
                        else if(clientMessage instanceof TerminateConnection terminateConnection) {
                            System.out.println("TCPClientHandler: received TerminateConnection");
                            process(terminateConnection);
                        }

                    }catch(SocketTimeoutException e ) {
                        if (Thread.currentThread().isInterrupted()) {
                            isRunning.set(false);
                        }
                    }

                }
            } catch (ClassNotFoundException e) {
                System.err.println("TCPClientHandler: Class of a serialized object cannot be found: " + e.getMessage());
            } catch (IOException e) {
                System.err.println("TCPClientHandler: Error by receiving and sending Messages: " + e);
            } finally {
                System.out.println("TCPClientHandler: Terminated");
            }

        } catch (IOException e) {
            System.err.println("TCPClientHandler: Error by establishing input/outputStream: " + e);
        } finally {
            shutdownClientHandler();
        }
    }

    @Override
    public void process(ParseDirectory parseDirectory) {
        Optional<Histogram> optionalHistogram = server.getCachedResult(parseDirectory);

        // If Histogram available in catch -> just update clientHistogram
        if (optionalHistogram.isPresent()) {
            addHistogramThreadSave(optionalHistogram.get());
            return;
        }

        // If Histogram not in catch -> calculate Histogram -> put in catch -> update clintHistogram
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
            System.err.println("TCPClientHandler: IOException by calculate Histogram for Files in Directory" + e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("TCPClientHandler: Interruption by calculate Histogram for Files in Directory" + e);
        }
        return currentDirectoryHistogram;
    }

    @Override
    public ReturnResult process(GetResult getResult) {

        // check that all threads that calculate a histogram are finished before returning whole histogram
        // in case an interruption occurred, signal calling method of received interruption
        while(0 < this.counterRunningParseDirectories.longValue()){
            if(Thread.currentThread().isInterrupted()){
                return null;
            }
        }
        return new ReturnResult(getHistogramThreadSave());
    }

    @Override
    public void process(TerminateConnection terminateConnection) {
        isRunning.set(false);
        server.disconnect(this);
    }

    private void addHistogramThreadSave(Histogram histogram) {
        try {
            clientHistogramLock.acquire();
            clientHistogram.add(histogram);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("TCPClientHandler: Threat interrupted while adding histogram in TCPClientHandler");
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
            System.err.println("TCPClientHandler: Threat interrupted while getting histogram in TCPClientHandler");
        } finally {
            clientHistogramLock.release();
        }
        return currentHistogram;
    }

    public void shutdownClientHandler() {

        executor.shutdown();
        try {
            if (!executor.awaitTermination(200, TimeUnit.MILLISECONDS)) {
                executor.shutdownNow();
            }
            if (!executor.awaitTermination(200, TimeUnit.MILLISECONDS)) {
                System.err.println("TCPClientHandler: Executor did not terminate");
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            System.out.println("TCPClientHandler: interrupted while shutdown executor" + e);
        }
    }

    public void incrementCounterForRunningParsers(){
        this.counterRunningParseDirectories.increment();
    }

    public void decrementCounterForRunningParsers(){
        this.counterRunningParseDirectories.decrement();
    }

}
