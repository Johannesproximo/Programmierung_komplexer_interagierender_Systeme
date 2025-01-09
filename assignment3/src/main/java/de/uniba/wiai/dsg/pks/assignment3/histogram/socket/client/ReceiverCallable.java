package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.client;

import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.net.Socket;
import java.util.concurrent.Callable;

public class ReceiverCallable implements Callable<Object> {

    private final ObjectInputStream streamToRead;

    public ReceiverCallable(ObjectInputStream streamToRead){
        this.streamToRead = streamToRead;
    }

    public Object call() throws HistogramServiceException {
        try{
            Object objectReceived = this.streamToRead.readObject();
            return objectReceived;
        }
        catch(ClassNotFoundException | IOException exc){
            throw new HistogramServiceException("Exception occurred when trying to receive message from server.", exc);
        }
    }

}
