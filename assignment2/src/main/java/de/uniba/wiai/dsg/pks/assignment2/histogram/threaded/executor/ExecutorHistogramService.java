package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.executor;

import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;


import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.*;


public class ExecutorHistogramService implements HistogramService {

	public ExecutorHistogramService() {
		// REQUIRED FOR GRADING - DO NOT REMOVE DEFAULT CONSTRUCTOR
		// but you can add code below
	}

	@Override
	public Histogram calculateHistogram(String rootDirectory, String fileExtension) throws HistogramServiceException {

		ExecutorService cachedPoolForAll = Executors.newCachedThreadPool();

		try{
			Path rootDirectoryPath = Paths.get(rootDirectory);


			ArrayBlockingQueue<PrintMessage> printerQueue = new ArrayBlockingQueue<>(30, true);
			PrinterRunnable printerRunnable = new PrinterRunnable(printerQueue);
			cachedPoolForAll.submit(printerRunnable);

			MasterCallable masterCallable = new MasterCallable(cachedPoolForAll, printerQueue, rootDirectoryPath, fileExtension);
			Future<Histogram> futureHistogram = cachedPoolForAll.submit(masterCallable);

			Histogram generalHistogram = futureHistogram.get();

			printerQueue.put(new PrintMessage(PrintType.Final, null, null));
			cachedPoolForAll.shutdownNow();
			if(!cachedPoolForAll.isTerminated()){
				shutdownAndAwaitTermination(cachedPoolForAll);
			}
			return generalHistogram;

		}
		catch(InvalidPathException exc){
			shutdownAndAwaitTermination(cachedPoolForAll);
			throw new HistogramServiceException(exc);
		}
		catch(InterruptedException exc){
			shutdownAndAwaitTermination(cachedPoolForAll);
			throw new HistogramServiceException(exc);
		}
		catch(ExecutionException exc){
			shutdownAndAwaitTermination(cachedPoolForAll);
			throw new HistogramServiceException(exc);
		}


	}

	void shutdownAndAwaitTermination(ExecutorService pool) {
		pool.shutdown(); // Disable new tasks from being submitted
		try {
			// Wait a while for existing tasks to terminate
			if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
				pool.shutdownNow(); // Cancel currently executing tasks
				// Wait a while for tasks to respond to being cancelled
				if (!pool.awaitTermination(10, TimeUnit.SECONDS))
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
