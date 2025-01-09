package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared;

import java.io.Serial;
import java.io.Serializable;
import java.nio.file.Path;

public final class ParseDirectory implements Serializable {

    private static final long serialVersionUID = 1L;

	private final Path directoryToParse;
    private final String fileEnding;

    public ParseDirectory(Path directoryToParse, String fileEnding){
        this.directoryToParse = directoryToParse;
        this.fileEnding = fileEnding;
    }

    public Path getDirectoryToParse() {
        return directoryToParse;
    }

    public String getFileEnding() {
        return fileEnding;
    }

    public String toString(){
        return String.format("ParseDirectory: Path = %s, file-ending = %s", this.directoryToParse, this.fileEnding);
    }

}
