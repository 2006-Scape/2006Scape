package org.scapegod.mobile;
import java.io.*;
import java.math.BigInteger;
import java.security.SecureRandom;
import java.util.concurrent.*;
import okhttp3.*;
import okio.ByteString;
final class AccountLogin {
 interface Observer { void update(String status, WorldState.Actor actor); }
 static void session(String host,String username,String password,Observer observer,java.util.concurrent.atomic.AtomicBoolean stop, java.util.concurrent.atomic.AtomicReference<int[]> walk, java.util.concurrent.atomic.AtomicReference<int[]> action, java.util.concurrent.atomic.AtomicReference<WorldAction> worldAction, java.util.concurrent.atomic.AtomicReference<PanelAction> panelAction, java.util.concurrent.atomic.AtomicReference<ContactAction> contactAction, MobileAudio audio) throws Exception {
 long name=0;for(char c:username.toLowerCase(java.util.Locale.ROOT).toCharArray()){name*=37;if(c>='a'&&c<='z')name+=c-'a'+1;else if(c>='0'&&c<='9')name+=c-'0'+27;}while(name!=0&&name%37==0)name/=37;
 final int hash=(int)(name>>16&31);
 OkHttpClient client=new OkHttpClient.Builder().connectTimeout(30,TimeUnit.SECONDS).build();
 CompletableFuture<String> result=new CompletableFuture<>();
 java.util.concurrent.atomic.AtomicBoolean accepted=new java.util.concurrent.atomic.AtomicBoolean();
 WebSocket ws=client.newWebSocket(new Request.Builder().url("wss://"+host+"/").build(),new WebSocketListener(){
 ByteArrayOutputStream buffer=new ByteArrayOutputStream();boolean sent,loggedIn; int opcode=-1,length=-3,count=0; long total=0; int walks=0; boolean amountPending; final WorldInterfacesState interfaces=new WorldInterfacesState(); java.util.Map<Integer,String> strings=new java.util.HashMap<>(); String message=""; String walkInfo="Walks 0";
 ISAACRandomGen outgoing,incoming; final WorldState world=new WorldState();
 String dialogue(){
 int[] ids=DialogueProtocol.textFields(interfaces.chat);
 StringBuilder text=new StringBuilder();
 for(int i=0;i<ids.length;i++){
 if(i>0)text.append("~");
 text.append(strings.getOrDefault(ids[i],"").replace('~',' '));
 }
 return text.toString();
 }

 void report(String status){observer.update(status,world.actor());}
 @Override public void onOpen(WebSocket w,Response response){w.send(ByteString.of((byte)14,(byte)hash));}
 @Override public void onMessage(WebSocket w,ByteString data){try{
 if(stop.get())return;byte[] chunk=data.toByteArray();if(buffer.size()+chunk.length>65536)throw new IOException("Response too large");buffer.write(chunk);byte[] a=buffer.toByteArray();
 if(!sent){if(a.length<9)return;if(a[8]!=0){result.complete("Handshake rejected: "+(a[8]&255));return;}if(a.length<17)return;
 long seed=new DataInputStream(new ByteArrayInputStream(a,9,8)).readLong();SecureRandom random=new SecureRandom();int[] keys={random.nextInt(99999999),random.nextInt(99999999),(int)(seed>>>32),(int)seed};
 ByteArrayOutputStream raw=new ByteArrayOutputStream();DataOutputStream secure=new DataOutputStream(raw);secure.writeByte(10);for(int k:keys)secure.writeInt(k);secure.writeInt(314268572);secure.writeBytes(username);secure.writeByte(10);secure.writeBytes(password);secure.writeByte(10);
 byte[] encrypted=new BigInteger(1,raw.toByteArray()).modPow(BigInteger.valueOf(65537),new BigInteger("91553247461173033466542043374346300088148707506479543786501537350363031301992107112953015516557748875487935404852620239974482067336878286174236183516364787082711186740254168914127361643305190640280157664988536979163450791820893999053469529344247707567448479470137716627440246788713008490213212272520901741443")).toByteArray();
 ByteArrayOutputStream packet=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(packet);out.writeByte(16);out.writeByte(41+encrypted.length);out.writeByte(255);out.writeShort(1);out.writeByte(0);for(int i=0;i<9;i++)out.writeInt(0);out.writeByte(encrypted.length);out.write(encrypted);
 outgoing=new ISAACRandomGen(keys.clone());for(int i=0;i<4;i++)keys[i]+=50;incoming=new ISAACRandomGen(keys);
 buffer.reset();sent=true;if(!w.send(ByteString.of(packet.toByteArray())))throw new IOException("Login send failed");return;}
 if(!loggedIn){if(a.length==0)return;int code=a[0]&255;if(code==2&&a.length<3)return;
 switch(code){case 2:loggedIn=true;accepted.set(true);result.complete("Connected");report("Authenticated - receiving game packets");break;case 3:result.complete("Invalid username or password");break;case 4:result.complete("Account disabled or invalid credentials");break;case 5:result.complete("Account already logged in");break;case 7:result.complete("World full");break;default:result.complete("Login response: "+code);}
 if(!loggedIn)return;a=java.util.Arrays.copyOfRange(a,3,a.length);}
 int pos=0;while(pos<a.length){if(opcode<0){opcode=(a[pos++] - incoming.getNextKey())&255;if(opcode>=SizeConstants.packetSizes.length)throw new IOException("Unknown opcode "+opcode);length=SizeConstants.packetSizes[opcode];}if(length==-1){if(pos>=a.length)break;length=a[pos++]&255;}else if(length==-2){if(a.length-pos<2)break;length=((a[pos++]&255)<<8)|(a[pos++]&255);}if(a.length-pos<length)break;boolean interfaceChanged=interfaces.update(opcode,length,a,pos);if(opcode==126&&length>=3){int id=((a[pos+length-2]&255)<<8)|((a[pos+length-1]-128)&255);strings.put(id,new String(a,pos,length-3,java.nio.charset.StandardCharsets.ISO_8859_1).replace('|','/'));}if(opcode==196&&length>=13){
 Stream pm=new Stream(java.util.Arrays.copyOfRange(a,pos,pos+length));
 long sender=pm.readQWord();pm.currentOffset+=4;
 int rights=pm.readUnsignedByte();
 message="From "+(rights==1?"@cr1@":rights==2||rights==3?"@cr2@":"")+ContactAction.decodeName(sender)+": "+TextInput.method525(length-13,pm).replace('|','/');
 }if(opcode==253&&length>0)message=new String(a,pos,length-1,java.nio.charset.StandardCharsets.ISO_8859_1).replace('|','/');byte[] payload=java.util.Arrays.copyOfRange(a,pos,pos+length);
 boolean widgetChanged=world.widgets.update(opcode,payload);
 if(interfaceChanged)amountPending=false;
 if(opcode==27)amountPending=true;
 audio.packet(opcode,payload);
 world.packet(opcode,payload);
 while(!world.live.publicChat.isEmpty()){
     message=world.live.publicChat.removeFirst();
     report("WORLD:"+world.summary()+" | Chat "+interfaces.chat+" | "+dialogue()+" | "+message+" | UI "+interfaces.main);
 }

 for(int[] sound:world.live.areaSounds){
     if(world.x>=0&&world.y>=0&&Math.abs(world.baseX+world.x-sound[0])<=sound[3]&&Math.abs(world.baseY+world.y-sound[1])<=sound[3])audio.areaEffect(sound[2],sound[4]);
 }
 world.live.areaSounds.clear();
 pos+=length;total+=length;count++;if(widgetChanged||opcode==196||count<10||opcode==73||opcode==81||opcode==65||opcode==44||opcode==156||opcode==151||opcode==101||opcode==60||opcode==84||opcode==215||opcode==36||opcode==87||opcode==134||opcode==53||opcode==34||opcode==72||interfaceChanged||opcode==126||opcode==253||count%20==0)report("WORLD:"+world.summary()+" | Packets "+count+" | "+walkInfo+" | Chat "+interfaces.chat+" | "+dialogue()+" | "+message+" | UI "+interfaces.main);opcode=-1;length=-3;}buffer.reset();buffer.write(a,pos,a.length-pos);
 int[] command=action.getAndSet(null);if(loggedIn&&command!=null&&command.length==4&&(interfaces.main==-1||interfaces.main==5596)){int op=command[0],slot=command[1],id=command[2],container=command[3];boolean gear=container==1688;int[] items=gear?world.equip:world.inv;if((gear?world.equipReady:world.invReady)&&slot>=0&&slot<items.length&&items[slot]==id+1&&id>=0&&((gear&&op==145)||(!gear&&container==3214&&(op==41||op==87||op==122||op==16||op==75)))){byte[] b=new byte[7];b[0]=(byte)(op+outgoing.getNextKey());if(op==16){b[1]=(byte)(id>>8);b[2]=(byte)(id+128);b[3]=(byte)(slot+128);b[4]=(byte)(slot>>8);b[5]=(byte)(container+128);b[6]=(byte)(container>>8);}else if(op==75){b[1]=(byte)(container+128);b[2]=(byte)(container>>8);b[3]=(byte)slot;b[4]=(byte)(slot>>8);b[5]=(byte)(id>>8);b[6]=(byte)(id+128);}else if(op==41){b[1]=(byte)(id>>8);b[2]=(byte)id;b[3]=(byte)(slot>>8);b[4]=(byte)(slot+128);b[5]=(byte)(container>>8);b[6]=(byte)(container+128);}else if(op==87){b[1]=(byte)(id>>8);b[2]=(byte)(id+128);b[3]=(byte)(container>>8);b[4]=(byte)container;b[5]=(byte)(slot>>8);b[6]=(byte)(slot+128);}else if(op==145){b[1]=(byte)(container>>8);b[2]=(byte)(container+128);b[3]=(byte)(slot>>8);b[4]=(byte)(slot+128);b[5]=(byte)(id>>8);b[6]=(byte)(id+128);}else{b[1]=(byte)(container+128);b[2]=(byte)(container>>8);b[3]=(byte)(slot>>8);b[4]=(byte)(slot+128);b[5]=(byte)id;b[6]=(byte)(id>>8);}if(!w.send(ByteString.of(b)))throw new IOException("Item action send failed");}}if(command!=null&&command.length==2&&command[0]==interfaces.chat&&(interfaces.main==-1||interfaces.main==5596)&&DialogueProtocol.isDialogue(interfaces.chat)){
 int component=command[1];
 if(DialogueProtocol.option(interfaces.chat,component)){
 if(!w.send(ByteString.of((byte)(185+outgoing.getNextKey()),(byte)(component>>8),(byte)component)))throw new IOException("Option send failed");
 }else if(component==0&&!DialogueProtocol.hasOptions(interfaces.chat)){
 if(!w.send(ByteString.of((byte)(40+outgoing.getNextKey()),(byte)0,(byte)0)))throw new IOException("Continue send failed");
 }}if(loggedIn&&command!=null&&command.length==1&&command[0]==15108&&interfaces.main==15244){if(!w.send(ByteString.of((byte)(185+outgoing.getNextKey()),(byte)59,(byte)4)))throw new IOException("Welcome button send failed");walkInfo="Play requested";report("WORLD:"+world.summary()+" | Packets "+count+" | "+walkInfo+" | Chat "+interfaces.chat+" | "+dialogue()+" | "+message+" | UI "+interfaces.main);}if(loggedIn&&command!=null&&command.length==13&&interfaces.main==3559){byte[] appearance=new byte[14];appearance[0]=(byte)(101+outgoing.getNextKey());for(int i=0;i<13;i++)appearance[i+1]=(byte)command[i];if(!w.send(ByteString.of(appearance)))throw new IOException("Appearance send failed");walkInfo="Appearance submitted";report("WORLD:"+world.summary()+" | Packets "+count+" | "+walkInfo+" | Chat "+interfaces.chat+" | "+dialogue()+" | "+message+" | UI "+interfaces.main);}
 PanelAction panel=panelAction.getAndSet(null);
 if(loggedIn&&panel!=null&&panel.allowed(interfaces.main==5596?-1:interfaces.main,amountPending,world.widgets)){
 if(!w.send(ByteString.of(panel.encode(outgoing.getNextKey()))))throw new IOException("Interface action send failed");
 if(panel.opcode==208)amountPending=false;
 }
 ContactAction contact=contactAction.getAndSet(null);
 if(loggedIn&&contact!=null){
 if(!w.send(ByteString.of(contact.encode(outgoing.getNextKey()))))throw new IOException("Contact action send failed");
 world.widgets.sent(contact);
 if(contact.opcode==126)message="To "+ContactAction.decodeName(contact.name)+": "+contact.contents.replace('|','/');
 if(contact.opcode==4)message="@pub@"+username+": "+TextInput.processText(contact.contents).replace('|','/');

 report("WORLD:"+world.summary()+" | Chat "+interfaces.chat+" | "+dialogue()+" | "+message+" | UI "+interfaces.main);
 }
 WorldAction interaction=worldAction.getAndSet(null);
 if(loggedIn&&interaction!=null&&(((interfaces.main==-1||interfaces.main==5596)&&!DialogueProtocol.blocksWorld(interfaces.chat)&&world.accepts(interaction))||interaction.opcode==130)){
 int sx=world.baseX+world.x,sy=world.baseY+world.y;
 interaction=world.live.refreshTarget(interaction,world.baseX,world.baseY);
 int[][] approach=OriginalScene.interactionRoute(sx,sy,interaction);
 if(approach!=null&&approach.length>0&&!(approach.length==1&&approach[0][0]==sx&&approach[0][1]==sy)){
 int n=Math.min(25,approach.length),fx=approach[0][0],fy=approach[0][1];
 byte[] move=new byte[2*n+5];move[0]=(byte)(98+outgoing.getNextKey());move[1]=(byte)(2*n+3);
 move[2]=(byte)(fx+128);move[3]=(byte)(fx>>8);int offset=4;
 for(int i=1;i<n;i++){move[offset++]=(byte)(approach[i][0]-fx);move[offset++]=(byte)(approach[i][1]-fy);}
 move[offset++]=(byte)fy;move[offset++]=(byte)(fy>>8);move[offset]=(byte)(world.running()?-1:0);
 if(!w.send(ByteString.of(move)))throw new IOException("Interaction walk send failed");
 OriginalScene.markDestination(approach[n-1][0],approach[n-1][1],world.plane);
 }
 if(!w.send(ByteString.of(interaction.encode(outgoing.getNextKey()))))throw new IOException("World action send failed");
 if(interaction.opcode!=130&&interaction.opcode!=WorldAction.BUTTON)OriginalScene.markInteraction();
 if(interaction.opcode==130){interfaces.clear();amountPending=false;report("WORLD:"+world.summary()+" | Chat "+interfaces.chat+" | "+dialogue()+" | "+message+" | UI "+interfaces.main);}
 }
 int[] target=walk.getAndSet(null);
 if(loggedIn&&target!=null&&target.length>=3&&world.x>=0&&world.baseX>=0&&world.plane==target[2]&&(interfaces.main==-1||interfaces.main==5596)&&!DialogueProtocol.blocksWorld(interfaces.chat)){
 int tx=target[0],ty=target[1],sx=world.baseX+world.x,sy=world.baseY+world.y;
 if(tx!=sx||ty!=sy){
 int[][] route=OriginalScene.activeRoute(sx,sy,tx,ty,world.plane);
 if(route!=null&&route.length>0&&!(route.length==1&&route[0][0]==sx&&route[0][1]==sy)){
 int n=Math.min(25,route.length),firstX=route[0][0],firstY=route[0][1];
 byte[] move=new byte[2*n+5];
 move[0]=(byte)(164+outgoing.getNextKey());move[1]=(byte)(2*n+3);
 move[2]=(byte)(firstX+128);move[3]=(byte)(firstX>>8);
 int posMove=4;
 for(int i=1;i<n;i++){move[posMove++]=(byte)(route[i][0]-firstX);move[posMove++]=(byte)(route[i][1]-firstY);}
 move[posMove++]=(byte)firstY;move[posMove++]=(byte)(firstY>>8);move[posMove]=(byte)(world.running()?-1:0);
 if(!w.send(ByteString.of(move)))throw new IOException("Walk send failed");
 OriginalScene.markDestination(route[n-1][0],route[n-1][1],world.plane);
 walkInfo="Walks "+(++walks)+" to "+route[n-1][0]+","+route[n-1][1];
 report("WORLD:"+world.summary()+" | Packets "+count+" | "+walkInfo+" | Chat "+interfaces.chat+" | "+dialogue()+" | "+message+" | UI "+interfaces.main);
 }
 }
 }

 }catch(Exception e){result.completeExceptionally(e);report("Packet error: "+e.getMessage());stop.set(true);}}
 @Override public void onFailure(WebSocket w,Throwable e,Response response){result.completeExceptionally(e);if(accepted.get())report("Connection lost");stop.set(true);}
 @Override public void onClosed(WebSocket w,int code,String reason){result.completeExceptionally(new IOException("Server closed connection"));if(accepted.get())report("Server closed session");stop.set(true);}
 });
 try{String response=result.get(90,TimeUnit.SECONDS);if(!accepted.get()){observer.update(response,null);return;}while(!stop.get())Thread.sleep(250);}finally{ws.cancel();client.dispatcher().executorService().shutdown();client.connectionPool().evictAll();}
 }
}
