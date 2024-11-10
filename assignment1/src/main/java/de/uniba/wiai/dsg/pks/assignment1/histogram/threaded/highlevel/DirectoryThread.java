package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment1.histogram.shared.DistributionCalculator;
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
    @GuardedBy(value="BlockingQueue")
    private final BlockingQueue<Path> directoryQueue;
    @GuardedBy(value="BlockingQueue")
    private final BlockingQueue<Object> printQueue;

    @GuardedBy(value="final")
    private final Path currentDirectory;
    @GuardedBy(value="final")
    private final String fileExtension;

    @GuardedBy(value="final")
    private final Histogram directoryHistogram = new Histogram();



    public DirectoryThread(BlockingQueue<Path> directoryQueue, BlockingQueue<Object> printQueue, Path currentDirectory, String fileExtension) {
        super("DictionaryThread");

        this.directoryQueue = directoryQueue;
        this.printQueue = printQueue;

        this.currentDirectory = currentDirectory;
        this.fileExtension = fileExtension;
    }

    @Override
    public void run() {
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
                for (Path file : stream) {
                    if( Thread.currentThread().isInterrupted() ){
                        return;
                    }
                    if (Files.isDirectory(file)) {
                        directoryQueue.put(file);
                    } else {
                        if (file.getFileName().toString().endsWith(fileExtension)) {

                            List<String> linesInFile = Files.readAllLines(file, StandardCharsets.UTF_8);
                            long[] distributionInFile = DistributionCalculator.calculateDistributionInFile(linesInFile);

                            directoryHistogram.updateHistogram(
                                    distributionInFile, 1, 1,
                                    0, linesInFile.size());

                            Object[] temp = {"file", file};
                            printQueue.put(temp);
                        } else {
                            directoryHistogram.updateHistogram(
                                    null, 1, 0,
                                    0, 0);

                            Object[] temp = {"file", file};
                            printQueue.put(temp);
                        }
                    }
                }
                directoryHistogram.updateHistogram(null, 0,
                        0, 1, 0);
                Object[] temp = {"directory", currentDirectory, directoryHistogram};
                printQueue.put(temp);

            } catch (IOException | InterruptedException exc) {
                Thread.currentThread().interrupt();
            }
        }
}
