import java.io.PrintWriter;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class Server extends Thread{
    
    public void run(){
        try(ServerSocket server = new ServerSocket(5000)){
            System.out.println("Sevrer lisent...");
            
            try(Socket socket = server.accept()){
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);

                System.out.println("Server has connected");
                out.println("Hello from server!");
            }
        } catch(Exception e){
            System.out.println("Exception");
        }
    }
}
