package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared;

import java.io.Serializable;
import java.nio.file.Path;

public final class ParseDirectory implements Serializable {

	// TODO: implement immutable message class
    final static long serialVersionUID = 1L;
    final String direktoryPath;

    public ParseDirectory(Path direktoryPath) {
        this.direktoryPath = direktoryPath.toString();
    }

    public Path getDirektoryPath() {
        return Path.of(direktoryPath);
    }

    @Override
    public String toString() {
        return "ParseDirectory{" +
                "direktoryPath=" + direktoryPath +
                '}';
    }
}
