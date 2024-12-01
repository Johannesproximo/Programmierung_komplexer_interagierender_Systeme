package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.forkjoin;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.shared.PrintMessage;

import java.nio.file.Path;
import java.util.concurrent.*;

public class ForkJoinHistogramStrategie {

    Path rootDirectory;
    String fileExtension;
    BlockingQueue<PrintMessage> consolePrintQueue = new LinkedBlockingQueue<PrintMessage>();

    public ForkJoinHistogramStrategie(String rootDirectory, String fileExtension) {
        // TODO: Prüfe NULL usw. auslagern in Funktion
        this.rootDirectory = Path.of(rootDirectory);
        this.fileExtension = fileExtension;
    }

    public Histogram getHistogram() throws ExecutionException, HistogramServiceException {
        ForkJoinPool pool = new ForkJoinPool();

        ForkJoinDirectoryTaskRecursive rootDirectoryTask = new ForkJoinDirectoryTaskRecursive(rootDirectory, fileExtension, consolePrintQueue);
        ForkJoinConsolePrintTask printTask = new ForkJoinConsolePrintTask(consolePrintQueue);

        Future<Histogram> futureHistogram = pool.submit(rootDirectoryTask);
        pool.execute(printTask);

        try {
            Histogram generalHistogram = futureHistogram.get();
            return generalHistogram;
        }catch (InterruptedException | ExecutionException e) {
            throw new HistogramServiceException(e);
        }
    }

}
