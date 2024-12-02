package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.stream;

import de.uniba.wiai.dsg.pks.assignment.helpers.DistributionCalculator;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.shared.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.shared.PrintType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.stream.Stream;

public class StreamHistogramService implements HistogramService {

	public StreamHistogramService() {
		// REQUIRED FOR GRADING - DO NOT REMOVE DEFAULT CONSTRUCTOR,
		// but you can add code below
	}

	@Override
	public Histogram calculateHistogram(String rootDirectory, String fileExtension) throws HistogramServiceException {
		Path folder = Paths.get(rootDirectory) ;
		BlockingQueue<PrintMessage> blockingQueue=new LinkedBlockingQueue<>();
		PrintThread printThread=new PrintThread(blockingQueue);
		printThread.start();
		Optional<Histogram> result = Optional.empty();

		try(Stream<Path> streamOfPaths = Files.walk(folder)){
			result= streamOfPaths.filter(Files::isDirectory)
					.parallel()
					.map(f->makeDirectoryIntoHistogram(f,fileExtension,blockingQueue))
					.reduce((h1,h2)-> {if (h1==null){return h2;}h1.add(h2);return h1;});

		}catch (IOException e){
			System.out.println("IO Exeption:"+ e.getMessage());
		}

		blockingQueue.add(new PrintMessage(PrintType.Final,null,null));
		try {
            printThread.join();
        } catch (InterruptedException e) {
			printThread.interrupt();
			try {
				printThread.join();
			} catch (InterruptedException ignored) {}
			throw new HistogramServiceException("Histogram service was interrupted");
		}
		return result.orElse(new Histogram());
		}

	private Histogram makeDirectoryIntoHistogram(Path directory,String fileExtension, BlockingQueue<PrintMessage> blockingQueue){
		if(Thread.currentThread().isInterrupted()){
			return null;
		}
		Optional<Histogram> result = Optional.empty();
		long files=0;

		try(Stream<Path> streamOfPaths = Files.walk(directory,0)){
			List<Path> list=streamOfPaths.filter(f->!Thread.currentThread().isInterrupted())
					.filter(f->!Files.isDirectory(f))
					.parallel().toList();
			files=list.size();
			result=list.stream()
					.filter(f->!Thread.currentThread().isInterrupted())
					.parallel()
					//.filter(f->f.getFileName().toString().endsWith(fileExtension))
					.map(f->makeFileIntoHistogram(f,fileExtension,blockingQueue))
					.reduce((h1,h2)-> {if (h1==null){return h2;}h1.add(h2);return h1;});
		}
		catch (IOException e){
			System.out.println("IO Exeption:"+ e.getMessage());
		}


		Histogram histogram=result.orElse(new Histogram());
		histogram.setDirectories(1);
		histogram.setFiles(files);

		blockingQueue.add(new PrintMessage(PrintType.Directory,directory,histogram.copy()));
		return histogram;
	}

	private Histogram makeFileIntoHistogram(Path file,String fileExtension, BlockingQueue<PrintMessage> blockingQueue){
		Histogram result=null;
		if(Thread.currentThread().isInterrupted()){
			return null;
		}
		if (file.getFileName().toString().endsWith(fileExtension)) {
			result = new Histogram();
			try {
				List<String> linesInFile = Files.readAllLines(file, StandardCharsets.UTF_8);
				long[] distributionInFile = DistributionCalculator.calculateDistributionInFile(linesInFile);
				result = new Histogram(distributionInFile, linesInFile.size(), 0,
						1, 0);
			} catch (IOException e) {
				System.out.println("IO Exeption:" + e.getMessage());
			} catch (InterruptedException e) {

			}
		}
		blockingQueue.add(new PrintMessage(PrintType.File,file,null));
        return result;
	}

	@Override
	public String toString() {
		return "StreamHistogramService";
	}

}
