package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.helpers.ConsolePrint;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.util.concurrent.BlockingQueue;


@ThreadSafe
public class HighlevelPrintThread extends Thread {
    @GuardedBy(value = "BlockingQueue")
    private final BlockingQueue<Object> printQueue;

    public HighlevelPrintThread(BlockingQueue<Object> printQueue) {
        this.printQueue = printQueue;
    }

    @Override
    public void run() {
        long commandLineNumber = 1;

        try {
            while (true) {

                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException();
                }

                PrintMessage messageParameter = (PrintMessage) printQueue.take();
                switch (messageParameter.getType()) {
                    case File:
                        ConsolePrint.printProcessedFile(commandLineNumber++, messageParameter.getPath());
                        break;
                    case Directory:
                        ConsolePrint.printProcessedDirectory(commandLineNumber++, messageParameter.getPath(), messageParameter.getData());
                        break;
                    case Final:
                        return;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            PrintMessage finalPrintMessage = new PrintMessage(PrintType.Final, null, null);
            printQueue.add(finalPrintMessage);

            while (true) {
                PrintMessage messageParameter = (PrintMessage) printQueue.poll();
                switch (messageParameter.getType()) {
                    case File:
                        ConsolePrint.printProcessedFile(commandLineNumber++, messageParameter.getPath());
                        break;
                    case Directory:
                        ConsolePrint.printProcessedDirectory(commandLineNumber++, messageParameter.getPath(), messageParameter.getData());
                        break;
                    case Final:
                        return;
                }
            }
        }
    }
}

