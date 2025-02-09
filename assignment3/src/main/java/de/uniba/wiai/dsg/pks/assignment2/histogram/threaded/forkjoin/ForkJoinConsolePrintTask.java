package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.forkjoin;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.helpers.ConsolePrint;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.RecursiveAction;

@ThreadSafe
public class ForkJoinConsolePrintTask extends RecursiveAction {
    @GuardedBy(value = "BlockingQueue")
    private final transient BlockingQueue<PrintMessage> printQueue;
    @GuardedBy(value = "final")
    private final Histogram generalPrintHistogram = new Histogram();
    private Integer commandLineNumber = 1;

    public ForkJoinConsolePrintTask(BlockingQueue<PrintMessage> printQueue) {
        this.printQueue = printQueue;
    }

    @Override
    protected void compute() {
        try {
        PrintMessage printMessageParameter;

            while (!Thread.currentThread().isInterrupted()) {
                printMessageParameter = printQueue.take();

                // Print file Message to Console
                if (printMessageParameter.getType().equals(PrintType.File)) {
                    ConsolePrint.printProcessedFile(commandLineNumber++, printMessageParameter.getPath());
                }

                // Print directory Message to Console
                if (printMessageParameter.getType().equals(PrintType.Directory)) {
                    generalPrintHistogram.add(printMessageParameter.getData());
                    ConsolePrint.printProcessedDirectory(commandLineNumber++, printMessageParameter.getPath(), generalPrintHistogram);
                }

                if (printMessageParameter.getType().equals(PrintType.Final)) {
                    return;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
