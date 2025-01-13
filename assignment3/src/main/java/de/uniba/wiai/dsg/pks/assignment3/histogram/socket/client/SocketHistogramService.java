package de.uniba.wiai.dsg.pks.assignment3.histogram.socket.client;

import de.uniba.wiai.dsg.pks.assignment.model.Histogram;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramService;
import de.uniba.wiai.dsg.pks.assignment.model.HistogramServiceException;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.GetResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ParseDirectory;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.ReturnResult;
import de.uniba.wiai.dsg.pks.assignment3.histogram.socket.shared.TerminateConnection;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.*;

public class SocketHistogramService implements HistogramService {

	//TODO: exceptions, receiving from server, argument checking

	private String serverHostname;
	private int serverPort;
	private final SocketAddress serverAddress;

	public SocketHistogramService(String hostname, int port) {
		// REQUIRED FOR GRADING - DO NOT CHANGE SIGNATURE
		// but you can add code below
		this.serverHostname = hostname;
		this.serverPort = port;
		this.serverAddress = new InetSocketAddress(this.serverHostname, this.serverPort);
	}

	@Override
	public Histogram calculateHistogram(String rootDirectory,
			String fileExtension) throws HistogramServiceException {

		Histogram cummulatedHistogram = null;
		ExecutorService executorService = Executors.newCachedThreadPool();

		try(Socket clientSocket = new Socket(); ){
			clientSocket.connect(this.serverAddress);

			try(ObjectOutputStream objectOutputStream = new ObjectOutputStream(clientSocket.getOutputStream());
			ObjectInputStream objectInputStream = new ObjectInputStream(clientSocket.getInputStream())){

				ReceiverCallable receiverCallable = new ReceiverCallable(objectInputStream);

				Queue<Path> directoriesToParse = new LinkedList<Path>();
				directoriesToParse.add(Paths.get(rootDirectory));

				while(!directoriesToParse.isEmpty()){
					Path nextDirectory = directoriesToParse.poll();
					try(DirectoryStream<Path> directoryContent = Files.newDirectoryStream(nextDirectory);){
						for(Path filePath : directoryContent){
							if(Files.isDirectory(filePath)){
								ParseDirectory nextDirectoryToParse = new ParseDirectory(filePath, fileExtension);
								objectOutputStream.writeObject(nextDirectoryToParse);
								objectOutputStream.flush();
							}
						}
					}
					catch(IOException exc){
						System.err.println("Directory with path: "+ nextDirectory.toString() + " couldn't be opened");
					}
				}

				GetResult getHistogramRequest = new GetResult();
				objectOutputStream.writeObject(getHistogramRequest);
				objectOutputStream.flush();

				Future<Object> futureMessage = executorService.submit(receiverCallable);

				try {
					Object receivedMessage = futureMessage.get(1000, TimeUnit.MILLISECONDS);
					if (receivedMessage instanceof ReturnResult returnedResult){
                        cummulatedHistogram = returnedResult.getCummulatedHistogram();
					}
					else if (receivedMessage instanceof TerminateConnection){
						throw new HistogramServiceException("Server sent Termination-Signal");
					}
					else{
						throw new HistogramServiceException("Unexpected message from server");
					}
				}
				catch(TimeoutException timeExc){
					throw new HistogramServiceException("Server did not response during timeout.", timeExc);
				}
				catch(InterruptedException | ExecutionException exc){
					throw new HistogramServiceException("Exception occurred during waiting on server-response.", exc);
				}

				TerminateConnection terminateConnection = new TerminateConnection("Normal client shutdown");
				objectOutputStream.writeObject(terminateConnection);
				objectOutputStream.flush();
			}
			catch(IOException exc){
				throw new HistogramServiceException("Failure when opening Input-/Outputstream.", exc);
			}
		}
		catch(IOException exc){
			throw new HistogramServiceException("Failure when creating socket.", exc);
		}
		finally{
			shutdownAndAwaitTermination(executorService);
		}

		return cummulatedHistogram;
	}

	void shutdownAndAwaitTermination(ExecutorService pool) {
		pool.shutdown(); // Disable new tasks from being submitted
		try {
			// Wait a while for existing tasks to terminate
			if (!pool.awaitTermination(200, TimeUnit.MILLISECONDS)) {
				pool.shutdownNow(); // Cancel currently executing tasks
				// Wait a while for tasks to respond to being cancelled
				if (!pool.awaitTermination(200, TimeUnit.MILLISECONDS))
					System.err.println("Pool did not terminate");
			}
		} catch (InterruptedException ie) {
			// (Re-)Cancel if current thread also interrupted
			pool.shutdownNow();
			// Preserve interrupt status
			Thread.currentThread().interrupt();
		}
	}

	@Override
	public String toString() {
		return "SocketHistogramService";
	}

}
