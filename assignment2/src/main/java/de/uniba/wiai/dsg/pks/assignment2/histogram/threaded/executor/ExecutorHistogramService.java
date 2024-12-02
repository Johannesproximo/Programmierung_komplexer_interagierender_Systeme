package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.executor;

import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import net.jcip.annotations.ThreadSafe;


import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.concurrent.*;

@ThreadSafe
public class ExecutorHistogramService implements HistogramService {

	public ExecutorHistogramService() {
		// REQUIRED FOR GRADING - DO NOT REMOVE DEFAULT CONSTRUCTOR
		// but you can add code below
	}

	@Override
	public Histogram calculateHistogram(String rootDirectory, String fileExtension) throws HistogramServiceException {

		if(rootDirectory == null){
			throw new HistogramServiceException("Root-directory mustn't be null");
		}
		if(fileExtension == null){
			throw new HistogramServiceException("File-Extension mustn't be null");
		}

		ExecutorService cachedPoolForAll = Executors.newCachedThreadPool();
		ArrayBlockingQueue<PrintMessage> printerQueue = new ArrayBlockingQueue<>(30, true);
		PrinterRunnable printerRunnable = new PrinterRunnable(printerQueue);

		try{

			Path rootDirectoryPath = Paths.get(rootDirectory);
			if(!Files.isDirectory(rootDirectoryPath)){
				throw new HistogramServiceException("Root-directory does not exist");
			}

			cachedPoolForAll.submit(printerRunnable);
			MasterCallable masterCallable = new MasterCallable(cachedPoolForAll, printerQueue, rootDirectoryPath, fileExtension);
			Future<Histogram> futureHistogram = cachedPoolForAll.submit(masterCallable);
			Histogram generalHistogram = futureHistogram.get();

			// signal printerRunnable to stop
			printerQueue.put(new PrintMessage(PrintType.Final, null, null));
			shutdownAndAwaitTermination(cachedPoolForAll);
			return generalHistogram;

		}
		catch(InvalidPathException exc){
			shutdownAndAwaitTermination(cachedPoolForAll);
			throw new HistogramServiceException("Invalid path for root-directory given", exc);
		}
		catch(InterruptedException exc){
			shutdownAndAwaitTermination(cachedPoolForAll);
			throw new HistogramServiceException("Interrupted-Exception received", exc);
		}
		catch(ExecutionException exc){
			shutdownAndAwaitTermination(cachedPoolForAll);
			throw new HistogramServiceException("Master-Callable aborted before retrieving future", exc);
		}


	}

	void shutdownAndAwaitTermination(ExecutorService pool) {
		pool.shutdown(); // Disable new tasks from being submitted
		try {
			// Wait a while for existing tasks to terminate
			if (!pool.awaitTermination(200, TimeUnit.MILLISECONDS)) {
				pool.shutdownNow(); // Cancel currently executing tasks
				// Wait a while for tasks to respond to being cancelled
				if (!pool.awaitTermination(200, TimeUnit.MILLISECONDS))
					System.err.println("Pool did not terminate");
			}
		} catch (InterruptedException ie) {
			// (Re-)Cancel if current thread also interrupted
			pool.shutdownNow();
			// Preserve interrupt status
			Thread.currentThread().interrupt();
		}
	}

	@Override
	public String toString() {
		return "ExecutorHistogramService";
	}

}
