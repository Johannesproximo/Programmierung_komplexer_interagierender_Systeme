package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.lowlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.DistributionCalculator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class LowLevelVerzeichnisThread extends Thread {

    private LowLevelDataStorage dataStorage;
    private Path directory;
    private String fileExtension;

    public LowLevelVerzeichnisThread(LowLevelDataStorage dataStorage, Path path, String fileExtension) {
        this.directory = path;
        this.dataStorage = dataStorage;
        this.fileExtension=fileExtension;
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

                    dataStorage.fileFinishedMessage(file);
                } else if(!Files.isDirectory(file)){
                    directoryHistogram.updateHistogram(
                            null, 1, 0,
                            0, 0);
                    dataStorage.fileFinishedMessage(file);
                }
            }

            directoryHistogram.updateHistogram(null, 0,
                    0, 1, 0);
            dataStorage.directoryFinishedMessage(directory, directoryHistogram);
        } catch (IOException | InterruptedException end) {
        }
    }
}
