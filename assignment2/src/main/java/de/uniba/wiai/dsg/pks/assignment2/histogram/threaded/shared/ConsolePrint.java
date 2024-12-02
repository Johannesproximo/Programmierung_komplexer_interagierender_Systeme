package de.uniba.wiai.dsg.pks.assignment2.histogram.threaded.shared;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;

import java.nio.file.Path;

public class ConsolePrint {

    public static void printProcessedFile(long lineNumber, Path filePath){
        System.out.format("N:%d - File %s finished!\n", lineNumber, filePath.toString());
    }

    public static void printProcessedDirectory(long lineNumber, Path directoryPath, Histogram histogram){
        System.out.format("N:%d\tDirectory %s finished\n\t\t[distr=%s,\n\t\t lines=%d, files=%d, processedFiles=%d, directories=%d]\n",
                lineNumber,
                directoryPath,
                convertArrayToString(histogram.getDistribution()),
                histogram.getLines(),
                histogram.getFiles(),
                histogram.getProcessedFiles(),
                histogram.getDirectories());
    }

    private static String convertArrayToString(long []longArray){
        String arrayAsString = "[ ";
        for (long l : longArray) {
            arrayAsString += l + ", ";
        }

        //remove unnecessary ", " at the end
        return arrayAsString.substring(0, arrayAsString.length() - 2) + "]";
    }
}
