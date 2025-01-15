package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.nio.file.Path;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;

@ThreadSafe
public class HighlevelHistogramService implements HistogramService {
    @GuardedBy(value = "BlockingQueue")
    private final BlockingQueue<Object> printQueue = new LinkedBlockingQueue<>();
    @GuardedBy(value = "generalHistogramLock")
    private final Histogram generalHistogram = new Histogram();
    private final Semaphore generalHistogramLock = new Semaphore(1, true);


    public HighlevelHistogramService() {
        // REQUIRED FOR GRADING - DO NOT REMOVE DEFAULT CONSTRUCTOR
        // but you can add code below
    }

    @Override
    public Histogram calculateHistogram(String rootDirectory, String fileExtension) throws HistogramServiceException {

        HighlevelPrintThread highlevelPrintThread = new HighlevelPrintThread(printQueue);
        highlevelPrintThread.start();
        HighlevelMasterThread highlevelMasterThread = new HighlevelMasterThread(rootDirectory, fileExtension, this);
        highlevelMasterThread.start();

        // if the Main Thread is Interrupted
        try {
            highlevelMasterThread.join();
            printQueue.add(new PrintMessage(PrintType.Final, null, null));
            highlevelPrintThread.join();
        } catch (InterruptedException e) {
            highlevelMasterThread.interrupt();
            highlevelPrintThread.interrupt();
            throw new HistogramServiceException("HighlevelHistogramService: MainThread interrupted", e);
        }
        // If the master thread has thrown an exception in the process
        if (highlevelMasterThread.isInterrupted()) {
            throw new HistogramServiceException("HighlevelHistogramService: HighLevelMasterThread was interrupted");
        }

        return generalHistogram.copy();
    }

    @Override
    public String toString() {
        return "HighlevelHistogramService";
    }

    // Combined function to output an actual histogram
    public void addHistogramAndPrintToConsoleThreadSave(PrintType type, Path path, Histogram histogram) {
        try {
            generalHistogramLock.acquire();

            generalHistogram.add(histogram);
            printToConsole(type, path, generalHistogram.copy());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("HighlevelHistogramService: Interrupted while trying to adding to generalHistogram");
        } finally {
            generalHistogramLock.release();
        }
    }

    public void printToConsole(PrintType type, Path path, Histogram histogram) {
        try {
            PrintMessage messageParameter = new PrintMessage(type, path, histogram);
            printQueue.put(messageParameter);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("HighlevelHistogramService: Interrupted while trying to adding to generalHistogram");
        }
    }
}
