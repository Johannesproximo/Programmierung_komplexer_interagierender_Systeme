package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.highlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;

public class HighlevelHistogramService implements HistogramService {

    public HighlevelHistogramService() {
        // REQUIRED FOR GRADING - DO NOT REMOVE DEFAULT CONSTRUCTOR
        // but you can add code below
    }

    @Override
    public Histogram calculateHistogram(String rootDirectory, String fileExtension) throws HistogramServiceException {

        HistogramThread histogramThread = new HistogramThread(rootDirectory, fileExtension);
        histogramThread.start();
        try {
            histogramThread.join();
        } catch (InterruptedException e) {
            histogramThread.interrupt();
            try {
                histogramThread.join();
            } catch (InterruptedException ex) {}

            throw new HistogramServiceException("MainThread interrupted", e);
        }

        if (histogramThread.isInterrupted()) {
            throw new HistogramServiceException("HistogramThread interrupted");
        }

        Histogram result = histogramThread.getResult();
        if (result == null) {
            throw new HistogramServiceException("Histogram calculation failed, result is null");
        }
        return result;
    }

    @Override
    public String toString() {
        return "HighlevelHistogramService";
    }
}
