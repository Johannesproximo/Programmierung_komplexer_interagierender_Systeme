package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.executor;

import de.uniba.wiai.dsg.pks.assignment.helpers.ConsolePrint;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import net.jcip.annotations.ThreadSafe;

import java.util.concurrent.ArrayBlockingQueue;

@ThreadSafe
public class PrinterRunnable implements Runnable{

    private final ArrayBlockingQueue<PrintMessage> printerQueue;

    public PrinterRunnable(ArrayBlockingQueue<PrintMessage> printerQueue){
        this.printerQueue = printerQueue;
    }

    public void run(){
        long lineNumber = 1;

        while(true){
            try {
                PrintMessage nextMessage = printerQueue.take();
                switch(nextMessage.getType()){
                    case File:
                        ConsolePrint.printProcessedFile(lineNumber, nextMessage.getPath());
                        lineNumber++;
                        break;
                    case Directory:
                        ConsolePrint.printProcessedDirectory(lineNumber, nextMessage.getPath(), nextMessage.getData());
                        lineNumber++;
                        break;
                    case Final:
                        return;
                }
            }catch(InterruptedException exc){
                return;
            }
        }
    }
}
