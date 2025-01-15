package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.helpers.DistributionCalculator;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.BlockingQueue;

import static de.uniba.wiai.dsg.pks.assignment.helpers.ConsolePrint.printProcessedDirectory;


@ThreadSafe
public class HighlevelDirectoryThread extends Thread {
    private final Path currentDirectory;
    private final String fileExtension;
    private final HighlevelHistogramService highlevelHistogramService;


    public HighlevelDirectoryThread(Path currentDirectory, String fileExtension, HighlevelHistogramService highlevelHistogramService) {
        this.currentDirectory = currentDirectory;
        this.fileExtension = fileExtension;
        this.highlevelHistogramService = highlevelHistogramService;
    }

    @Override
    public void run() {
        Histogram directoryHistogram = new Histogram();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
            for (Path file : stream) {

                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException("HighlevelDirectoryThread: Interrupted while analysing Directory " + currentDirectory);
                }

                if (Files.isDirectory(file)) {
                    continue;
                }

                if (file.getFileName().toString().endsWith(fileExtension)) {
                    List<String> linesInFile = Files.readAllLines(file, StandardCharsets.UTF_8);
                    long[] distributionInFile = DistributionCalculator.calculateDistributionInFile(linesInFile);

                    directoryHistogram.updateHistogram(
                            distributionInFile, 1, 1,
                            0, linesInFile.size());
                    highlevelHistogramService.printToConsole(PrintType.File, file, null);

                } else {
                    directoryHistogram.updateHistogram(
                            null, 1, 0,
                            0, 0);
                    highlevelHistogramService.printToConsole(PrintType.File, file, null);
                }

            }
            directoryHistogram.updateHistogram(null, 0,
                    0, 1, 0);
            highlevelHistogramService.addHistogramAndPrintToConsoleThreadSave(PrintType.Directory, currentDirectory, directoryHistogram);

        } catch (IOException e) {
            Thread.currentThread().interrupt();
            System.err.println("HighlevelDirectoryThread: IOExeption while analysing Directory " + currentDirectory + ": " + e );

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("HighlevelDirectoryThread: Interrupted while analysing Directory " + currentDirectory + ": " + e );
        }
    }
}
