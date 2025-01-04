package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.forkjoin;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment.helpers.DistributionCalculator;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.RecursiveTask;

@ThreadSafe
public class ForkJoinDirectoryTaskRecursive extends RecursiveTask<Histogram> {
    @GuardedBy(value="BlockingQueue")
    private final transient BlockingQueue<PrintMessage> consolePrintQueue;
    @GuardedBy(value="final")
    private final transient Path currentDirectory;
    @GuardedBy(value="final")
    private final String fileExtension;
    @GuardedBy(value="final")
    private final Histogram currentHistogram = new Histogram();


    public ForkJoinDirectoryTaskRecursive(Path currentDirectory, String fileExtension, BlockingQueue<PrintMessage> consolePrintQueue) {
        this.currentDirectory = currentDirectory;
        this.fileExtension = fileExtension;
        this.consolePrintQueue = consolePrintQueue;
    }

    @Override
    protected Histogram compute() {
        try {
            LinkedList<ForkJoinDirectoryTaskRecursive> rekursiveTasks = getRekursiveTasksOutOfCurrentDirectory();

            if (rekursiveTasks.isEmpty()) {
                return getHistogram();
            } else {
                invokeAll(rekursiveTasks);

                for (ForkJoinDirectoryTaskRecursive rekursiveTask : rekursiveTasks) {
                    if (Thread.currentThread().isInterrupted()) {
                        for(ForkJoinDirectoryTaskRecursive cancelTask : rekursiveTasks){
                            cancelTask.cancel(true);
                        }
                        throw new HistogramServiceException("Interrupted");
                    }

                    try {
                        currentHistogram.add(rekursiveTask.join());
                    } catch (RuntimeException e) {
                        throw new HistogramServiceException("Error while joining results", e);
                    }
                }
                return getHistogram();
            }

        } catch (HistogramServiceException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Exception in RecursiveTask" + e);
        }
    }

    private LinkedList<ForkJoinDirectoryTaskRecursive> getRekursiveTasksOutOfCurrentDirectory() throws HistogramServiceException {
        LinkedList<ForkJoinDirectoryTaskRecursive> rekursiveTasks = new LinkedList<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDirectory)) {
            for (Path file : stream) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException();
                }

                if (Files.isDirectory(file)) {
                    rekursiveTasks.add(new ForkJoinDirectoryTaskRecursive(file, fileExtension, consolePrintQueue));
                    continue;
                }


                if (file.getFileName().toString().endsWith(fileExtension)) {
                    // Process File, which has required fileExtension
                    List<String> linesInFile = Files.readAllLines(file, StandardCharsets.UTF_8);
                    long[] distributionInFile = DistributionCalculator.calculateDistributionInFile(linesInFile);

                    // update Histogram -> with distribution from processed file with fileExtension
                    currentHistogram.updateHistogram(
                            distributionInFile, 1, 1,
                            0, linesInFile.size());

                    PrintMessage messageParameter = new PrintMessage(PrintType.File, file, null);
                    consolePrintQueue.put(messageParameter);
                } else {
                    // update Histogram -> fileExtension was not present
                    currentHistogram.updateHistogram(
                            null, 1, 0,
                            0, 0);

                    PrintMessage messageParameter = new PrintMessage(PrintType.File, file, null);
                    consolePrintQueue.put(messageParameter);
                }

            }
            // update Histogram -> processed directory
            currentHistogram.updateHistogram(null, 0,
                    0, 1, 0);

            PrintMessage messageParameter = new PrintMessage(PrintType.Directory, currentDirectory, currentHistogram);
            consolePrintQueue.put(messageParameter);

        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new HistogramServiceException("Interruption by task search in current directory" + e);
        }
        return rekursiveTasks;
    }

    private Histogram getHistogram(){
        Histogram copyHistogram = new Histogram();
        copyHistogram.add(currentHistogram);
        return copyHistogram;
    }
}
