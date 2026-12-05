package org.scapegod.mobile;
import android.app.*;
import android.os.Bundle;
import android.graphics.*;
import android.text.InputType;
import android.view.MotionEvent;
import android.widget.*;
import java.net.*;
public class MainActivity extends Activity {
 private final Bitmap hud = Bitmap.createBitmap(765, 503, Bitmap.Config.ARGB_8888);

 private byte[] itemData; private int[] itemOffsets;
 private final java.util.Map<Integer,ItemInfo> itemDefs=new java.util.HashMap<>();
 private static class ItemInfo {int model=-1;int[][] wearable={{-1,-1,-1},{-1,-1,-1}};int[] offset=new int[2];String name,description="";String[] actions=new String[5];}
 private void loadItems() throws java.io.IOException {
 java.io.File dir=new java.io.File(getFilesDir(),"cache");
 try(java.io.RandomAccessFile dat=new java.io.RandomAccessFile(new java.io.File(dir,"main_file_cache.dat"),"r");java.io.RandomAccessFile idx=new java.io.RandomAccessFile(new java.io.File(dir,"main_file_cache.idx0"),"r")){
 StreamLoader a=new StreamLoader(new Decompressor(dat,idx,1).decompress(2));
 itemData=a.getDataForName("obj.dat");ArchiveStream q=new ArchiveStream(a.getDataForName("obj.idx"));itemOffsets=new int[q.readUnsignedWord()];int pos=2;for(int i=0;i<itemOffsets.length;i++){itemOffsets[i]=pos;pos+=q.readUnsignedWord();}
 }}
 private String itemString(ArchiveStream q){int start=q.currentOffset;while(q.readUnsignedByte()!=10){}return new String(q.data,start,q.currentOffset-start-1,java.nio.charset.StandardCharsets.ISO_8859_1);}
 private ItemInfo itemInfo(int id){if(itemDefs.containsKey(id))return itemDefs.get(id);ItemInfo d=new ItemInfo();d.name="Item #"+id;
 if(itemOffsets!=null&&id>=0&&id<itemOffsets.length)try{ArchiveStream q=new ArchiveStream(itemData);q.currentOffset=itemOffsets[id];int end=id+1<itemOffsets.length?itemOffsets[id+1]:itemData.length;while(q.currentOffset<end){int op=q.readUnsignedByte();if(op==0)break;if(op==1)d.model=q.readUnsignedWord();else if(op==2)d.name=itemString(q);else if(op==3)d.description=itemString(q);else if(op>=35&&op<40)d.actions[op-35]=itemString(q);else if(op>=30&&op<35)itemString(q);else if(op==11||op==16){}else if(op==12)q.readDWord();else if(op==23||op==25){int gender=op==23?0:1;d.wearable[gender][0]=q.readUnsignedWord();d.offset[gender]=(byte)q.readUnsignedByte();}else if(op==24||op==26||op==78||op==79){d.wearable[op==24||op==78?0:1][op<78?1:2]=q.readUnsignedWord();}else if(op==40){int n=q.readUnsignedByte();while(n-->0)q.readDWord();}else if(op>=100&&op<110)q.readDWord();else if(op>=113&&op<=115)q.readUnsignedByte();else if((op>=1&&op<=8)||op==10||op==24||op==26||op==78||op==79||(op>=90&&op<=93)||op==95||op==97||op==98||(op>=110&&op<=112))q.readUnsignedWord();else break;}}catch(RuntimeException ignored){}
 itemDefs.put(id,d);return d;}
 private final java.util.Map<Integer,Bitmap> itemIcons=new java.util.HashMap<>();
 private final java.util.Set<Integer> pendingIcons=new java.util.HashSet<>();
 private Bitmap itemIcon(int id){if(itemIcons.containsKey(id))return itemIcons.get(id);int model=itemInfo(id).model;if(model<0||!pendingIcons.add(id))return null;rendering.execute(()->{Bitmap icon=null;try{if(terrain==null)terrain=new CacheMap(this);if(icons==null)icons=new ItemIcons(terrain);icon=icons.itemIcon(model);}catch(Exception ignored){}final Bitmap result=icon;runOnUiThread(()->{pendingIcons.remove(id);itemIcons.put(id,result);if(!isDestroyed())render();});});return null;}
 private int[] wearableModels(){java.util.ArrayList<Integer> out=new java.util.ArrayList<>();for(String part:status.split(" \\| "))if(part.startsWith("Equipment ")){String[] slots=part.substring(10).split(",");for(String slot:slots){String[] v=slot.split(":");try{if(v.length==2&&Integer.parseInt(v[0])>=0&&Integer.parseInt(v[1])>0)for(int m:itemInfo(Integer.parseInt(v[0])).wearable[0])if(m>=0&&m!=65535)out.add(m);}catch(NumberFormatException ignored){}}}int[] result=new int[out.size()];for(int i=0;i<result.length;i++)result[i]=out.get(i);return result;}
 private String[] menuLabels;private int[] menuOps;private int menuX,menuY,menuSlot,menuId;private boolean menuGear;private String menuTitle;
 private void drawItemMenu(Canvas c,Paint p){if(menuLabels==null)return;int h=24+menuLabels.length*23;c.save();c.clipRect(menuX,menuY,menuX+210,menuY+h);p.setTextAlign(Paint.Align.LEFT);p.setColor(0xff514333);c.drawRect(menuX,menuY,menuX+210,menuY+h,p);p.setColor(0xff17130f);c.drawRect(menuX+2,menuY+2,menuX+208,menuY+23,p);p.setTextSize(13);p.setColor(0xffffd56b);c.drawText(menuTitle,menuX+7,menuY+17,p);for(int i=0;i<menuLabels.length;i++){p.setColor(0xffffffff);c.drawText(menuLabels[i],menuX+7,menuY+40+i*23,p);}c.restore();}
 private void chooseItemMenu(int x,int y){int row=(y-menuY-24)/23;String[] labels=menuLabels;menuLabels=null;if(x>=menuX&&x<menuX+210&&y>=menuY+24&&row>=0&&row<labels.length){int op=menuOps[row];if(op==-1){new AlertDialog.Builder(this).setTitle(itemInfo(menuId).name).setMessage(itemInfo(menuId).description).setPositiveButton("Close",null).show();}else if(op>0){final int[] packet={op,menuSlot,menuId,menuGear?1688:3214};if(op==87)new AlertDialog.Builder(this).setMessage("Drop "+itemInfo(menuId).name+"?").setNegativeButton("Cancel",null).setPositiveButton("Drop",(d,w)->action.set(packet)).show();else action.set(packet);}}render();}
 private WorldState.Actor actor;
 private int[][] appearanceGear(PlayerAppearance appearance){
 if(appearance==null)return new int[0][];
 int[][] gear=new int[appearance.parts.length][];
 int gender=appearance.gender==1?1:0;
 for(int i=0;i<gear.length;i++){
 int part=appearance.parts[i];
 if(part>=512&&part!=65535){
 ItemInfo item=itemInfo(part-512);
 gear[i]=new int[]{item.offset[gender],item.wearable[gender][0],item.wearable[gender][1],item.wearable[gender][2]};
 }
 }
 return gear;
 }
 private GameSurface view; private TitleAssets assets;
 private String status="Loading original game cache...";
 private boolean checking;
 private CacheMap terrain; private ItemIcons icons; private OriginalScene scene;
 private final java.util.concurrent.ExecutorService rendering = java.util.concurrent.Executors.newSingleThreadExecutor();
 private Bitmap map; private String mapKey="",mapStatus="Waiting for position"; private boolean mapLoading; private int radius=14, rotation=0; private boolean overhead=false;
 private java.util.concurrent.atomic.AtomicBoolean stop;
 private java.util.concurrent.atomic.AtomicReference<int[]> walk=new java.util.concurrent.atomic.AtomicReference<>();
 private final java.util.concurrent.atomic.AtomicReference<int[]> action=new java.util.concurrent.atomic.AtomicReference<>();
 private boolean appearanceOpen;
 private int[] destination;
 private Bitmap minimap; private final java.util.ArrayDeque<String> chatHistory=new java.util.ArrayDeque<>(); private String lastNotice="";
 private void captureChat(){String[] f=status.split(" \\| ",-1);for(int i=0;i+2<f.length;i++)if(f[i].startsWith("Chat ")){String msg=f[i+2];if(!msg.isEmpty()&&!msg.equals(lastNotice)){lastNotice=msg;chatHistory.addLast(msg);while(chatHistory.size()>50)chatHistory.removeFirst();}break;}}
 private void showChat(){new AlertDialog.Builder(this).setTitle("Game messages").setMessage(chatHistory.isEmpty()?"No messages yet":android.text.TextUtils.join("\n",chatHistory)).setPositiveButton("Close",null).show();}
 private long lastStep;
 private String movementNotice="Ready";
 private int interfaceId(){java.util.regex.Matcher m=java.util.regex.Pattern.compile("UI (-?\\d+)$").matcher(status);return m.find()?Integer.parseInt(m.group(1)):-2;}
 private void cancelWalk(String reason){destination=null;walk.set(null);stepRetries=0;previousStepX=-1;previousStepY=-1;movementNotice=reason;}
 private void reconcileMovement(){if(!status.startsWith("WORLD:"))return;if(interfaceId()!=-1||dialogueOpen())cancelWalk(interfaceId()==3559?"Character creation": "Interface open");else if(destination==null&&(movementNotice.equals("Character creation")||movementNotice.equals("Interface open")))movementNotice="Ready";}

