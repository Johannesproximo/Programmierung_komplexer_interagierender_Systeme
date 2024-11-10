package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.ConsolePrint;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.PrintType;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.util.concurrent.BlockingQueue;


@ThreadSafe
public class PrintThread extends Thread {
    @GuardedBy(value = "BlockingQueue")
    private final BlockingQueue<Object> printQueue;
    private final Histogram generalHistogram = new Histogram();
    private long commandLineNumber = 1;

    public PrintThread(BlockingQueue<Object> printQueue) {
        super("PrintThread");
        this.printQueue = printQueue;
    }

    // returns Copy of generalHistogram
    public Histogram getHistogram() {
        Histogram histogramCopy = new Histogram();
        histogramCopy.add(generalHistogram);
        return histogramCopy;
    }

    @Override
    public void run() {
        // Thread terminate via interruption in HistogramThread
        try {
            while (!Thread.currentThread().isInterrupted()) {

                PrintMessage messageParameter = (PrintMessage) printQueue.take();

                if (messageParameter.getType().equals(PrintType.File)) {
                    ConsolePrint.printProcessedFile(commandLineNumber++, messageParameter.getPath());
                }

                if (messageParameter.getType().equals(PrintType.Directory)) {
                    generalHistogram.add(messageParameter.getData());
                    ConsolePrint.printProcessedDirectory(commandLineNumber++, messageParameter.getPath(), generalHistogram);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

