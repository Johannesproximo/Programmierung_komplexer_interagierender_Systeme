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
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class TCPClientHandler implements ClientHandler {
    private final Socket client;
    private final TCPDirectoryServer server;
    private final Histogram clientHistogram = new Histogram();
    Semaphore clientHistogramLock = new Semaphore(1, true);
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private ExecutorService executor;

    public TCPClientHandler(Socket client, TCPDirectoryServer server) {
        this.client = client;
        this.server = server;
    }

    @Override
    public void run() {
        // TODO implement me
        this.executor = Executors.newCachedThreadPool();

        try (client;
             ObjectInputStream in = new ObjectInputStream(client.getInputStream());
             ObjectOutputStream out = new ObjectOutputStream(client.getOutputStream())) {

            isRunning.set(true);
            System.out.println("TCPClientHandler: connected");

            try {
                Object clientMessage;
                while ((clientMessage = in.readObject()) != null && isRunning.get()) {

                    if (clientMessage instanceof ParseDirectory) {
                        ParseDirectory parseDirectory =  (ParseDirectory) clientMessage;
                        System.out.println("TCPClientHandler: received ParseDirectory " + parseDirectory.getDirektoryPath());

                        ProcessParseDirectory processParseDirectory = new ProcessParseDirectory(parseDirectory, this);
                        executor.execute(processParseDirectory);
                        //process(parseDirectory);
                    }

                    if (clientMessage instanceof GetResult) {
                        GetResult getResult = (GetResult) clientMessage;
                        System.out.println("TCPClientHandler: received GetResult");

                        /*ProcessGetResult processGetResult = new ProcessGetResult(getResult, this);
                        Future<ReturnResult> returnResult = executor.submit(processGetResult);

                        try{
                            ReturnResult sendReturnResult = returnResult.get();
                        } catch (InterruptedException | ExecutionException e) {
                            System.out.println("TCPClientHandler: received InterruptedException while waiting for ReturnResult");
                        }*/

                        ReturnResult returnResult = process(getResult);
                        out.writeObject(returnResult);
                        System.out.println("TcpClientHandler: sent ReturnResult");
                    }

                    if (clientMessage instanceof TerminateConnection) {
                        TerminateConnection terminateConnection = (TerminateConnection) clientMessage;
                        System.out.println("TCPClientHandler: received TerminateConnection");
                        // process(terminateConnection);

                        ProcessTerminateConnection processTerminateConnection = new ProcessTerminateConnection(terminateConnection, this);
                        executor.execute(processTerminateConnection);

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

/*			String received = in.readLine();
			System.out.println("Server received: " + received);
			out.println("Server Hier alles gut");
			out.flush();*/

        } finally {
            shutdownServer();
        }
    }

    @Override
    public void process(ParseDirectory parseDirectory) {
        // TODO: implement me
        System.out.println("Processing: ParseDirectory " + parseDirectory.getDirektoryPath());

        Optional<Histogram> optionalHistogram = server.getCachedResult(parseDirectory);

        // TODO Alternative mit ifPresent() möglich ?
        // JA Histogram in Optinel enthalten -> NichtBerechnen
        if (optionalHistogram.isPresent()) {
            System.out.println("Processing: ParseDirectory -> Histogram already exist");

            // TODO ThreadSaveMachen
            // clientHistogram.add(optionalHistogram.get());
            addHistogramThreadSave(optionalHistogram.get());
        }

        // Nein keinHistogram -> Histogram berechnen
        Histogram currentDirectoryHistogram = calculateHistogramForPath(parseDirectory.getDirektoryPath(), parseDirectory.getFileExtension());
        // Histogram -> putInCache(...)
        server.putInCache(parseDirectory, currentDirectoryHistogram);
        // Histogram -> update clientHistogram
        // TODO ThreadSaveMachen
        // clientHistogram.add(currentDirectoryHistogram);
        addHistogramThreadSave(currentDirectoryHistogram);
    }

    private Histogram calculateHistogramForPath(Path currentDirectory, String fileExtension) {
        Histogram currentDirectoryHistogram = new Histogram();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
            for (Path file : stream) {
                // if (Thread.currentThread().isInterrupted()) {
                //    throw new InterruptedException();
                // }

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

                    // PrintMessage messageParameter = new PrintMessage(PrintType.File, file, null);
                    // consolePrintQueue.put(messageParameter);
                } else {
                    // update Histogram -> fileExtension was not present
                    currentDirectoryHistogram.updateHistogram(
                            null, 1, 0,
                            0, 0);

                    // PrintMessage messageParameter = new PrintMessage(PrintType.File, file, null);
                    // consolePrintQueue.put(messageParameter);
                }

            }
            // update Histogram -> processed directory
            currentDirectoryHistogram.updateHistogram(null, 0,
                    0, 1, 0);

            // PrintMessage messageParameter = new PrintMessage(PrintType.Directory, currentDirectory, currentHistogram);
            // consolePrintQueue.put(messageParameter);

        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            // throw new HistogramServiceException("Interruption by task search in current directory" + e);
            System.err.println("Interruption by task search in current directory" + e);
        }
        return currentDirectoryHistogram;
    }

    @Override
    public ReturnResult process(GetResult getResult) {
        // TODO: implement me

        // getCachedResult für alle ParseDirectory eines TCPClientHandler
        // Dafür benötigt man eine Liste die alle ParseDirectory des Clients enthält
        // Folgendes sollte daher im TCPDirectoryServer als Funktion implementiert sein.
        // ClientInformation = getClientByID(....
        // List<ParseDirectory> ... = ClientInformation.clientDirectories()

        // TODO ThreadSaveMachen
        // ReturnResult returnResult = new ReturnResult(clientHistogram);
        ReturnResult returnResult = new ReturnResult(getHistogramThreadSave());
        return returnResult;
    }

    @Override
    public void process(TerminateConnection terminateConnection) {
        // TODO: implement me
        server.disconnect(this);
        isRunning.set(false);
    }

    private void addHistogramThreadSave(Histogram histogram) {

        try {
            clientHistogramLock.acquire();

            clientHistogram.add(histogram);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Threat interupted while adding histogram in TCPClientHandler");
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
            System.err.println("Threat interupted while getting histogram in TCPClientHandler");
        } finally {
            clientHistogramLock.release();
        }
        return currentHistogram;
    }

    public void shutdownServer(){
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
            //throw new DirectoryServerException("interrupted while shutdown executor", e);
            System.out.println("TCPClientHandler: interrupted while shutdown executor" + e);
        }
    }

}
