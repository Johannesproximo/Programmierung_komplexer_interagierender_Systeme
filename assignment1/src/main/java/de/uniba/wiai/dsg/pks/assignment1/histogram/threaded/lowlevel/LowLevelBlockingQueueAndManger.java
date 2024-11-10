package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.lowlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.nio.file.Path;
import java.util.Queue;

@ThreadSafe
public class LowLevelBlockingQueueAndManger {
    @GuardedBy("histogramLock")
    private Histogram currentHistogram;
    @GuardedBy("queueLock")
    private Queue<PrintMessage> queue;
    private final Object histogramLock =new Object();
    private final Object queueLock =new Object();

    public void fileFinishedMessage(Path path){
        PrintMessage message=new PrintMessage(PrintType.File,path,null);
        synchronized (queueLock){
            queue.add(message);
        }
    }

    public void directoryFinishedMessage(Path path,Histogram directoryHistogram){
        Histogram printHistogram;
        synchronized (histogramLock){
            currentHistogram.add(directoryHistogram);
            printHistogram=currentHistogram.copy();
        }
        PrintMessage message=new PrintMessage(PrintType.Directory,path,printHistogram);
        synchronized (queueLock){
            queue.add(message);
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
