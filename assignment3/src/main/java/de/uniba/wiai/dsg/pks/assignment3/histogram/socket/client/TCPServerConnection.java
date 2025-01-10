package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.client;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.GetResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ReturnResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.TerminateConnection;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.nio.file.Path;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;

public class TCPServerConnection implements Callable<Histogram> {
    final Socket server;
    BlockingQueue<Path> messagesToServer;


    public TCPServerConnection(Socket socket, BlockingQueue<Path> messagesToServer) {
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

            Path path;
            while ((path = messagesToServer.take()) != null) {
                if (path.equals(Path.of("ENDE"))) {
                    break;
                }
                System.out.println("TCPServerConnection: send ParseDirectory: " + path);
                ParseDirectory sendParseDirectory = new ParseDirectory(path);
                out.writeObject(sendParseDirectory);
            }

            System.out.println("TCPServerConnection: request GetResult");
            GetResult getResult = new GetResult();
            out.writeObject(getResult);

            Object receivedMessage = in.readObject();
            System.out.println("TCPServerConnection: received ReturnResult");
            if ((receivedMessage instanceof ReturnResult)) {
                ReturnResult returnResult = (ReturnResult) receivedMessage;

                System.out.println("TCPServerConnection: send TerminateConnection");
                TerminateConnection terminateConnection = new TerminateConnection();
                out.writeObject(terminateConnection);

                return returnResult.getHistogram();
            }

            System.out.println("TCPServerConnection: send TerminateConnection");
            TerminateConnection terminateConnection = new TerminateConnection();
            out.writeObject(terminateConnection);

            throw new HistogramServiceException("No ReturnResult received from Server");

        } catch (ClassNotFoundException e) {
            System.err.println("Client: Class not found: " + e);
            throw new HistogramServiceException("Client: Class not found: " + e);

        } catch (IOException e) {
            System.err.println("Exception by In/Out Stream: " + e);
            throw new HistogramServiceException("Exception by In/Out Stream: " + e);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("ServerConnection Thread interrupted: " + e);
            throw new HistogramServiceException("ServerConnection Thread interrupted: " + e);
        }
    }
}
