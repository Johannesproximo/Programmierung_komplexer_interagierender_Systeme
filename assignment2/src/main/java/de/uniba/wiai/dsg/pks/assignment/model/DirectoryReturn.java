package de.uniba.wiai.dsg.pks.assignment.model;

import de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.executor.DirectoryCallable;

import java.nio.file.Path;
import java.util.List;

public class DirectoryReturn {

    private final Histogram returnedHistogram;
    private final List<Path> returnedSubDirectories;

    public DirectoryReturn(Histogram histogramToReturn, List<Path> subDirectoriesToReturn){
        this.returnedHistogram = histogramToReturn;
        this.returnedSubDirectories = subDirectoriesToReturn;
    }

    public Histogram getReturnedHistogram() {
        return returnedHistogram;
    }

    public List<Path> getReturnedSubDirectories() {
        return returnedSubDirectories;
    }

}
