package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;

import java.io.Serial;
import java.io.Serializable;

public final class ReturnResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Histogram cummulatedHistogram;

    public ReturnResult(Histogram cummulatedHistogram){
        this.cummulatedHistogram = cummulatedHistogram;
    }

    public Histogram getCummulatedHistogram() {
        return this.cummulatedHistogram.copy();
    }

    public String toString(){
        return String.format("Returned result contains following Histogram:\n%s", this.cummulatedHistogram.toString());
    }
}
