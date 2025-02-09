package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.forkjoin;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import net.jcip.annotations.ThreadSafe;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.*;

@ThreadSafe
public class ForkJoinHistogramService implements HistogramService {

    public ForkJoinHistogramService() {
        // REQUIRED FOR GRADING - DO NOT REMOVE DEFAULT CONSTRUCTOR
        // but you can add code below
    }

    @Override
    public Histogram calculateHistogram(String rootDirectory, String fileExtension) throws HistogramServiceException {
        // check input arguments - for example check for Null or existence of path etc.
        Objects.requireNonNull(fileExtension, "File extension should not be null");
        Path rootDirectoryPath = getValidDirectoryPath(rootDirectory);

        // create BlockingQueue for sharing Information between Tasks
        BlockingQueue<PrintMessage> consolePrintQueue = new LinkedBlockingQueue<>();

        // create Tasks
        ForkJoinDirectoryTaskRecursive rootDirectoryTask = new ForkJoinDirectoryTaskRecursive(rootDirectoryPath, fileExtension, consolePrintQueue);
        ForkJoinConsolePrintTask printTask = new ForkJoinConsolePrintTask(consolePrintQueue);

        // creat ForkJoinPool and submit Tasks
        ForkJoinPool pool = new ForkJoinPool();
        Future<Histogram> futureHistogram = pool.submit(rootDirectoryTask);
        pool.execute(printTask);

        try {
            Histogram resultHistogram = futureHistogram.get();
            // create and add Final PrintMessage as signal to terminate printTask
            consolePrintQueue.add(new PrintMessage(PrintType.Final, null, null));

            // Prevents the erroneous UI output -> success (Interrupted),
            // which occurs when the resultHistogram is already returned (Success),
            // but the PrintTask is still working and is terminated by an interrupt (HistogramServiceException).
            // while ( !consolePrintQueue.isEmpty() ) {
            //    Thread.currentThread().sleep(50);
            // }

            pool.shutdown();
            if (!pool.awaitTermination(60, TimeUnit.SECONDS)) {
                pool.shutdownNow(); // Cancel currently executing tasks
                // Wait a while for tasks to respond to being cancelled
                if (!pool.awaitTermination(60, TimeUnit.SECONDS))
                    System.err.println("Pool did not terminate");
            }
            return resultHistogram;

        } catch ( InterruptedException e) {
            futureHistogram.cancel(true);
            Thread.currentThread().interrupt();
            consolePrintQueue.add(new PrintMessage(PrintType.Final, null, null));
            throw new HistogramServiceException("ForkJoinHistogramService interrupted", e);
        } catch ( ExecutionException e ){
            consolePrintQueue.add(new PrintMessage(PrintType.Final, null, null));
            throw new HistogramServiceException("rootDirectoryTask throws ExecutionException at retrieval of calculated histogram ", e);
        }finally{
            shutdownAndAwaitTermination(pool);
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

    void shutdownAndAwaitTermination(ForkJoinPool pool){
        // pool.shutdown(); // Disable new tasks from being submitted
        try {
            // Wait a while for existing tasks to terminate
            // if (!pool.awaitTermination(60, TimeUnit.SECONDS)) {
                pool.shutdownNow(); // Cancel currently executing tasks
                // Wait a while for tasks to respond to being cancelled
                if (!pool.awaitTermination(60, TimeUnit.SECONDS))
                    System.err.println("Pool did not terminate");
            // }
        } catch (InterruptedException ex) {
            // (Re-)Cancel if current thread also interrupted
            pool.shutdownNow();
            // Preserve interrupt status
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public String toString() {
        return "ForkJoinHistogramService";
    }
}