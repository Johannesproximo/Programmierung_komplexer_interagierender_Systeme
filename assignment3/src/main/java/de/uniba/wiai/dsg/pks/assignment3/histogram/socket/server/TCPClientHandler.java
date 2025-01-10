package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.GetResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ReturnResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.TerminateConnection;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Optional;

public class TCPClientHandler implements ClientHandler {
    private final Socket client;
    private final TCPDirectoryServer server;
    private boolean isRunning = false;

    public TCPClientHandler(Socket client, TCPDirectoryServer server) {
        this.client = client;
        this.server = server;
    }

    @Override
    public void run() {
        // TODO implement me

        try (client;
             ObjectInputStream in = new ObjectInputStream(client.getInputStream());
             ObjectOutputStream out = new ObjectOutputStream(client.getOutputStream())) {

            isRunning = true;
            System.out.println("TCPClientHandler connected");

            try {
                Object clientMessage;
                while ((clientMessage = in.readObject()) != null && isRunning) {

                    if (clientMessage instanceof ParseDirectory) {
						ParseDirectory parseDirectory = (ParseDirectory) clientMessage;
                        System.out.println("TCPClientHandler: received ParseDirectory" + parseDirectory.getDirektoryPath());
                        process(parseDirectory);
                    }

                    if (clientMessage instanceof GetResult) {
						GetResult getResult = (GetResult) clientMessage;
                        System.out.println("TCPClientHandler: received GetResult");
                        ReturnResult returnResult = process(getResult);
                        out.writeObject(returnResult);
                        System.out.println("TcpClientHandler: sent ReturnResult");
                    }

                    if (clientMessage instanceof TerminateConnection) {
						TerminateConnection clientTerminateConnection = (TerminateConnection) clientMessage;
                        System.out.println("TCPClientHandler: received TerminateConnection");
                        process(clientTerminateConnection);
                        break;
                    }

                }
            } catch (ClassNotFoundException e) {
                System.err.println("Class of a serialized object cannot be found: " + e.getMessage());
            } catch (IOException e){
				System.err.println("Error by receiving and sending Messages: " + e);
			}


        } catch (IOException e) {
            System.err.println("Error by establishing input/outputStream: " + e);

/*			String received = in.readLine();
			System.out.println("Server received: " + received);
			out.println("Server Hier alles gut");
			out.flush();*/

        }
    }

    @Override
    public void process(ParseDirectory parseDirectory) {
        // TODO: implement me
        System.out.println("Processing: ParseDirectory");

        Optional<Histogram> optionalHistogram = server.getCachedResult(parseDirectory);
        // JA Histogram -> NichtBerechnen
        // Nein keinHistogram -> Berechnen -> putInCache(...)
    }

    @Override
    public ReturnResult process(GetResult getResult) {
        // TODO: implement me

        // getCachedResult für alle ParseDirectory eines TCPClientHandler
        // Dafür benötigt man eine Liste die alle ParseDirectory des Clients enthält
        // Folgendes sollte daher im TCPDirectoryServer als Funktion implementiert sein.
        // ClientInformation = getClientByID(....
        // List<ParseDirectory> ... = ClientInformation.clientDirectories()

        System.out.println("Processing: ReturnResult");
        ReturnResult returnResult = new ReturnResult(new Histogram());
        return returnResult;
    }

    @Override
    public void process(TerminateConnection terminateConnection) {
        // TODO: implement me
        System.out.println("TCPClientHandler: Terminate");
        isRunning = false;
    }

}
