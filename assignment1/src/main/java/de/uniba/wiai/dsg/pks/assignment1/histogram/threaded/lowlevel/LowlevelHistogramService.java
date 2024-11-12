package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.lowlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.*;

public class LowlevelHistogramService implements HistogramService {

	public LowlevelHistogramService() {
		// REQUIRED FOR GRADING - DO NOT REMOVE DEFAULT CONSTRUCTOR
		// but you can add code below
	}

	@Override
	public Histogram calculateHistogram(String rootDirectory, String fileExtension) throws HistogramServiceException {

		Objects.requireNonNull(rootDirectory, "Root directory should not be null");
		Objects.requireNonNull(fileExtension, "File extension should not be null");

		Path rootDirectoryPath;


		try{
			rootDirectoryPath = Path.of(rootDirectory);
		}catch (InvalidPathException e){
			throw new HistogramServiceException("Invalid root directory path: " + rootDirectory, e);
		}

		if(Files.notExists(rootDirectoryPath) || !Files.isDirectory(rootDirectoryPath) ){
			throw new HistogramServiceException("Root directory does not exist or is not a directory: " + rootDirectory);
		}
		LowLevelDataStorage dataStorage=new LowLevelDataStorage();
		List<Thread> threads=new ArrayList<>();
		LowLevelAusgabeThread ausgabeThread=new LowLevelAusgabeThread(dataStorage);
		ausgabeThread.start();
		Queue<Path> directoryQueue = new ArrayDeque<>();
		directoryQueue.add(rootDirectoryPath);
		try {
			//Erzeugung und starten aller VerzeichnisThreads
			while(!directoryQueue.isEmpty()){
				//take next directory
				Path currentDirectory = directoryQueue.poll();
				Thread thread=new LowLevelVerzeichnisThread(dataStorage,currentDirectory,fileExtension);
				thread.start();
				threads.add(thread);
				try(DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {

					for (Path file : stream) {
						if (Files.isDirectory(file)) {
							directoryQueue.add(file);
						}
					}
				}catch(IOException exc){
					throw new HistogramServiceException(exc);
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
			dataStorage.finalMessage(rootDirectoryPath);
			ausgabeThread.join();

			//get Histogram
			return dataStorage.getCurrentHistogram();


		}catch (InterruptedException e){
			for (Thread thread: threads){
				thread.interrupt();
			}
			ausgabeThread.interrupt();
			throw new HistogramServiceException(e);
		}
	}

	@Override
	public String toString() {
		return "LowlevelHistogramService";
	}

}
