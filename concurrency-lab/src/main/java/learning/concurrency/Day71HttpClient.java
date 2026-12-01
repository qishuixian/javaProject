package learning.concurrency;

import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class Day71HttpClient {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/org", e -> { byte[] b = "{\"id\":1,\"name\":\"教学部\"}".getBytes(StandardCharsets.UTF_8); e.sendResponseHeaders(200,b.length); try(OutputStream o=e.getResponseBody()){o.write(b);} });
        server.start();
        HttpURLConnection c=(HttpURLConnection)new URL("http://127.0.0.1:"+server.getAddress().getPort()+"/org").openConnection();
        c.setConnectTimeout(1000); c.setReadTimeout(1000); System.out.println("状态="+c.getResponseCode()+"，响应="+read(c.getInputStream())); server.stop(0);
    }
    static String read(InputStream in)throws IOException{try(BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){StringBuilder s=new StringBuilder(); String x; while((x=r.readLine())!=null)s.append(x); return s.toString();}}
}
