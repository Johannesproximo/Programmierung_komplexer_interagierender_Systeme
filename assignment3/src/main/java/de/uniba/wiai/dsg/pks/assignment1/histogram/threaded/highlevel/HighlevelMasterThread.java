package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedList;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;


@ThreadSafe
public class HighlevelMasterThread extends Thread {
    private final Path rootDirectory;
    private final String fileExtension;
    private final HighlevelHistogramService highlevelHistogramService;

    public HighlevelMasterThread(String rootDirectory, String fileExtension, HighlevelHistogramService highlevelHistogramService) throws HistogramServiceException {
        Objects.requireNonNull(fileExtension, "HighlevelMasterThread: File extension should not be null");
        this.fileExtension = fileExtension;
        this.rootDirectory = getValidDirectoryPath(rootDirectory);
        this.highlevelHistogramService = highlevelHistogramService;
    }

    private static void shutdownDirectoryThreads(LinkedList<Thread> runningDirectoryThreads) {
        try {
            for (Thread directoryThreadToJoin : runningDirectoryThreads) {
                directoryThreadToJoin.join();
            }
        } catch (InterruptedException e) {
            // Handle Interruption of Master Thread -> Interrupt directoryThreads
            for (Thread directoryThreadToInterrupt : runningDirectoryThreads) {
                directoryThreadToInterrupt.interrupt();
            }
            System.err.println("HighlevelMasterThread: interrupted while shutdownDirecotryThread");
        }
    }

    private static int getAliveThreads(LinkedList<Thread> directoryThreads) {
        int aliveThreads = 0;
        for (Thread thread : directoryThreads) {
            if (thread.isAlive()) {
                aliveThreads++;
            }
        }
        return aliveThreads;
    }

    private Path getValidDirectoryPath(String rootDirectory) throws HistogramServiceException {
        Objects.requireNonNull(rootDirectory, "HighlevelMasterThread: Root directory should not be null");
        Path rootDirectoryToProve;
        try {
            rootDirectoryToProve = Path.of(rootDirectory);
        } catch (InvalidPathException e) {
            throw new HistogramServiceException("HighlevelMasterThread: Invalid root directory path: " + rootDirectory, e);
        }
        if (Files.notExists(rootDirectoryToProve) || !Files.isDirectory(rootDirectoryToProve)) {
            throw new HistogramServiceException("HighlevelMasterThread: Root directory does not exist or is not a directory: " + rootDirectory);
        }
        return rootDirectoryToProve;
    }

    @Override
    public void run() {
        LinkedList<Thread> directoryThreads = new LinkedList<>();
        Queue<Path> temporaryDirectoryQueue = new LinkedList<>();
        int aliveThreads;

        try {
            temporaryDirectoryQueue.add(rootDirectory);

            while (!temporaryDirectoryQueue.isEmpty()) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new HistogramServiceException("HighlevelMasterThread: Was interrupted while running");
                }
                aliveThreads = getAliveThreads(directoryThreads);
                if (aliveThreads < 20) {
                    // creates New Thread for polling directory in temporaryDirectoryQueue
                    Path currentDirectory = temporaryDirectoryQueue.poll();
                    HighlevelDirectoryThread highlevelDirectoryThread = new HighlevelDirectoryThread(currentDirectory, fileExtension, this.highlevelHistogramService);
                    highlevelDirectoryThread.start();
                    directoryThreads.add(highlevelDirectoryThread);

                    scanForDirectory(currentDirectory, temporaryDirectoryQueue);
                }
            }

        } catch (HistogramServiceException e) {
            Thread.currentThread().interrupt();
            for (Thread directoryThreadToInterrupt : directoryThreads) {
                directoryThreadToInterrupt.interrupt();
            }
        } finally {
            shutdownDirectoryThreads(directoryThreads);
            
            // check if an Exception occur in HighlevelDirectoryThread 
            if(wasAnyThreadInterrupted(directoryThreads)){
                Thread.currentThread().interrupt();
                System.err.println("HighlevelMasterThread: A HighlevelDirectoryThread was interrupted while processing a Directory");
            }
        }
    }

    private void scanForDirectory(Path currentDirectory, Queue<Path> directoryQueue) throws HistogramServiceException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
            for (Path file : stream) {

                if (Thread.currentThread().isInterrupted()) {
                    throw new HistogramServiceException("HighlevelMasterThread: interrupted while scanForDirectory");
                }

                if (Files.isDirectory(file)) {
                    directoryQueue.add(file);
                }
            }
        } catch (IOException e) {
            throw new HistogramServiceException("HighlevelMasterThread: IOException while scanForDirectory", e);
        }
    }

    private boolean wasAnyThreadInterrupted( LinkedList<Thread> directoryThreads ){
        for( Thread thread : directoryThreads){
            if (thread.isInterrupted()) {
                return true;
            }
        }
        return false;
    }
}
