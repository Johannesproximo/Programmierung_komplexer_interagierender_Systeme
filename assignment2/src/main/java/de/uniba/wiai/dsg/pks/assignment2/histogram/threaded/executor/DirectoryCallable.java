package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.executor;

import de.uniba.wiai.dsg.pks.assignment.helpers.PrintMessage;
import de.uniba.wiai.dsg.pks.assignment.helpers.PrintType;
import de.uniba.wiai.dsg.pks.assignment.model.DirectoryReturn;
import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;

import de.uniba.wiai.dsg.pks.assignment.helpers.DistributionCalculator;
import net.jcip.annotations.ThreadSafe;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.nio.charset.StandardCharsets;

@ThreadSafe
public class DirectoryCallable implements Callable<DirectoryReturn> {

    private final ArrayBlockingQueue<PrintMessage> printerQueue;
    private final Path directoryPath;
    private final List<Path> subDirectories;
    private final String fileExtension;

    public DirectoryCallable(ArrayBlockingQueue<PrintMessage> printerQueue, Path directoryPath,
                             String fileExtension){
        this.printerQueue = printerQueue;
        this.directoryPath = directoryPath;
        this.subDirectories = new LinkedList<>();
        this.fileExtension = fileExtension;
    }

    @Override
    public DirectoryReturn call() throws HistogramServiceException {

            Histogram directoryHistogram = new Histogram();
            try(DirectoryStream<Path> stream = Files.newDirectoryStream(this.directoryPath)){

                for(Path file : stream){
                    if(Files.isDirectory(file)){
                        this.subDirectories.add(file);
                    }
                    else{
                        if(file.getFileName().toString().endsWith(fileExtension)){
                            try {
                                List<String> linesInFile = Files.readAllLines(file, StandardCharsets.UTF_8);
                                long[] distributionInFile = DistributionCalculator.calculateDistributionInFile(linesInFile);

                                directoryHistogram.updateHistogram(
                                        distributionInFile, 1, 1,
                                        0, linesInFile.size());
                            }catch(IOException exc){
                                System.err.println("IOException when trying to read file: " + file);
                            }
                            printerQueue.put(new PrintMessage(PrintType.File, file, null));
                        }
                        else{
                            directoryHistogram.updateHistogram(
                                    null, 1, 0,
                                    0, 0);
                            printerQueue.put(new PrintMessage(PrintType.File, file, null));
                        }

                    }
                }

                directoryHistogram.updateHistogram(null, 0,
                        0, 1, 0);
                printerQueue.put(new PrintMessage(PrintType.Directory, this.directoryPath, directoryHistogram));
                return new DirectoryReturn(directoryHistogram.copy(), Collections.unmodifiableList(this.subDirectories));

            }
            catch(IOException exc){
                System.err.println("IOException when requesting FileStream for: " + this.directoryPath);
            }
            catch(InterruptedException exc){
                throw new HistogramServiceException("InterruptedException in DirectoryCallable", exc);
            }

            //In case directory couldn't be opened
            return new DirectoryReturn(new Histogram(), new LinkedList<>());
        }

    }

