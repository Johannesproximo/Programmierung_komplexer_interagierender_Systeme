package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedList;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;


@ThreadSafe
public class HistogramThread extends Thread {
    @GuardedBy(value = "BlockingQueue")
    private final BlockingQueue<Object> printQueue = new LinkedBlockingQueue<>();
    @GuardedBy(value = "BlockingQueue")
    private final BlockingQueue<Path> directoryQueue = new LinkedBlockingQueue<>();
    @GuardedBy(value = "final")
    private final Path rootFolder;
    @GuardedBy(value = "final")
    private final String fileExtension;

    private final PrintThread printThread = new PrintThread(printQueue);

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


    @Override
    public void run() {
        printThread.start();
        LinkedList<Thread> directoryThreads = new LinkedList<>();


        try {
            directoryQueue.put(rootFolder);

            while (!directoryQueue.isEmpty()) {
                if (!Thread.currentThread().isInterrupted()) {

                    int aliveThreads = getAliveThreads(directoryThreads);
                    if( aliveThreads < 20) {
                        // New Thread for each directory in directoryQueue
                        Path currentDirectory = directoryQueue.take();
                        DirectoryThread directoryThread = new DirectoryThread(printQueue, currentDirectory, fileExtension);
                        directoryThreads.add(directoryThread);
                        directoryThread.start();


                        scanForDirectory(currentDirectory, directoryQueue);
                    }
                } else{
                    break;
                }

            }

            shutdownDirectoryThreads(directoryThreads);

            // terminate printThread
            // Only waiting for that queue will be emptied, when this thread wasn't interrupted
            while (!printQueue.isEmpty() && !Thread.currentThread().isInterrupted()) {
                sleep(100);
            }

            printThread.interrupt();

        } catch (InterruptedException | IOException e) {
            for (Thread thread1: directoryThreads){
                thread1.interrupt();
            }
            printThread.interrupt();
        }

        // before shutting down this thread, all started threads from this thread are checked to be down
        try{
            for(Thread directoryThread :directoryThreads){
                directoryThread.join();
            }
            printThread.join();
        }
        catch(InterruptedException exc){
            // ignore this InterruptedException
        }

    }

    private static void shutdownDirectoryThreads(LinkedList<Thread> directoryThreads) {
        for (Thread thread : directoryThreads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                for (Thread thread1: directoryThreads){
                    thread1.interrupt();
                }

                System.out.println(thread.getName() + " interrupted in HistogramThread");
            }
        }
    }

    public Histogram getResult() {
        return printThread.getHistogram();
    }

    private static int getAliveThreads(LinkedList<Thread> directoryThreads) {
        int aliveThreads = 0;
        for(Thread thread : directoryThreads){
            if(thread.isAlive()){
                aliveThreads++;
            }
        }
        return aliveThreads;
    }

    private void scanForDirectory(Path currentDirectory, BlockingQueue<Path> directoryQueue) throws IOException, InterruptedException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
            for (Path file : stream) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException();
                }
                if (Files.isDirectory(file)) {
                    directoryQueue.put(file);
                }
            }
        }
    }
}