 private int previousStepX=-1,previousStepY=-1,stepRetries;
 private void advanceWalk(){if(destination==null||!checking||!status.startsWith("WORLD:")||!status.endsWith("UI -1")||dialogueOpen())return; java.util.regex.Matcher m=java.util.regex.Pattern.compile("Player (\\d+),(\\d+) \\| Plane ([0-3])").matcher(status);if(!m.find())return;int x=Integer.parseInt(m.group(1)),y=Integer.parseInt(m.group(2)),p=Integer.parseInt(m.group(3));if(p!=destination[2]||(x==destination[0]&&y==destination[1])){cancelWalk("Ready");return;}long now=android.os.SystemClock.elapsedRealtime();if(now-lastStep<600||walk.get()!=null)return;if(x==previousStepX&&y==previousStepY){if(++stepRetries>=3){cancelWalk("Path blocked - tap another tile");return;}}else{stepRetries=0;previousStepX=x;previousStepY=y;}lastStep=now;walk.set(new int[]{x+Integer.signum(destination[0]-x),y+Integer.signum(destination[1]-y),p});}

 private int chatId(){java.util.regex.Matcher m=java.util.regex.Pattern.compile("Chat (-?\\d+)").matcher(status);return m.find()?Integer.parseInt(m.group(1)):-1;}
 private String[] chatLines(){String[] fields=status.split(" \\| ",-1);for(int i=0;i+1<fields.length;i++)if(fields[i].startsWith("Chat "))return fields[i+1].split("~",-1);return new String[0];}
 private boolean dialogueOpen(){int id=chatId();return id==2459||id==356||id==359||id==363||id==368||id==4882||id==4887||id==4893||id==4900;}
 private void tutorialDialog(){int id=chatId();String[] lines=chatLines();if(id==2459&&lines.length==2){new AlertDialog.Builder(this).setTitle("Tutorial Island").setItems(lines,(d,w)->action.set(new int[]{id,2461+w})).show();}else if(dialogueOpen()){new AlertDialog.Builder(this).setTitle("Game dialogue").setMessage(android.text.TextUtils.join("\n",lines)).setPositiveButton("Continue",(d,w)->action.set(new int[]{id,0})).setNegativeButton("Close",null).show();}}

