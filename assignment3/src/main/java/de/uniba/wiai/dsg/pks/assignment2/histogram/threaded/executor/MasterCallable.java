package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.executor;

import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import de.uniba.wiai.dsg.pks.assignment.model.DirectoryReturn;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import net.jcip.annotations.ThreadSafe;

import java.nio.file.Path;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.*;

@ThreadSafe
public class MasterCallable implements Callable<Histogram> {

    private final ExecutorService executorService;
    private final ArrayBlockingQueue<PrintMessage> printerQueue;
    private final Path rootDirectory;
    private final String fileExtension;
    private final Histogram generalHistogram;


    public MasterCallable(ExecutorService executorService, ArrayBlockingQueue<PrintMessage> printerQueue, Path rootDirectory, String fileExtension){
        this.executorService = executorService;
        this.printerQueue = printerQueue;
        this.rootDirectory = rootDirectory;
        this.fileExtension = fileExtension;
        this.generalHistogram = new Histogram();
    }

    public Histogram call() throws HistogramServiceException {
        // Variable represents exact number of non-retrieved futures
        int hasNotReturned = 0;

        // List that holds futures of all submitted callables
        List<Future<DirectoryReturn>> directoryReturns = new LinkedList<>();
        // Start with the root-directory
        Future<DirectoryReturn> rootDirectoryReturn = this.executorService.
                submit(new DirectoryCallable(this.printerQueue, this.rootDirectory, this.fileExtension));
        directoryReturns.add(rootDirectoryReturn);
        hasNotReturned++;

        while(hasNotReturned != 0){
            // Iterate over all non-retrieved futures, until one that is ready-to-read is found
            for(int i = 0; i < directoryReturns.size(); i++){
                Future<DirectoryReturn> futureNotReturned = directoryReturns.get(i);
                try {
                    if (futureNotReturned.isDone()) {
                        DirectoryReturn directoryReturn = futureNotReturned.get();
                        directoryReturns.remove(i);
                        // get histogram of that directory
                        this.generalHistogram.add(directoryReturn.getReturnedHistogram());
                        printerQueue.put(new PrintMessage(PrintType.Directory, directoryReturn.getDirectoryPath(), this.generalHistogram.copy()));
                        // for all subdirectories in that directory, create a callable and add the corresponding future to the list
                        for (Path foundDirectory : directoryReturn.getReturnedSubDirectories()) {
                            Future<DirectoryReturn> futureDirectoryReturn =
                                    this.executorService.submit(new DirectoryCallable(this.printerQueue, foundDirectory, this.fileExtension));
                            directoryReturns.add(futureDirectoryReturn);
                            hasNotReturned++;
                        }
                        hasNotReturned--;
                    }
                }
                catch(ExecutionException exc){
                    throw new HistogramServiceException("Exception thrown by DirectoryCallable", exc);
                }
                catch(InterruptedException exc){
                    throw new HistogramServiceException(exc);
                }
            }
        }

        return generalHistogram;

    }


}
