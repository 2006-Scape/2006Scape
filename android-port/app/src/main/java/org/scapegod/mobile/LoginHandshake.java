package org.scapegod.mobile;
import java.io.*;
import java.net.*;
import okhttp3.*;
import okio.ByteString;
import java.util.concurrent.*;
final class LoginHandshake {
 static String probe(String host,int port,String username) throws IOException {
 long name=0;for(int i=0;i<Math.min(12,username.length());i++){char c=username.charAt(i);name*=37;if(c>='A'&&c<='Z')name+=c-'A'+1;else if(c>='a'&&c<='z')name+=c-'a'+1;else if(c>='0'&&c<='9')name+=c-'0'+27;}
 while(name!=0&&name%37==0)name/=37;
 if(port==443)return websocket(host,(int)(name>>16&31));
 try(Socket socket=new Socket()){socket.connect(new InetSocketAddress(host,port),5000);socket.setSoTimeout(5000);
 DataOutputStream out=new DataOutputStream(socket.getOutputStream());DataInputStream in=new DataInputStream(socket.getInputStream());
 out.writeByte(14);out.writeByte((int)(name>>16&31));out.flush();
 in.readLong();int status=in.readUnsignedByte();if(status!=0)return "Handshake rejected: "+status;
 in.readLong();return "Game handshake passed - credentials not sent";
 }
 }
 private static String websocket(String host,int hash) throws IOException {
 OkHttpClient client=new OkHttpClient.Builder().connectTimeout(30,TimeUnit.SECONDS).build();
 CompletableFuture<String> result=new CompletableFuture<>();
 ByteArrayOutputStream bytes=new ByteArrayOutputStream();
 WebSocket ws=client.newWebSocket(new Request.Builder().url("wss://"+host+"/").build(),new WebSocketListener(){
 @Override public void onOpen(WebSocket socket,Response response){if(!socket.send(ByteString.of((byte)14,(byte)hash)))result.completeExceptionally(new IOException("Send failed"));}
 @Override public void onMessage(WebSocket socket,ByteString data){byte[] b=data.toByteArray();if(bytes.size()+b.length>4096){result.completeExceptionally(new IOException("Unexpected handshake size"));return;}bytes.write(b,0,b.length);byte[] all=bytes.toByteArray();if(all.length>=9){int status=all[8]&255;if(status!=0)result.complete("Handshake rejected: "+status);else if(all.length>=17)result.complete("Secure game handshake passed - credentials not sent");}}
 @Override public void onFailure(WebSocket socket,Throwable error,Response response){result.completeExceptionally(error);}
 @Override public void onClosed(WebSocket socket,int code,String reason){result.completeExceptionally(new IOException("Server closed connection"));}
 });
 try{return result.get(90,TimeUnit.SECONDS);}catch(Exception e){throw new IOException("WebSocket handshake failed",e);}finally{ws.cancel();client.dispatcher().executorService().shutdown();client.connectionPool().evictAll();}
 }
}
