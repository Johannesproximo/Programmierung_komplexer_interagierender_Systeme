package de.uniba.wiai.dsg.pks.assignment.model;

import de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.executor.DirectoryCallable;
import net.jcip.annotations.Immutable;

import java.nio.file.Path;
import java.util.List;

@Immutable
public class DirectoryReturn {

    private final Histogram returnedHistogram;
    private final Path directoryPath;
    private final List<Path> returnedSubDirectories;

    public DirectoryReturn(Histogram histogramToReturn, Path directoryPath, List<Path> subDirectoriesToReturn){
        this.returnedHistogram = histogramToReturn;
        this.directoryPath = directoryPath;
        this.returnedSubDirectories = subDirectoriesToReturn;
    }

    public Histogram getReturnedHistogram() {
        return returnedHistogram;
    }
    public Path getDirectoryPath() {return directoryPath;}
    public List<Path> getReturnedSubDirectories() {
        return returnedSubDirectories;
    }

}
