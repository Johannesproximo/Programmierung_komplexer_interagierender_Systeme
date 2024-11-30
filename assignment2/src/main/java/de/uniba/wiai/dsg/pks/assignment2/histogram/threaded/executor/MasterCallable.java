package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.executor;

import de.uniba.wiai.dsg.pks.assignment.model.DirectoryReturn;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;

import java.nio.file.Path;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;

public class MasterCallable implements Callable<Histogram> {

    private final ExecutorService executorService;
    private final ArrayBlockingQueue printerQueue;
    private final Path rootDirectory;
    private final String fileExtension;
    private final Histogram generalHistogram;


    public MasterCallable(ExecutorService executorService, ArrayBlockingQueue printerQueue, Path rootDirectory, String fileExtension){
        this.executorService = executorService;
        this.printerQueue = printerQueue;
        this.rootDirectory = rootDirectory;
        this.fileExtension = fileExtension;
        this.generalHistogram = new Histogram();
    }

    public Histogram call() throws HistogramServiceException {
        int hasNotReturned = 0;
        List<Future<DirectoryReturn>> directoryReturns = new LinkedList<>();
        Future<DirectoryReturn> rootDirectoryReturn = this.executorService.submit(new DirectoryCallable(this.printerQueue, this.rootDirectory, this.fileExtension));
        directoryReturns.add(rootDirectoryReturn);
        hasNotReturned++;

        while(hasNotReturned != 0){
            for(int i = 0; i < directoryReturns.size(); i++){
                Future<DirectoryReturn> futureNotReturned = directoryReturns.get(i);
                try {
                    if (futureNotReturned.isDone()) {
                        DirectoryReturn directoryReturn = futureNotReturned.get();
                        directoryReturns.remove(i);
                        this.generalHistogram.add(directoryReturn.getReturnedHistogram());
                        for (Path foundDirectory : directoryReturn.getReturnedSubDirectories()) {
                            Future<DirectoryReturn> futureDirectoryReturn =
                                    this.executorService.submit(new DirectoryCallable(this.printerQueue, foundDirectory, this.fileExtension));
                            directoryReturns.add(futureDirectoryReturn);
                            hasNotReturned++;
                        }
                        hasNotReturned--;
                    }
                }
                catch(InterruptedException | ExecutionException exc){
                    throw new HistogramServiceException(exc);
                }
            }
        }

        return generalHistogram;

    }


}
