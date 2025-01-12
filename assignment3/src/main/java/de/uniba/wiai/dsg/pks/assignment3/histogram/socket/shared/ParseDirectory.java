package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared;

import java.io.Serializable;
import java.nio.file.Path;

public final class ParseDirectory implements Serializable {

	// TODO: implement immutable message class
    final static long serialVersionUID = 1L;
    final String direktoryPath;
    final String fileExtension;

    public ParseDirectory(Path direktoryPath, String fileExtension) {
        this.direktoryPath = direktoryPath.toString();
        this.fileExtension = fileExtension;
    }

    public Path getDirektoryPath() {
        return Path.of(direktoryPath);
    }

    public String getFileExtension() {
        return fileExtension;
    }

    @Override
    public String toString() {
        return "ParseDirectory{" +
                "direktoryPath='" + direktoryPath + '\'' +
                ", fileExtension='" + fileExtension + '\'' +
                '}';
    }
}
