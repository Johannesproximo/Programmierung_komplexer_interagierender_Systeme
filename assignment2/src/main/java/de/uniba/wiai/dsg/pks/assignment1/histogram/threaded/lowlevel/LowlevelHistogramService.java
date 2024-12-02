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

		LowLevelMasterThread master=new LowLevelMasterThread(rootDirectoryPath,fileExtension,dataStorage);
		master.start();
		try {
			master.join();
		}catch (InterruptedException e){
			master.interrupt();

			// waiting for termination of Master-Thread after interruption
            try {
                master.join();
            } catch (InterruptedException ignored) {
				//ignore this Interrupt
            }
            throw new HistogramServiceException(e);
		}
		if (master.isFehler()){
			throw new HistogramServiceException("MasterThread returned failure");
		}
		return dataStorage.getCurrentHistogram();
	}

	@Override
	public String toString() {
		return "LowlevelHistogramService";
	}

}
