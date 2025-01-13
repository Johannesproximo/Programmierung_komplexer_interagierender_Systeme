package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.server;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class TCPDirectoryServer implements DirectoryServer {

	private ServerSocket serverSocket;
	private Queue<ClientHandler> clientConnections = new ConcurrentLinkedQueue<ClientHandler>();

	@Override
	public void startServer(int port) throws DirectoryServerException {
		try {
			this.serverSocket = new ServerSocket(port);
		}catch(IOException exc){
			throw new DirectoryServerException("Exception occurred when ServerSocket was created.", exc);
		}
	}

	@Override
	public void disconnect(ClientHandler clientHandler) {
		// TODO implement me

	}

	@Override
	public void shutdownServer() throws DirectoryServerException {
		// TODO: implement me
	}

	@Override
	public void run(){
		while(true){
			try {
				Socket clientSocket = this.serverSocket.accept();
				ClientHandler newClientHandler = connect(clientSocket);
			}
			catch(IOException exc){
				return;
			}
		}
	}

	@Override
	public Optional<Histogram> getCachedResult(ParseDirectory request) {
		// TODO: implement me
		return null;
	}

	@Override
	public void putInCache(ParseDirectory request, Histogram result) {
		// TODO: implement me
	}

	@Override
	public ClientHandler connect(Socket socket) {
		// TODO: implement me
		return null;
	}

}
