package de.uniba.wiai.dsg.pks.assignment1.histogram.sequential;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment.shared.Helper;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Objects;

import static de.uniba.wiai.dsg.pks.assignment.shared.Helper.scanDirectoryTree;

public class SequentialHistogramService implements HistogramService {

	public SequentialHistogramService() {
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

		if( Files.notExists(rootDirectoryPath) || !Files.isDirectory(rootDirectoryPath) ){
			throw new HistogramServiceException("Root directory does not exist or is not a directory: " + rootDirectory);
		}

		Histogram Finalhistogram = new Histogram();

		Histogram histogram = scanDirectoryTree(rootDirectory, fileExtension);

		// Addieren der Histogramme
		return Finalhistogram;

		// throw new UnsupportedOperationException("Implement here");
	}

	@Override
	public String toString() {
		return "SequentialHistogramService";
	}
}
