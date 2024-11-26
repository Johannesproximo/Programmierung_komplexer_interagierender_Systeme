package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.lowlevel;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

public class LowLevelMasterThread extends Thread{
    private Path rootDirectory;
    private String fileExtension;
    private LowLevelDataStorage storage;
    private volatile boolean fehler;

    public LowLevelMasterThread(Path rootDirectoryPath, String fileExtension, LowLevelDataStorage storage){
        this.rootDirectory=rootDirectoryPath;
        this.fileExtension=fileExtension;
        this.storage=storage;
    }
    @Override
    public void run(){
        List<Thread> threads=new ArrayList<>();
        LowLevelAusgabeThread ausgabeThread=new LowLevelAusgabeThread(storage);
        ausgabeThread.start();
        Queue<Path> directoryQueue = new ArrayDeque<>();
        directoryQueue.add(rootDirectory);
        try {
            //Erzeugung und starten aller VerzeichnisThreads
            while(!directoryQueue.isEmpty()){
                //take next directory
                Path currentDirectory = directoryQueue.poll();
                Thread thread=new LowLevelVerzeichnisThread(storage,currentDirectory,fileExtension);
                thread.start();
                threads.add(thread);
                try(DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {

                    for (Path file : stream) {
                        if (Files.isDirectory(file)) {
                            directoryQueue.add(file);
                        }
                    }
                }
                if (Thread.currentThread().isInterrupted()){
                    throw new InterruptedException();
                }
            }

            // warten auf terminierung aller Threads.
            for (Thread thread: threads){
                thread.join();
            }

            //finale Ausgabe
            storage.finalMessage(rootDirectory);
            ausgabeThread.join();

        }catch (InterruptedException | IOException e){
            for (Thread thread: threads){
                thread.interrupt();
            }
            ausgabeThread.interrupt();
            fehler=true;

            // waiting for all created threads are terminated after interruption
            try {
                for (Thread thread: threads){
                    thread.join();
                }
                ausgabeThread.join();
            } catch (InterruptedException ignored) {
                // ignore this interrupt
            }

        }
    }

    public boolean isFehler(){
        return fehler;
    }


}
