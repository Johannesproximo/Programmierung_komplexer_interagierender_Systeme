package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.ConsolePrint;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.nio.file.Path;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;


@ThreadSafe
public class PrintThread extends Thread {
    @GuardedBy(value = "BlockingQueue")
    private final BlockingQueue<Object> printQueue;
    @GuardedBy(value = "final")
    private final Histogram generalHistogram = new Histogram();
    private long commandLineNumber = 1;

    public PrintThread(BlockingQueue<Object> printQueue) {
        super("PrintThread");
        this.printQueue = printQueue;
    }

    public Histogram getHistogram() {
        Histogram histogramCopy = new Histogram();
        histogramCopy.add(generalHistogram);
        return histogramCopy;
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                // If printQueue is empty wait 1 Second until leave the while loop and terminate the Thread
                Object temp = printQueue.poll(1, TimeUnit.SECONDS);
                if (temp == null) {
                    break;
                }

                Object[] tempArray = (Object[]) temp;

                if (tempArray[0].equals("file")) {
                    ConsolePrint.printProcessedFile(commandLineNumber++, (Path) tempArray[1]);
                }

                if (tempArray[0].equals("directory")) {
                    generalHistogram.add((Histogram) tempArray[2]);
                    ConsolePrint.printProcessedDirectory(commandLineNumber++, (Path) tempArray[1], generalHistogram);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

