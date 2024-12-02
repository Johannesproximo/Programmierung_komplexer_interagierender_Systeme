package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.stream;



import de.uniba.wiai.dsg.pks.assignment.helpers.ConsolePrint;
import de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.shared.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.shared.PrintType;
import net.jcip.annotations.ThreadSafe;

import java.util.concurrent.BlockingQueue;
@ThreadSafe
public class PrintThread extends Thread{

    private BlockingQueue<PrintMessage> blockingQueue;

    public PrintThread (BlockingQueue<PrintMessage> blockingQueue){
        this.blockingQueue=blockingQueue;
    }

    @Override
    public void run(){
        try {
            int number=1;
            PrintMessage message= blockingQueue.take();
            while (message.getType()!= PrintType.Final){
                if (message.getType()==PrintType.File){
                    ConsolePrint.printProcessedFile(number,message.getPath());
                }else {
                    ConsolePrint.printProcessedDirectory(number,message.getPath(),message.getData());
                }
                number++;
                message= blockingQueue.take();

            }
        }catch (InterruptedException e){
            //Exception is ignored but the Thread is ended.
        }

    }
}
