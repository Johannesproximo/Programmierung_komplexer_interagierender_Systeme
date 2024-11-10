package de.uniba.wiai.dsg.pks.assignment1.histogram.threaded.lowlevel;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;

import java.nio.file.Path;

public class PrintMessage {


    private PrintType type;
    private Path path;
    private Histogram data;

    public PrintMessage(PrintType type,Path path, Histogram data){
        this.type=type;
        this.path=path;
        this.data=data;
    }
    public Histogram getData() {
        return data;
    }
    public PrintType getType() {
        return type;
    }
    public Path getPath(){
        return path;
    }

}
