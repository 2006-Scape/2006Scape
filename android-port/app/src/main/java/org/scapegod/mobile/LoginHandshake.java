package org.scapegod.mobile;
import java.io.*;
import java.net.*;
final class LoginHandshake {
 static String probe(String host,int port,String username) throws IOException {
 long name=0;for(int i=0;i<Math.min(12,username.length());i++){char c=username.charAt(i);name*=37;if(c>='A'&&c<='Z')name+=c-'A'+1;else if(c>='a'&&c<='z')name+=c-'a'+1;else if(c>='0'&&c<='9')name+=c-'0'+27;}
 while(name!=0&&name%37==0)name/=37;
 try(Socket socket=new Socket()){socket.connect(new InetSocketAddress(host,port),5000);socket.setSoTimeout(5000);
 DataOutputStream out=new DataOutputStream(socket.getOutputStream());DataInputStream in=new DataInputStream(socket.getInputStream());
 out.writeByte(14);out.writeByte((int)(name>>16&31));out.flush();
 in.readLong();int status=in.readUnsignedByte();if(status!=0)return "Handshake rejected: "+status;
 in.readLong();return "Game handshake passed - credentials not sent";
 }
 }
}