 private void appearanceDialog(){
 if(appearanceOpen)return;appearanceOpen=true;
 LinearLayout form=new LinearLayout(this);form.setOrientation(1);
 Spinner gender=new Spinner(this);gender.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Male","Female"}));form.addView(gender);
 String[] labels={"Head","Jaw","Torso","Arms","Hands","Legs","Feet","Hair color","Torso color","Leg color","Foot color","Skin color"};
 int[][] male={{0,8},{10,17},{18,25},{26,31},{33,34},{36,40},{42,43},{0,11},{0,15},{0,15},{0,5},{0,7}};
 int[][] female={{45,54},{-1,-1},{56,60},{61,65},{67,68},{70,77},{79,80},{0,11},{0,15},{0,15},{0,5},{0,7}};
 Spinner[] choices=new Spinner[12];for(int i=0;i<12;i++){TextView label=new TextView(this);label.setText(labels[i]);form.addView(label);choices[i]=new Spinner(this);form.addView(choices[i]);}
 Runnable fill=()->{int[][] ranges=gender.getSelectedItemPosition()==1?female:male;for(int i=0;i<12;i++){java.util.ArrayList<String> values=new java.util.ArrayList<>();for(int j=ranges[i][0];j<=ranges[i][1];j++)values.add(Integer.toString(j));choices[i].setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,values));}};
 gender.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> parent,android.view.View v,int pos,long id){fill.run();}public void onNothingSelected(android.widget.AdapterView<?> parent){}});fill.run();
 ScrollView scroll=new ScrollView(this);scroll.addView(form);
 AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Character creation").setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Confirm",(d,w)->{int[] values=new int[13];values[0]=gender.getSelectedItemPosition();for(int i=0;i<12;i++)values[i+1]=Integer.parseInt(choices[i].getSelectedItem().toString());action.set(values);}).create();dialog.setOnDismissListener(d->appearanceOpen=false);dialog.show();
 }
 private float facing; private int lastPoseX=-1,lastPoseY=-1,lastPosePlane=-1; private int renderedX=-1,renderedY=-1,renderedPlane=-1,renderedRadius,renderedRotation; private boolean renderedTop;
 private void walkTap(int sx,int sy){
 if(interfaceId()!=-1||dialogueOpen())return;
 if(map==null||renderedTop!=overhead||renderedRotation!=rotation||renderedRadius!=radius)return;
 java.util.regex.Matcher m=java.util.regex.Pattern.compile("Player (\\d+),(\\d+) \\| Plane ([0-3])").matcher(status);if(!m.find())return;
 int x=Integer.parseInt(m.group(1)),y=Integer.parseInt(m.group(2)),p=Integer.parseInt(m.group(3));if(x!=renderedX||y!=renderedY||p!=renderedPlane)return;
 if(sx<0||sy<0||sx>=GameSurface.WORLD_WIDTH||sy>=GameSurface.WORLD_HEIGHT)return;
 if(overhead){
 int n=radius*2+1;
 int dx=sx*n/GameSurface.WORLD_WIDTH-radius;
 int dy=radius-sy*n/GameSurface.WORLD_HEIGHT;
 setDestination(new int[]{x+dx,y+dy,p},x,y);
 }else{
 int width=map.getWidth(),height=map.getHeight(),r=radius,rot=rotation;
 float heading=facing;
 int[] gear=wearableModels();
 WorldState.Actor pose=actor;int[][] parts=appearanceGear(pose==null?null:pose.appearance);
 int pickX=sx*width/GameSurface.WORLD_WIDTH,pickY=sy*height/GameSurface.WORLD_HEIGHT;
 rendering.execute(()->{
 try{
 int[] target=scene.render(x,y,p,r,rot,heading,gear,pose,parts,width,height,renderCycle(),pickX,pickY);
 runOnUiThread(()->{
 if(!isDestroyed()&&checking&&interfaceId()==-1&&!dialogueOpen()&&renderedX==x&&renderedY==y&&renderedPlane==p&&!overhead&&rotation==rot&&radius==r)
 setDestination(target,x,y);
 });
 }catch(Exception error){android.util.Log.w("Scapegod","Scene picking failed",error);}
 });
 }
 }
 private void setDestination(int[] target,int x,int y){
 if(target==null||(target[0]==x&&target[1]==y))return;
 movementNotice="Ready";destination=target;lastStep=0;previousStepX=-1;previousStepY=-1;stepRetries=0;advanceWalk();
 }
 private int renderCycle(){return (int)(android.os.SystemClock.elapsedRealtime()/20);}

 private void immersive(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)immersive();}
 public void onCreate(Bundle b){super.onCreate(b);immersive();view=new GameSurface(this);setContentView(view);
 view.setInput(new GameSurface.Input(){public void pointer(int a,int x,int y,int button){if(a==MotionEvent.ACTION_UP&&menuLabels!=null){chooseItemMenu(x,y);return;}if(a==MotionEvent.ACTION_UP&&button==1&&checking&&status.endsWith("UI 15244")&&y<430){action.set(new int[]{15108});return;}if(a==MotionEvent.ACTION_UP&&button==1&&checking&&status.endsWith("UI 3559")&&y<430){appearanceDialog();return;}if(a==MotionEvent.ACTION_UP&&button==1&&checking&&status.endsWith("UI -1")&&dialogueOpen()&&y<430){tutorialDialog();return;}if(a==MotionEvent.ACTION_UP&&button==1&&checking&&status.startsWith("WORLD:")&&hudTab==0&&x>=545&&y>=12&&y<135){overhead=!overhead;refreshMap();return;}if(a==MotionEvent.ACTION_UP&&button==1&&checking&&status.startsWith("WORLD:")&&y>=375&&y<430){showChat();return;}if(a==MotionEvent.ACTION_UP&&checking&&status.startsWith("WORLD:")&&hudTab>=2&&x>=548&&y>=70&&y<249){itemMenu(x,y);return;}if(a==MotionEvent.ACTION_UP&&button==1&&checking&&status.startsWith("WORLD:")&&x>=545&&y>=250&&y<270){hudTab=Math.min(3,(x-545)/52);render();return;}if(a==MotionEvent.ACTION_UP&&button==1&&checking&&status.startsWith("WORLD:")&&x>=545&&y>=270&&y<365){if(y<315)rotation=(rotation+1)&3;else overhead=!overhead;refreshMap();return;}if(a==MotionEvent.ACTION_UP&&button==1&&checking&&y>=430){destination=null;if(stop!=null)stop.set(true);return;}if(a==MotionEvent.ACTION_UP&&button==1&&checking&&status.startsWith("WORLD:")){walkTap(x,y);return;}if(a==MotionEvent.ACTION_UP&&button==1&&assets!=null&&y>=275&&y<=345){if(x>=215&&x<382)showLogin(true);else if(x>=382&&x<=550)showLogin(false);}}public void viewportChanged(){mapKey="";refreshMap();}public void rotate(int direction){if(checking&&status.startsWith("WORLD:")&&!overhead&&menuLabels==null){rotation=(rotation+direction)&3;refreshMap();}}public void zoom(float f){if(checking&&status.startsWith("WORLD:")){radius=Math.max(8,Math.min(32,Math.round(radius/f)));refreshMap();}}});
 render();
 new Thread(()->{try{CacheProbe.inspect(this);try{loadItems();}catch(Exception ignored){}TitleAssets a=TitleAssets.load(this);runOnUiThread(()->{assets=a;status="Choose New User or Existing User";render();});}catch(Exception e){runOnUiThread(()->{status="Asset error: "+e.toString();render();});}}).start();}
 private EditText field(LinearLayout form,String hint,int type,String value){EditText e=new EditText(this);e.setHint(hint);e.setInputType(type);e.setSingleLine(true);e.setText(value);form.addView(e);return e;}
 private void showLogin(boolean fresh){
 if(checking)return;
 LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);int pad=(int)(20*getResources().getDisplayMetrics().density);form.setPadding(pad,0,pad,0);
 EditText user=field(form,"Username",InputType.TYPE_CLASS_TEXT,"");
 EditText pass=field(form,"Password",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,"");
 EditText host=field(form,"Server hostname or IP",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI,getPreferences(0).getString("host","scapegod-server.onrender.com"));
 EditText port=field(form,"Server port (443 = secure WebSocket)",InputType.TYPE_CLASS_NUMBER,getPreferences(0).getString("port","443"));
 TextView note=new TextView(this);note.setText("Use a disposable test account and a unique password. Connect to your Scapegod world.");form.addView(note);
 ScrollView scroll=new ScrollView(this);scroll.addView(form);
 AlertDialog dialog=new AlertDialog.Builder(this).setTitle(fresh?"New User":"Existing User").setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Connect to world",null).create();
 dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn->{
 String h=host.getText().toString().trim();int n;
 try{n=Integer.parseInt(port.getText().toString());if(n<1||n>65535)throw new NumberFormatException();}catch(NumberFormatException ex){port.setError("Enter port 1-65535");return;}
 if(h.isEmpty()||h.contains("/")||h.contains(" ")){host.setError("Enter a hostname or IP");return;}
 getPreferences(0).edit().putString("host",h).putString("port",Integer.toString(n)).apply();
 String u=user.getText().toString().trim(),pw=pass.getText().toString();if(!u.matches("[A-Za-z0-9 _]{1,12}")){user.setError("Use 1-12 letters, numbers or spaces");return;}if(!pw.matches("[!-~]{6,20}")){pass.setError("Use 6-20 printable ASCII characters");return;}if(n!=443){port.setError("Account login requires secure port 443");return;}pass.setText("");dialog.dismiss();checkServer(h,n,u,pw);
 }));dialog.show();
 }
 private void checkServer(String host,int port,String username,String password){checking=true;status="Checking server connection (may take 90 seconds)...";render();
 cancelWalk("Ready");lastPoseX=-1;lastPoseY=-1;lastPosePlane=-1;actor=null;chatHistory.clear();lastNotice="";mapKey="";walk.set(null);action.set(null);stop=new java.util.concurrent.atomic.AtomicBoolean();final java.util.concurrent.atomic.AtomicBoolean token=stop;
 new Thread(()->{try{AccountLogin.session(host,username,password,(message,pose)->runOnUiThread(()->{if(!isFinishing()&&stop==token){status=message;actor=pose;captureChat();reconcileMovement();advanceWalk();refreshMap();render();}}),token,walk,action);}catch(Exception e){runOnUiThread(()->{status="Session failed: "+e.getClass().getSimpleName();render();});}finally{runOnUiThread(()->{checking=false;if(token.get()&&!status.startsWith("Packet error")&&!status.startsWith("Server closed")&&!status.startsWith("Connection lost"))status="Session disconnected";if(!isFinishing())render();});}}).start();}
 @Override protected void onDestroy(){if(stop!=null)stop.set(true);rendering.shutdownNow();super.onDestroy();}
 private void refreshMap(){
 if(!checking||mapLoading||isDestroyed())return;
 java.util.regex.Matcher m=java.util.regex.Pattern.compile("Player (\\d+),(\\d+) \\| Plane ([0-3])").matcher(status);
 if(!m.find())return;
 int x=Integer.parseInt(m.group(1)),y=Integer.parseInt(m.group(2)),plane=Integer.parseInt(m.group(3)),r=radius,rot=rotation; final boolean top=overhead;
 if(lastPosePlane==plane&&lastPoseX>=0&&(x!=lastPoseX||y!=lastPoseY)&&Math.abs(x-lastPoseX)<=2&&Math.abs(y-lastPoseY)<=2){
 facing=(float)Math.atan2(-(x-lastPoseX),y-lastPoseY);
 }
 lastPoseX=x;lastPoseY=y;lastPosePlane=plane;
 final int[] gear=wearableModels();
 final float heading=facing;
 final WorldState.Actor pose=actor;
 final int[][] parts=appearanceGear(pose==null?null:pose.appearance);
 final int width=view.sceneWidth(),height=view.sceneHeight(),cycle=renderCycle();
 if(width<2||height<2)return;
 String key=x+","+y+","+plane+","+r+","+rot+","+top+","+width+","+height+java.util.Arrays.toString(gear);
 if(top&&key.equals(mapKey)&&map!=null)return;
 boolean updateMinimap=x!=renderedX||y!=renderedY||plane!=renderedPlane||minimap==null;
 mapKey=key;mapLoading=true;
 final java.util.concurrent.atomic.AtomicBoolean session=stop;
 rendering.execute(()->{
 Bitmap next=null,mini=null;
 String message="";
 try{
 if(terrain==null)terrain=new CacheMap(this);
 if(scene==null)scene=new OriginalScene(new java.io.File(getFilesDir(),"cache"));
 if(top)next=terrain.map(x,y,plane,r);
 else next=Bitmap.createBitmap(scene.render(x,y,plane,r,rot,heading,gear,pose,parts,width,height,cycle,-1,-1),width,height,Bitmap.Config.ARGB_8888);
 if(updateMinimap)mini=terrain.map(x,y,plane,8);
 }catch(Exception error){
 android.util.Log.w("Scapegod","Scene rendering failed",error);
 message="Scene unavailable: "+error.getMessage();
 }
 final Bitmap result=next,small=mini;
 final String info=message;
 runOnUiThread(()->{
 mapLoading=false;
 if(isDestroyed()||stop!=session||!checking){
 if(result!=null)result.recycle();
 if(small!=null)small.recycle();
 if(!isDestroyed())refreshMap();
 return;
 }
 map=result;
 if(small!=null)minimap=small;
 renderedX=x;renderedY=y;renderedPlane=plane;renderedRadius=r;renderedRotation=rot;renderedTop=top;mapStatus=info;
 render();
 view.postDelayed(()->{if(!isDestroyed())refreshMap();},result==null?500:80);
 });
 });
 }

 private int hudTab=0;
 private void render(){
 boolean world=checking&&status.startsWith("WORLD:");
 Canvas c=new Canvas(hud);c.drawColor(world?Color.TRANSPARENT:Color.BLACK,PorterDuff.Mode.SRC);Paint p=new Paint(3);
 if(checking&&status.startsWith("WORLD:")){
 p.setColor(0xff40392c);c.drawRect(545,12,753,365,p);c.drawRect(12,375,753,430,p);
 if(assets!=null&&assets.chat!=null)c.drawBitmap(assets.chat,null,new RectF(12,375,753,430),p);
 p.setTextSize(15);c.save();c.clipRect(548,12,750,265);
 p.setColor(0xffe8cf91);c.drawText(hudTab==0?"Minimap":hudTab==1?"Skills":hudTab==2?"Inventory":"Equipment",558,30,p);if(minimap!=null){c.drawBitmap(minimap,null,new RectF(600,38,698,136),p);if(assets!=null&&assets.minimap!=null)c.drawBitmap(assets.minimap,null,new RectF(592,32,706,142),p);p.setColor(Color.YELLOW);c.drawCircle(649,87,3,p);p.setColor(0xffe8cf91);}
 String[] parts=status.substring(6).split(" \\| ");int line=157;
 for(String part:parts){if(part.startsWith("Player ")||part.startsWith("HP ")||part.startsWith("Plane ")){c.drawText(part,558,line,p);line+=18;}}
 p.setColor(0xff65543a);c.drawRect(558,210,740,222,p);p.setColor(0xffb84a36);int hp=0;for(String part:parts)if(part.startsWith("HP "))try{hp=Integer.parseInt(part.substring(3));}catch(NumberFormatException ignored){}c.drawRect(558,210,558+182*Math.min(10,Math.max(0,hp))/10f,222,p);
 p.setColor(0xffe8cf91);p.setTextSize(13);c.drawText(destination==null?movementNotice:"Walking to destination",558,245,p);p.setTextSize(15);
 c.restore();p.setTextSize(11);String[] tabs={"Map","Skills","Items","Gear"};for(int i=0;i<4;i++){p.setColor(i==hudTab?0xff8b7146:0xff514332);c.drawRect(545+i*52,250,596+i*52,269,p);p.setColor(0xffe8cf91);if(assets!=null&&assets.tabs[i]!=null)c.drawBitmap(assets.tabs[i],null,new RectF(547+i*52,251,565+i*52,268),p);p.setTextSize(10);c.drawText(tabs[i],566+i*52,263,p);}if(hudTab!=0){p.setColor(0xff40392c);c.drawRect(548,32,750,249,p);if(assets!=null&&assets.inventory!=null)c.drawBitmap(assets.inventory,null,new RectF(548,32,750,249),p);p.setColor(0xffe8cf91);p.setTextSize(13);if(hudTab==1){String[] names={"Attack","Defence","Strength","Hitpoints","Ranged","Prayer","Magic","Cooking","Woodcutting","Fletching","Fishing","Firemaking","Crafting","Smithing","Mining","Herblore","Agility","Thieving","Slayer","Farming","Runecraft"};String[] lv=new String[0];for(String part:parts)if(part.startsWith("Levels "))lv=part.substring(7).split(",");for(int i=0;i<names.length;i++){int col=i%3,row=i/3;int xx=550+col*66,yy=35+row*30;p.setColor(0xff65543a);c.drawRect(xx,yy,xx+64,yy+28,p);p.setColor(0xffe8cf91);p.setTextSize(9);if(assets!=null&&assets.skills[i]!=null)c.drawBitmap(assets.skills[i],null,new RectF(xx+2,yy+3,xx+22,yy+25),p);p.setTextSize(Math.min(9f,9f*39f/Math.max(39f,p.measureText(names[i]))));c.save();c.clipRect(xx+23,yy,xx+63,yy+13);c.drawText(names[i],xx+23,yy+10,p);c.restore();p.setTextSize(14);c.drawText(i<lv.length?lv[i]:"-",xx+30,yy+24,p);}}else{String prefix=hudTab==2?"Inventory ":"Equipment ";String data="pending";for(String part:parts)if(part.startsWith(prefix))data=part.substring(prefix.length());c.drawText(hudTab==2?"Inventory":"Equipment",555,49,p);c.drawText(data.equals("pending")?"Waiting for server":"Live server items",555,65,p);String[] slots=data.split(",");int[] gearIds={0,1,2,3,4,5,7,9,10,12,13};int[] gearX={627,578,627,578,627,676,627,578,627,676,676};int[] gearY={72,106,106,140,140,140,174,208,208,208,106};String[] gearNames={"Head","Cape","Neck","Weapon","Body","Shield","Legs","Hands","Feet","Ring","Ammo"};for(int k=0;k<(hudTab==2?28:gearIds.length);k++){int i=hudTab==2?k:gearIds[k];int xx=hudTab==2?555+(i%4)*47:gearX[k],yy=hudTab==2?75+(i/4)*24:gearY[k];p.setColor(0xff65543a);c.drawRect(xx,yy,xx+43,yy+21,p);if(hudTab==3&&(i>=slots.length||slots[i].startsWith("-1:")||!slots[i].contains(":"))){p.setColor(0xffd2bd92);p.setTextSize(9);c.drawText(gearNames[k],xx+3,yy+14,p);}if(i<slots.length&&!slots[i].startsWith("-1:")&&slots[i].contains(":")){String[] v=slots[i].split(":");p.setColor(0xffffdf80);p.setTextSize(10);int itemId=Integer.parseInt(v[0]);String name=itemInfo(itemId).name;Bitmap icon=itemIcon(itemId);if(icon!=null){c.drawBitmap(icon,null,new RectF(xx+10,yy,xx+31,yy+21),p);if(v.length>1&&!v[1].equals("1")){p.setTextSize(9);c.drawText(v[1],xx+1,yy+9,p);}continue;}p.setTextSize(9);c.save();c.clipRect(xx+1,yy,xx+42,yy+12);c.drawText(name,xx+2,yy+10,p);c.restore();if(v.length>1)c.drawText("x"+v[1],xx+2,yy+20,p);}}}}p.setTextSize(15);p.setColor(0xff65543a);c.drawRect(552,270,745,310,p);c.drawRect(552,320,745,360,p);p.setColor(0xffe8cf91);c.drawText("Rotate camera",563,295,p);c.drawText(overhead?"Return to 3D":"Open world map",563,345,p);
 p.setColor(assets!=null&&assets.chat!=null?0xff302519:0xffe8cf91);p.setTextSize(15);c.drawText(status.endsWith("UI 15244")?"Tap Click Here to Play":status.endsWith("UI 3559")?"Tap world to customize your character":dialogueOpen()?"Tap world to open tutorial dialogue":"Tap to walk | Swipe to rotate | Pinch to zoom",20,420,p);
 c.save();c.clipRect(20,375,745,405);String notice=mapStatus;for(int i=0;i+2<parts.length;i++)if(parts[i].startsWith("Chat ")&&!parts[i+2].isEmpty())notice=parts[i+2];c.drawText(notice,20,397,p);c.restore();
 if(status.endsWith("UI 15244")){p.setColor(0xff30291d);c.drawRect(100,100,445,285,p);p.setColor(0xffe8cf91);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(22);c.drawText("Welcome to Scapegod",272,145,p);p.setColor(0xff65543a);c.drawRect(135,185,410,250,p);p.setColor(0xffffdf80);c.drawText("Click Here to Play",272,225,p);p.setTextAlign(Paint.Align.LEFT);}
 }else if(assets!=null){Bitmap bg=assets.background;float dw=bg.getWidth()*503f/bg.getHeight();
 c.drawBitmap(bg,null,new RectF(0,0,dw,503),p);c.save();c.translate(765,0);c.scale(-1,1);c.drawBitmap(bg,null,new RectF(0,0,dw,503),p);c.restore();
 c.drawBitmap(assets.box,(765-assets.box.getWidth())/2f,180,p);
 c.drawBitmap(assets.button,302-assets.button.getWidth()/2f,290,p);
 c.drawBitmap(assets.button,462-assets.button.getWidth()/2f,290,p);
 p.setColor(0xffffd700);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(24);c.drawText("Welcome to Scapegod",382,225,p);p.setTextSize(15);c.drawText("New User",302,315,p);c.drawText("Existing User",462,315,p);
 }
 p.setTextAlign(Paint.Align.CENTER);p.setColor(0xffe8cf91);p.setTextSize(15);c.drawText(status.startsWith("WORLD:")?"Scapegod | Live world":status,382,480,p);if(checking)c.drawText("Tap here to disconnect",382,440,p);
 drawItemMenu(c,p);
 view.submitFrame(hud,world,map,renderedTop);
 }
