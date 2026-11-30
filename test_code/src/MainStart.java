
public class MainStart extends Thread{ 
  public static void main(String[] args) throws Exception{ 
    Server server = new Server();
    Client client = new Client();

    server.start();
    sleep(1000);
    client.start();

  }
}
