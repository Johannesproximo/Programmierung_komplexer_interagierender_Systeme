package de.uniba.wiai.dsg.pks.assignment1.histogram.sequential;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.ConsolePrint;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.DistributionCalculator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.List;

public class SequentialHistogramService implements HistogramService {

	public SequentialHistogramService() {
		// REQUIRED FOR GRADING - DO NOT REMOVE DEFAULT CONSTRUCTOR
		// but you can add code below
	}

	@Override
	public Histogram calculateHistogram(String rootDirectory, String fileExtension) throws HistogramServiceException {

		Histogram generalHistogram = new Histogram();
		Queue<Path> directoryQueue = new ArrayDeque<>();
		Path rootFolder = Paths.get(rootDirectory);
		directoryQueue.add(rootFolder);
		long commandLineNumber = 1;

		while(!directoryQueue.isEmpty()){
			//take next directory
			Path currentDirectory = directoryQueue.poll();
			Histogram directoryHistogram = new Histogram();


			try(DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)){

				//update number of processed directories
				long oldDirectoriesValue = generalHistogram.getDirectories();
				generalHistogram.setDirectories(++oldDirectoriesValue);

				for(Path file : stream){
					if(Files.isDirectory(file)){
						directoryQueue.add(file);
					}
					else{
						if(file.getFileName().toString().endsWith(fileExtension)){
							List<String> linesInFile = Files.readAllLines(file, StandardCharsets.UTF_8);

							long[] distributionInFile = DistributionCalculator.calculateDistributionInFile(linesInFile);

							directoryHistogram.updateHistogram(
									distributionInFile, 1, 1,
									0, linesInFile.size());
							ConsolePrint.printProcessedFile(commandLineNumber++, file);
						}
						else{
							directoryHistogram.updateHistogram(
									null, 1, 0,
									0, 0);
							ConsolePrint.printProcessedFile(commandLineNumber++, file);
						}

					}
				}

				ConsolePrint.printProcessedDirectory(commandLineNumber++, currentDirectory, directoryHistogram);

				directoryHistogram.updateHistogram(null, 0,
						0, 1, 0);
				generalHistogram.add(directoryHistogram);

			}
			catch(IOException exc){
				exc.printStackTrace();
			}
		}

		return generalHistogram;
	}

	@Override
	public String toString() {
		return "SequentialHistogramService";
	}
}
