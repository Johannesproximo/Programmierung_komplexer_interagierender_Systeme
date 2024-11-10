package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.lowlevel;

import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.ConsolePrint;

public class LowLevelAusgabeThread extends Thread{

    private LowLevelBlockingQueueAndManger queue;

    public LowLevelAusgabeThread(LowLevelBlockingQueueAndManger blockingQueue){
        queue=blockingQueue;
    }

    @Override
    public void run(){
        try {
            int number=1;
            PrintMessage message=queue.getMessage();
            while (message.getType()!=PrintType.Final){
                if (message.getType()==PrintType.File){
                    ConsolePrint.printProcessedFile(number,message.getPath());
                }else {
                    ConsolePrint.printProcessedDirectory(number,message.getPath(),message.getData());
                    }
                number++;

            }
            // TODO: Wenn Final Message implementier ist weiter machen
        }catch (InterruptedException e){
            //Exception is ignored but the Thread is ended.
        }

    }
}
