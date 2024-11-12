package de.uniba.wiai.dsg.pks.assignment1.histogram.shared;

import java.util.List;

public class DistributionCalculator {

    public static long[] calculateDistributionInFile(List<String> fileContent) throws InterruptedException{

        long[] charDistribution = new long[26];


        for(String line : fileContent){
            if(Thread.currentThread().isInterrupted()){
                Thread.currentThread().interrupt();
                throw new InterruptedException("Exception in calculateDistributionInFile occurred");
            }
            char[] lineAsArray = line.toCharArray();
            for(int n = 0; n < lineAsArray.length; n++){
                if('a' <= lineAsArray[n] && lineAsArray[n] <= 'z') {
                    charDistribution[lineAsArray[n] - 'a']++;
                }
                else if('A' <= lineAsArray[n] && lineAsArray[n] <= 'Z'){
                    charDistribution[lineAsArray[n] - 'A']++;
                }
            }
        }

        return charDistribution;
    }
}
