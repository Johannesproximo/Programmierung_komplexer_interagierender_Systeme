package de.uniba.wiai.dsg.pks.assignment.shared;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class Helper {


    public int Zahlen() {
    }


    public static Histogram scanDirectoryTree(String DIRECTORY_PATH, String FILE_EXTENSION_STRING) throws HistogramServiceException {
        Histogram histogram = new Histogram();
        histogram.incrementFiles();

        Path folder = Paths.get(DIRECTORY_PATH);
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            for (Path path : stream) {
                if (Files.isDirectory(path)) {
                    // Start new scanDirectoryTree
                    Histogram histogramRecursiv = new Histogram();
                    histogramRecursiv = scanDirectoryTree(path.toString(), FILE_EXTENSION_STRING);
                    // Addieren der Histogramme

                } else if (Files.isRegularFile(path)) {
                    if (path.getFileName().toString().endsWith(FILE_EXTENSION_STRING)) {
                        List<String> lines = Files.readAllLines(path,
                                StandardCharsets.UTF_8);
                        // TODO Processlines
                    }
                }
            }
        } catch (IOException e) {
            throw new HistogramServiceException("Error in scan Directory" + e);
        }
        return histogram;
    }

}
