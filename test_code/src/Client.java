import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;


public class Client extends Thread{
    
    public void run(){

        
        try(Socket socket = new Socket("localhost", 5000);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))){

                sleep(500);
                String message = in.readLine();
                System.out.println(message);
            } catch(Exception e){
                System.out.println("Exception");
        }
        
    }

}
