package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.ConsolePrint;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.DistributionCalculator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Objects;
import java.util.Queue;

public class HighlevelHistogramService implements HistogramService {

	public HighlevelHistogramService() {
		// REQUIRED FOR GRADING - DO NOT REMOVE DEFAULT CONSTRUCTOR
		// but you can add code below
	}

	@Override
	public Histogram calculateHistogram(String rootDirectory, String fileExtension) throws HistogramServiceException {
		// TODO Create new Thread for CalculateHistogram (Handle Interruption)
		// TODO Create new Thread for ConsolePrint (Handle Interruption)
		// Validate input
		Objects.requireNonNull(rootDirectory, "Root directory should not be null");
		Objects.requireNonNull(fileExtension, "File extension should not be null");

		Path rootFolder;
		try{
			rootFolder = Path.of(rootDirectory);
		}catch (InvalidPathException e){
			throw new HistogramServiceException("Invalid root directory path: " + rootDirectory, e);
		}

		if(Files.notExists(rootFolder) || !Files.isDirectory(rootFolder) ){
			throw new HistogramServiceException("Root directory does not exist or is not a directory: " + rootDirectory);
		}

		Histogram generalHistogram = new Histogram(); // TODO Synchronised Data Structure generalHistogram
		Queue<Path> directoryQueue = new ArrayDeque<>(); // TODO Synchronised Data Structure directoryQueue
		directoryQueue.add(rootFolder); // TODO Synchronised Data Structure directoryQueue
		long commandLineNumber = 1; // TODO Synchronised Data Structure commandLineNumber

		while(!directoryQueue.isEmpty()){ // TODO Synchronised Data Structure directoryQueue

			// TODO Create own Thread for Directory Scan (Handle Interruption)
			//take next directory
			Path currentDirectory = directoryQueue.poll();
			Histogram directoryHistogram = new Histogram();

			try(DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)){

				for(Path file : stream){
					if(Files.isDirectory(file)){
						directoryQueue.add(file); // TODO Synchronised Data Structure directoryQueue
					}
					else{
						if(file.getFileName().toString().endsWith(fileExtension)){

							List<String> linesInFile = Files.readAllLines(file, StandardCharsets.UTF_8);
							long[] distributionInFile = DistributionCalculator.calculateDistributionInFile(linesInFile);

							directoryHistogram.updateHistogram(
									distributionInFile, 1, 1,
									0, linesInFile.size());

							ConsolePrint.printProcessedFile(commandLineNumber++, file); // TODO Trigger Thread ConsolePrint !? from Thread Directory Scan
						}
						else{
							directoryHistogram.updateHistogram(
									null, 1, 0,
									0, 0);
							ConsolePrint.printProcessedFile(commandLineNumber++, file); // TODO Trigger Thread ConsolePrint !? from Thread Directory Scan
						}

					}
				}

				directoryHistogram.updateHistogram(null, 0,
						0, 1, 0);

				// TODO the follow Funktions need to be in sequential order Triggerd from Thread Directory Scan
				generalHistogram.add(directoryHistogram); 	// TODO Synchronised Data Structure generalHistogram !? from Thread Directory Scan
				ConsolePrint.printProcessedDirectory(commandLineNumber++, currentDirectory, generalHistogram); // TODO Trigger Thread ConsolePrint !? from Thread Directory Scan
				// TODO ENDE Directory Scan
			}
			catch(IOException | InterruptedException exc){
				throw new HistogramServiceException(exc);
			}

		}

		return generalHistogram;
	}

	@Override
	public String toString() {
		return "HighlevelHistogramService";
	}
}
