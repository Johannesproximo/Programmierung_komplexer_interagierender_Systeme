package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.lowlevel;

import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.ConsolePrint;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.PrintType;

public class LowLevelAusgabeThread extends Thread{

    private LowLevelDataStorage dataStorage;

    public LowLevelAusgabeThread(LowLevelDataStorage blockingQueue){
        dataStorage =blockingQueue;
    }

    @Override
    public void run(){
        try {
            int number=1;
            PrintMessage message= dataStorage.getMessage();
            while (message.getType()!= PrintType.Final){
                if (message.getType()==PrintType.File){
                    ConsolePrint.printProcessedFile(number,message.getPath());
                }else {
                    ConsolePrint.printProcessedDirectory(number,message.getPath(),message.getData());
                    }
                number++;
                message= dataStorage.getMessage();

            }
        }catch (InterruptedException e){
            //Exception is ignored but the Thread is ended.
        }

    }
}