private void itemMenu(int x,int y){boolean gear=hudTab==3;int slot=-1;if(!gear){for(int i=0;i<28;i++){int xx=555+(i%4)*47,yy=75+(i/4)*24;if(x>=xx&&x<xx+43&&y>=yy&&y<yy+21)slot=i;}}else{int[] ids={0,1,2,3,4,5,7,9,10,12,13},xs={627,578,627,578,627,676,627,578,627,676,676},ys={72,106,106,140,140,140,174,208,208,208,106};for(int i=0;i<ids.length;i++)if(x>=xs[i]&&x<xs[i]+43&&y>=ys[i]&&y<ys[i]+21)slot=ids[i];}if(slot<0)return;String prefix=gear?"Equipment ":"Inventory ";for(String part:status.split(" \\| ")){if(!part.startsWith(prefix))continue;String[] slots=part.substring(prefix.length()).split(",");if(slot>=slots.length)return;String[] v=slots[slot].split(":");if(v.length!=2)return;try{int id=Integer.parseInt(v[0]);if(id<0||Integer.parseInt(v[1])<=0)return;ItemInfo info=itemInfo(id);java.util.ArrayList<String> labels=new java.util.ArrayList<>();java.util.ArrayList<Integer> ops=new java.util.ArrayList<>();if(gear){labels.add("Remove");ops.add(145);}else{for(int j=0;j<2;j++)if(info.actions[j]!=null){labels.add(info.actions[j]);ops.add(j==0?122:41);}labels.add("Drop");ops.add(87);}labels.add("Examine");ops.add(-1);labels.add("Cancel");ops.add(0);menuLabels=labels.toArray(new String[0]);menuOps=new int[ops.size()];for(int j=0;j<ops.size();j++)menuOps[j]=ops.get(j);menuTitle=info.name;menuSlot=slot;menuId=id;menuGear=gear;menuX=545;menuY=Math.max(12,Math.min(y,365-24-menuLabels.length*23));render();}catch(NumberFormatException ignored){}return;}}
}
