package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared;

import java.io.Serial;
import java.io.Serializable;

public final class TerminateConnection implements Serializable {

	private static final long serialVersionUID = 1L;
    private final String terminationCause;

    public TerminateConnection(String terminationCause){
        this.terminationCause = terminationCause;
    }

    public String getTerminationCause() {
        return this.terminationCause;
    }

    public String toString(){
        return String.format("TerminationConnection with cause: %s", this.terminationCause);
    }
}
