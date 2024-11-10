package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.DistributionCalculator;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.PrintType;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.BlockingQueue;


@ThreadSafe
public class DirectoryThread extends Thread {
    @GuardedBy(value = "BlockingQueue")
    private final BlockingQueue<Object> printQueue;

    @GuardedBy(value = "final")
    private final Path currentDirectory;
    @GuardedBy(value = "final")
    private final String fileExtension;


    private final Histogram directoryHistogram = new Histogram();


    public DirectoryThread(BlockingQueue<Object> printQueue, Path currentDirectory, String fileExtension) {
        super("DictionaryThread");

        this.printQueue = printQueue;

        this.currentDirectory = currentDirectory;
        this.fileExtension = fileExtension;
    }

    @Override
    public void run() {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
            for (Path file : stream) {
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
                if (Files.isDirectory(file)) {
                    directoryHistogram.updateHistogram(null, 0,
                            0, 1, 0);

                    PrintMessage messageParameter = new PrintMessage(PrintType.File, file, null);
                    printQueue.put(messageParameter);
                } else {
                    if (file.getFileName().toString().endsWith(fileExtension)) {

                        List<String> linesInFile = Files.readAllLines(file, StandardCharsets.UTF_8);
                        long[] distributionInFile = DistributionCalculator.calculateDistributionInFile(linesInFile);

                        directoryHistogram.updateHistogram(
                                distributionInFile, 1, 1,
                                0, linesInFile.size());

                        PrintMessage messageParameter = new PrintMessage(PrintType.File, file, null);
                        printQueue.put(messageParameter);
                    } else {
                        directoryHistogram.updateHistogram(
                                null, 1, 0,
                                0, 0);

                        PrintMessage messageParameter = new PrintMessage(PrintType.File, file, null);
                        printQueue.put(messageParameter);
                    }
                }
            }
            directoryHistogram.updateHistogram(null, 0,
                    0, 1, 0);

            PrintMessage messageParameter = new PrintMessage(PrintType.Directory, currentDirectory, directoryHistogram);
            printQueue.put(messageParameter);

        } catch (IOException | InterruptedException exc) {
            Thread.currentThread().interrupt();
        }
    }
}
