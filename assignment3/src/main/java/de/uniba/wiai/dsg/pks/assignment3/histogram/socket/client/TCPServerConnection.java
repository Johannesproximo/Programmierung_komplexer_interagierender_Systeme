package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.client;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.GetResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ReturnResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.TerminateConnection;
import net.jcip.annotations.GuardedBy;
import net.jcip.annotations.ThreadSafe;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;

@ThreadSafe
public class TCPServerConnection implements Callable<Histogram> {
    @GuardedBy( value = "final")
    private final Socket server;
    @GuardedBy( value = "BlockingQueue")
    private final BlockingQueue<ParseDirectory> messagesToServer;


    public TCPServerConnection(Socket socket, BlockingQueue<ParseDirectory> messagesToServer) {
        this.server = socket;
        this.messagesToServer = messagesToServer;
    }

    @Override
    public Histogram call() throws HistogramServiceException {
        try (server;
             ObjectOutputStream out = new ObjectOutputStream(server.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(server.getInputStream())
        ) {
            System.out.println("TCPServerConnection: connected");

            ParseDirectory parseDirectory;
            while (true) {
                if (Thread.currentThread().isInterrupted()) {
                    TerminateConnection terminateConnection = new TerminateConnection();
                    out.writeObject(terminateConnection);
                    out.flush();
                    throw new HistogramServiceException("TCPServerConnection: interrupted while sending parseDirectory");
                }
                // TODO Try Catch
                parseDirectory = messagesToServer.take();
                if (parseDirectory.getFileExtension().equals("QUEUE-ENDE")) {
                    break;
                }
                out.writeObject(parseDirectory);
                out.flush();
                System.out.println("TCPServerConnection: send ParseDirectory " + parseDirectory.getDirektoryPath());
            }

            System.out.println("TCPServerConnection: send GetResult");
            GetResult getResult = new GetResult();
            out.writeObject(getResult);
            out.flush();

            // readObject in loop for possibility to interrupt Thread
            server.setSoTimeout(1000);
            Object receivedMessage;
            while (true) {
                try{
                    // receive ReturnResult
                    receivedMessage = in.readObject();
                    System.out.println("TCPServerConnection: received ReturnResult");
                    break;
                } catch( IOException e ) {
                    if (Thread.currentThread().isInterrupted()) {
                        TerminateConnection terminateConnection = new TerminateConnection();
                        out.writeObject(terminateConnection);
                        out.flush();
                        throw new HistogramServiceException("TCPServerConnection: interrupted while receiving ReturnResult");
                    }
                }
            }

            System.out.println("TCPServerConnection: send TerminateConnection");
            TerminateConnection terminateConnection = new TerminateConnection();
            out.writeObject(terminateConnection);
            out.flush();

            if ((receivedMessage instanceof ReturnResult returnResult)) {
                return returnResult.getHistogram();
            }

            throw new HistogramServiceException("TCPServerConnection: ReturnResult received from Server was not appropriated");

        } catch (ClassNotFoundException e) {
            throw new HistogramServiceException("TCPServerConnection: Class not found: " + e);

        } catch (IOException e) {
            throw new HistogramServiceException("TCPServerConnection: Exception by In/Out Stream: " + e);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new HistogramServiceException("TCPServerConnection: ServerConnection Thread interrupted: " + e);
        }
    }
}
