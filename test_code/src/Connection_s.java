import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class Connection_s { 
    public static void main(String[] args){ 
        InetAddress myIP = null; 
        InetAddress ipByDns = null;
        URI uri = URI.create("http://java.sun.com:80/docs/books/tutorial" + "/index.html?name=networking#DOWNLOADING");

        URL url = null;
        try { 
            myIP = InetAddress.getLocalHost();
            ipByDns = InetAddress.getByName("google.com");
            url = uri.toURL();
        }
        catch (UnknownHostException| MalformedURLException e) {
            e.printStackTrace();
            return;
        }
        System.out.println(myIP); 
        System.out.println(ipByDns); 
        System.out.println(url.getProtocol());
        System.out.println(url.getAuthority());
        System.out.println(url.getHost());
        System.out.println(url.getPort());
        System.out.println(url.getQuery());
        System.out.println(url.getPath());
        System.out.println(url.getRef());
        

        // // URI uri = URI.create("https://example.com");
        // URI uri = URI.create("https://httpbin.org/get");
        // URL url = uri.toURL();

        // URLConnection connection = url.openConnection();

        // try(BufferedReader reader = new BufferedReader(
        //     new InputStreamReader(
        //     connection.getInputStream(),
        //     StandardCharsets.UTF_8))){
                
        //         String line;
        //         while((line = reader.readLine()) != null){
        //         System.out.println(line);
        //         }
        //     }
        // }
}
