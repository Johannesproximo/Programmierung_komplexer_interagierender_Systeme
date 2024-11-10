package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.lowlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.ConsolePrint;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.DistributionCalculator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class LowLevelVerzeichnisThread extends Thread {

    private LowLevelBlockingQueueAndManger queue;
    private Path directory;
    private String fileExtension;

    public LowLevelVerzeichnisThread(LowLevelBlockingQueueAndManger blockingQueue, Path path, String fileExtension) {
        directory = path;
        queue = blockingQueue;
    }

    @Override
    public void run() {
        Histogram directoryHistogram = new Histogram();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {

            for (Path file : stream) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException();
                }
                if (file.getFileName().toString().endsWith(fileExtension)) {

                    List<String> linesInFile = Files.readAllLines(file, StandardCharsets.UTF_8);
                    long[] distributionInFile = DistributionCalculator.calculateDistributionInFile(linesInFile);

                    directoryHistogram.updateHistogram(
                            distributionInFile, 1, 1,
                            0, linesInFile.size());

                    queue.fileFinishedMessage(file);
                } else {
                    directoryHistogram.updateHistogram(
                            null, 1, 0,
                            0, 0);
                    queue.fileFinishedMessage(file);
                }
            }

            directoryHistogram.updateHistogram(null, 0,
                    0, 1, 0);
            queue.directoryFinishedMessage(directory, directoryHistogram);
        } catch (IOException | InterruptedException end) {
        }
    }
}
