package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedList;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;


@ThreadSafe
public class HistogramThread extends Thread {
    @GuardedBy(value = "BlockingQueue")
    private final BlockingQueue<Object> printQueue = new ArrayBlockingQueue<>(50);
    @GuardedBy(value = "BlockingQueue")
    private final BlockingQueue<Path> directoryQueue = new ArrayBlockingQueue<>(50);
    @GuardedBy(value = "final")
    private final Path rootFolder;
    @GuardedBy(value = "final")
    private final String fileExtension;

    de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel.PrintThread printThread = new PrintThread(printQueue);

    public HistogramThread(String rootDirectory, String fileExtension) throws HistogramServiceException {
        super("HistogramThread");
        // Validate input
        Objects.requireNonNull(rootDirectory, "Root directory should not be null");
        Objects.requireNonNull(fileExtension, "File extension should not be null");
        this.fileExtension = fileExtension;

        try {
            this.rootFolder = Path.of(rootDirectory);
        } catch (InvalidPathException e) {
            throw new HistogramServiceException("Invalid root directory path: " + rootDirectory, e);
        }

        if (Files.notExists(this.rootFolder) || !Files.isDirectory(this.rootFolder)) {
            throw new HistogramServiceException("Root directory does not exist or is not a directory: " + rootDirectory);
        }
    }

    public Histogram getResult() {
        return printThread.getHistogram();
    }

    @Override
    public void run() {
        printThread.start();
        LinkedList<Thread> threads = new LinkedList<>();

        try {
            directoryQueue.put(rootFolder);

            while (!directoryQueue.isEmpty()) {
                if (!Thread.currentThread().isInterrupted()) {
                    // New Thread for each directory in directoryQueue
                    Path currentDirectory = directoryQueue.take();
                    DirectoryThread directoryThread = new DirectoryThread(directoryQueue, printQueue, currentDirectory, fileExtension);
                    directoryThread.start();
                    threads.add(directoryThread);
                    // needs to wait to fill directoryQueue at the beginning
                    if (directoryQueue.isEmpty() && !Thread.currentThread().isInterrupted()) {
                        sleep(500);
                    }
                } else {
                    break;
                }
            }

            // wait until PrintThread finish for final result (printThread managed generalHistogram)
            if (!Thread.currentThread().isInterrupted() && printThread.isAlive()) {
                printThread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            for (Thread tread : threads) {
                tread.interrupt();
            }
        }
    }
}
