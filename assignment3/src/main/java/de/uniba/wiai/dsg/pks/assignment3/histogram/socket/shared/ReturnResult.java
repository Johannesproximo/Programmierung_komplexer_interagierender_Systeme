package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared;





import de.uniba.wiai.dsg.pks.assignment.model.Histogram;

import java.io.Serializable;

public final class ReturnResult implements Serializable {

	// TODO: implement immutable message class
    private static final long serialVersionUID = 1L;
    private final Histogram histogram;

    public ReturnResult(Histogram histogram) {
        this.histogram = histogram;
    }

    public Histogram getHistogram() {
        return histogram;
    }

    @Override
    public String toString() {
        return "ReturnResult{" +
                "histogram=" + histogram +
                '}';
    }
}
