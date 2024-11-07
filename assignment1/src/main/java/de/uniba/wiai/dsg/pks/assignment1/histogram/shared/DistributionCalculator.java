package de.uniba.wiai.dsg.pks.assignment1.histogram.shared;

import java.util.List;

public class DistributionCalculator {

    private static final char[] alphabet = {
            'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'l', 'm',
            'n', 'o', 'p', 'q', 'r', 's', 't', 'u', 'v', 'w', 'x', 'y', 'z'
    };

    public static long[] calculateDistributionInFile(List<String> fileContent) throws InterruptedException{

        long[] charDistribution = new long[26];


        for(String line : fileContent){
            int letterIndex = 0;
            for(char letter : alphabet){
                if(Thread.currentThread().isInterrupted()){
                    throw new InterruptedException("Thread was interrupted in calculateDistribution-Method!");
                }
                charDistribution[letterIndex] += line.toLowerCase().chars().filter(ch -> ch == letter).count();
                letterIndex++;
            }
        }

        return charDistribution;
    }
}
