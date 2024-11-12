package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.lowlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.PrintType;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Queue;

@ThreadSafe
public class LowLevelDataStorage {
    @GuardedBy("histogramLock")
    private final Histogram currentHistogram;
    @GuardedBy("queueLock")
    private final Queue<PrintMessage> queue;
    private final Object histogramLock =new Object();
    private final Object queueLock =new Object();

    public LowLevelDataStorage(){
        currentHistogram=new Histogram();
        queue=new ArrayDeque<>();
    }

    public void fileFinishedMessage(Path path){
        PrintMessage message=new PrintMessage(PrintType.File,path,null);
        synchronized (queueLock){
            queue.add(message);
            queueLock.notify();
        }
    }

    public void directoryFinishedMessage(Path path,Histogram directoryHistogram){
        Histogram printHistogram;

        synchronized (queueLock){
            synchronized (histogramLock){
                currentHistogram.add(directoryHistogram);
                printHistogram=currentHistogram.copy();
            }
            PrintMessage message=new PrintMessage(PrintType.Directory,path,printHistogram);
            queue.add(message);
            queueLock.notify();
        }
    }

    public void finalMessage(Path path){
        Histogram printHistogram;
        synchronized (histogramLock){
            printHistogram=currentHistogram.copy();
        }
        PrintMessage message=new PrintMessage(PrintType.Final,path,printHistogram);
        synchronized (queueLock){
            queue.add(message);
            queueLock.notify();
        }
    }

    public PrintMessage getMessage() throws InterruptedException {
        synchronized (queueLock){
            while (queue.isEmpty()){
                queueLock.wait();
            }
            return queue.poll();
        }
    }

    public Histogram getCurrentHistogram(){
        synchronized (histogramLock) {
            return currentHistogram.copy();
        }
    }

}
