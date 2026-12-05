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

 private void chooseItemMenu(int x,int y){int row=(y-menuY-MobileHud.MENU_HEADER)/MobileHud.MENU_ROW;String[] labels=menuLabels;menuLabels=null;if(x>=menuX&&x<menuX+MobileHud.MENU_WIDTH&&y>=menuY+MobileHud.MENU_HEADER&&row>=0&&row<labels.length){int op=menuOps[row];if(op==-1){new AlertDialog.Builder(this).setTitle(itemInfo(menuId).name).setMessage(itemInfo(menuId).description).setPositiveButton("Close",null).show();}else if(op>0){final int[] packet={op,menuSlot,menuId,menuGear?1688:3214};if(op==87)new AlertDialog.Builder(this).setMessage("Drop "+itemInfo(menuId).name+"?").setNegativeButton("Cancel",null).setPositiveButton("Drop",(d,w)->action.set(packet)).show();else action.set(packet);}}render();}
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
 private Bitmap map; private String mapStatus="Waiting for position"; private boolean mapLoading; private int radius=14, rotation=0; private boolean overhead=false;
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
 private void reconcileMovement(){if(!status.startsWith("WORLD:"))return;if(worldBlocked())cancelWalk(interfaceId()==3559?"Character creation": "Interface open");else if(destination==null&&(movementNotice.equals("Character creation")||movementNotice.equals("Interface open")))movementNotice="Ready";}

 private int previousStepX=-1,previousStepY=-1,stepRetries;
 private void advanceWalk(){if(destination==null||!checking||!status.startsWith("WORLD:")||worldBlocked())return; java.util.regex.Matcher m=java.util.regex.Pattern.compile("Player (\\d+),(\\d+) \\| Plane ([0-3])").matcher(status);if(!m.find())return;int x=Integer.parseInt(m.group(1)),y=Integer.parseInt(m.group(2)),p=Integer.parseInt(m.group(3));if(p!=destination[2]||(x==destination[0]&&y==destination[1])){cancelWalk("Ready");return;}long now=android.os.SystemClock.elapsedRealtime();if(now-lastStep<600||walk.get()!=null)return;if(x==previousStepX&&y==previousStepY){if(++stepRetries>=3){cancelWalk("Path blocked - tap another tile");return;}}else{stepRetries=0;previousStepX=x;previousStepY=y;}lastStep=now;walk.set(new int[]{x+Integer.signum(destination[0]-x),y+Integer.signum(destination[1]-y),p});}

 private int chatId(){java.util.regex.Matcher m=java.util.regex.Pattern.compile("Chat (-?\\d+)").matcher(status);return m.find()?Integer.parseInt(m.group(1)):-1;}
 private String[] chatLines(){String[] fields=status.split(" \\| ",-1);for(int i=0;i+1<fields.length;i++)if(fields[i].startsWith("Chat "))return fields[i+1].split("~",-1);return new String[0];}
 private boolean worldBlocked(){return interfaceId()!=-1||chatId()!=-1;}
 private boolean dialogueOpen(){return DialogueProtocol.isDialogue(chatId());}
 private void tutorialDialog(){
 int id=chatId();
 String[] lines=chatLines();
 if(DialogueProtocol.hasOptions(id)){
 int[] fields=DialogueProtocol.textFields(id);
 if(lines.length==fields.length)new AlertDialog.Builder(this).setTitle("Choose a response")
     .setItems(lines,(dialog,choice)->action.set(new int[]{id,fields[choice]})).show();
 }else if(DialogueProtocol.isDialogue(id)){
 new AlertDialog.Builder(this).setTitle("Game dialogue").setMessage(android.text.TextUtils.join("\n",lines))
     .setPositiveButton("Continue",(dialog,choice)->action.set(new int[]{id,0}))
     .setNegativeButton("Close",null).show();
 }
 }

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
 private final java.util.concurrent.atomic.AtomicReference<WorldAction> worldAction=new java.util.concurrent.atomic.AtomicReference<>();
 private java.util.List<OriginalScene.Target> sceneTargets=java.util.Collections.emptyList();
 private int cameraYaw=256,cameraPitch=288;
 private float cameraZoom=14;
 private int selectedSpell;
 private boolean chatCollapsed;

 private java.util.Map<Integer,Integer> groundModels(WorldState.Actor pose){
 java.util.Map<Integer,Integer> result=new java.util.HashMap<>();
 if(pose!=null&&pose.world!=null)for(LiveWorld.TileEntity item:pose.world.items)result.put(item.id,itemInfo(item.id).model);
 return result;
 }
 private java.util.Map<PlayerAppearance,int[][]> remoteGear(WorldState.Actor pose){
 java.util.Map<PlayerAppearance,int[][]> result=new java.util.HashMap<>();
 if(pose!=null&&pose.world!=null)for(LiveWorld.Entity entity:pose.world.entities)
 if(entity.appearance!=null)result.put(entity.appearance,appearanceGear(entity.appearance));
 return result;
 }

 private void worldTap(int sx,int sy,int button){
 if(worldBlocked()||map==null||sx<0||sy<0
         ||sx>=GameSurface.WORLD_WIDTH||sy>=GameSurface.WORLD_HEIGHT)return;
 if(renderedTop!=overhead)return;
 int x=renderedX,y=renderedY,p=renderedPlane;
 if(overhead){
 if(button==1){
 int n=renderedRadius*2+1;
 setDestination(new int[]{x+sx*n/GameSurface.WORLD_WIDTH-renderedRadius,y+renderedRadius-sy*n/GameSurface.WORLD_HEIGHT,p},x,y);
 }
 return;
 }
 int width=map.getWidth(),height=map.getHeight();
 int pickX=sx*width/GameSurface.WORLD_WIDTH,pickY=sy*height/GameSurface.WORLD_HEIGHT;
 java.util.List<OriginalScene.Target> candidates=new java.util.ArrayList<>();
 for(OriginalScene.Target target:sceneTargets){
 if(target.actions==null||target.id<0)continue;
 int tolerance=Math.max(8,Math.min(30,28000/target.depth));
 if(Math.abs(pickX-target.screenX)<=tolerance && pickY>=target.screenY-6
         &&pickY<=target.screenY+(target.kind==LiveWorld.LOOT?10:tolerance*2))candidates.add(target);
 }
 candidates.sort(java.util.Comparator.comparingInt(target->target.depth));
 if(button==1&&!candidates.isEmpty()){
 if(chooseWorldAction(candidates.get(0)))return;
 }
 int r=renderedRadius,rot=renderedRotation,yaw=renderedYaw,pitch=renderedPitch;
 float heading=facing,zoom=renderedZoom;
 int[] gear=wearableModels();
 java.util.concurrent.atomic.AtomicBoolean session=stop;
 WorldState.Actor pose=actor;
 int[][] parts=appearanceGear(pose==null?null:pose.appearance);
 java.util.Map<Integer,Integer> models=groundModels(pose);
 java.util.Map<PlayerAppearance,int[][]> remote=remoteGear(pose);
 rendering.execute(()->{
 try{
 scene.configure(yaw,pitch,zoom,models,remote);
 int[] tile=scene.render(x,y,p,r,rot,heading,gear,pose,parts,width,height,renderCycle(),pickX,pickY);
 for(OriginalScene.Target target:scene.objectsAt(tile))candidates.add(target);
 runOnUiThread(()->{
 if(isDestroyed()||stop!=session||!inWorld()||worldBlocked()||overhead||renderedPlane!=p)return;
 if(button==2)showWorldMenu(candidates,tile,x,y);
 else if(candidates.isEmpty()||!chooseWorldAction(candidates.get(0)))setDestination(tile,x,y);
 });
 }catch(Exception error){android.util.Log.w("Scapegod","Scene picking failed",error);}
 });
 }
 private boolean chooseWorldAction(OriginalScene.Target target){
 for(int i=0;i<target.actions.length;i++){
 String label=target.actions[i];
 int opcode=worldOpcode(target,i);
 if(label!=null&&opcode!=0){sendWorld(target,opcode);return true;}
 }
 return false;
 }
 private int worldOpcode(OriginalScene.Target target,int option){
 switch(target.kind){
 case LiveWorld.OBJECT:return option<WorldAction.OBJECT_OPTIONS.length?WorldAction.OBJECT_OPTIONS[option]:0;
 case LiveWorld.NPC:
 if(target.actions[option]!=null&&target.actions[option].equalsIgnoreCase("Attack"))return selectedSpell==0?72:131;
 if(selectedSpell!=0)return 131;
 return option<WorldAction.NPC_OPTIONS.length?WorldAction.NPC_OPTIONS[option]:0;
 case LiveWorld.PLAYER:return 128;
 case LiveWorld.LOOT:return 236;
 default:return 0;
 }
 }
 private void sendWorld(OriginalScene.Target target,int opcode){
 cancelWalk("Ready");
 worldAction.set(new WorldAction(opcode,target.id,target.x,target.y,target.plane,selectedSpell));
 if(opcode==131)selectedSpell=0;
 }
 private void showWorldMenu(java.util.List<OriginalScene.Target> targets,int[] tile,int x,int y){
 java.util.List<String> labels=new java.util.ArrayList<>();
 java.util.List<Runnable> commands=new java.util.ArrayList<>();
 java.util.Set<String> keys=new java.util.HashSet<>();
 for(OriginalScene.Target target:targets){
 if(!keys.add(target.kind+":"+target.id+":"+target.x+":"+target.y))continue;
 String name=target.kind==LiveWorld.LOOT?itemInfo(target.id).name:target.name;
 for(int i=0;i<target.actions.length;i++){
 int opcode=worldOpcode(target,i);
 if(target.actions[i]!=null&&opcode!=0){
 labels.add((opcode==131?"Cast on":target.actions[i])+" "+name);
 commands.add(()->sendWorld(target,opcode));
 if(opcode==131)break;
 }
 }
 }
 if(tile!=null){labels.add("Walk here");commands.add(()->setDestination(tile,x,y));}
 if(!labels.isEmpty())new AlertDialog.Builder(this).setTitle("World actions")
     .setItems(labels.toArray(new String[0]),(dialog,index)->commands.get(index).run())
     .setNegativeButton("Cancel",null).show();
 }

 private void setDestination(int[] target,int x,int y){
 if(target==null||(target[0]==x&&target[1]==y))return;
 movementNotice="Ready";destination=target;lastStep=0;previousStepX=-1;previousStepY=-1;stepRetries=0;advanceWalk();
 }
 private int renderCycle(){return (int)(android.os.SystemClock.elapsedRealtime()/20);}

 private void immersive(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)immersive();}
 public void onCreate(Bundle b){super.onCreate(b);immersive();view=new GameSurface(this);setContentView(view);
 view.setInput(new GameSurface.Input() {
     @Override public void pointer(int action, int x, int y, int button) {
         if (action == MotionEvent.ACTION_UP) handleTap(x, y, button);
     }

     @Override public void viewportChanged() {
         refreshMap();
     }

     @Override public void rotate(int direction) {
         if (inWorld() && !overhead && menuLabels == null) rotateCamera(direction);
     }

     @Override public void drag(float dx,float dy) {
         if(inWorld()&&!overhead&&menuLabels==null){
             cameraYaw=(cameraYaw+Math.round(dx*1024))&2047;
             cameraPitch=Math.max(128,Math.min(383,cameraPitch+Math.round(dy*300)));
             refreshMap();
         }
     }

     @Override public void zoom(float factor) {
         if (inWorld()) {
             cameraZoom=Math.max(8f,Math.min(32f,cameraZoom/factor));
             radius=Math.round(cameraZoom);
             refreshMap();
         }
     }
 });

 render();
 new Thread(()->{try{CacheProbe.inspect(this);try{loadItems();}catch(Exception ignored){}TitleAssets a=TitleAssets.load(this);runOnUiThread(()->{assets=a;status="Choose New User or Existing User";render();});}catch(Exception e){runOnUiThread(()->{status="Asset error: "+e.toString();render();});}}).start();}
 private boolean inWorld() {
     return checking && status.startsWith("WORLD:");
 }

 private void rotateCamera(int direction) {
     rotation = (rotation + direction) & 3;
     cameraYaw=(cameraYaw+direction*512)&2047;
     refreshMap();
 }

 private void handleTap(int x, int y, int button) {
     if (menuLabels != null) {
         chooseItemMenu(x, y);
         return;
     }
     if (!inWorld()) {
         if (button != 1) return;
         if (checking && y >= 420) {
             disconnect();
         } else if (!checking && assets != null && y >= 275 && y <= 345) {
             if (x >= 215 && x < 382) showLogin(true);
             else if (x >= 382 && x <= 550) showLogin(false);
         }
         return;
     }

     if(button==1 && (chatCollapsed?HudLayout.CHAT_OPEN:HudLayout.CHAT_TOGGLE).contains(x,y)){
         chatCollapsed=!chatCollapsed;
         view.collapseChat(chatCollapsed);
         render();
         return;
     }
     if (button == 1 && (chatCollapsed?HudLayout.LOGOUT_CLOSED:HudLayout.LOGOUT).contains(x, y)) {
         disconnect();
         return;
     }
     if (button == 1 && !chatCollapsed && HudLayout.CHAT.contains(x, y)) {
         if (dialogueOpen() && interfaceId() == -1) tutorialDialog();
         else showChat();
         return;
     }
     if (x >= HudLayout.SIDEBAR_X) {
         HudLayout.Tab selected = HudLayout.tabAt(x, y);
         if (button == 1 && selected != null) {
             hudTab = selected;
             render();
         } else if (button == 1 && hudTab == HudLayout.Tab.MAP && HudLayout.MAP.contains(x, y)) {
             overhead = !overhead;
             render();
             refreshMap();
         } else if (button == 1 && hudTab == HudLayout.Tab.MAP && HudLayout.ROTATE.contains(x, y)) {
             rotateCamera(1);
         } else if(button==1 && hudTab.ordinal()>=HudLayout.Tab.COMBAT.ordinal()
                 && interfaceId()==-1 && !dialogueOpen()){
             String[] options=hudOptions();
             for(int i=0;i<options.length;i++)if(HudLayout.option(i).contains(x,y)){
                 interfaceOption(i);
                 break;
             }
         } else {
             int slot = HudLayout.itemAt(hudTab, x, y);
             if (slot >= 0 && interfaceId() == -1 && !dialogueOpen()) {
                 itemMenu(slot, y, hudTab == HudLayout.Tab.EQUIPMENT);
             }
         }
         return;
     }
     if (y >= GameSurface.WORLD_HEIGHT) return;
     if(button==2){
         worldTap(x,y,button);
         return;
     }
     if (interfaceId() == 15244) {
         action.set(new int[]{15108});
     } else if (interfaceId() == 3559) {
         appearanceDialog();
     } else if (interfaceId() == 8134) {
         showJournal();
     } else if (interfaceId() == -1 && dialogueOpen()) {
         tutorialDialog();
     } else if (worldBlocked()) {
         dismissWorldInterface();
     } else {
         worldTap(x, y, button);
     }
 }

 private void dismissWorldInterface() {
     worldAction.set(new WorldAction(130,0,0,0,-1,0));
 }

 private String[] hudOptions(){
 switch(hudTab){
 case COMBAT:return WorldInterfaces.STYLE_NAMES;
 case PRAYER:return new String[]{"Open prayer list"};
 case MAGIC:return WorldInterfaces.SPELL_NAMES;
 case QUESTS:return new String[]{"Open quest list"};
 default:return new String[0];
 }
 }

 private void interfaceOption(int index){
 switch(hudTab){
 case COMBAT:
     worldAction.set(WorldAction.button(WorldInterfaces.STYLE[index]));
     break;
 case PRAYER:
     new AlertDialog.Builder(this).setTitle("Prayer")
         .setItems(WorldInterfaces.PRAYER_NAMES,(dialog,choice)->worldAction.set(WorldAction.button(WorldInterfaces.PRAYER[choice])))
         .setNegativeButton("Close",null).show();
     break;
 case MAGIC:
     selectedSpell=WorldInterfaces.SPELL[index];
     render();
     break;
 case QUESTS:
     java.util.Map<Integer,String> labels=actor==null||actor.world==null?null:actor.world.labels;
     new AlertDialog.Builder(this).setTitle("Quest journal")
         .setItems(WorldInterfaces.questNames(labels),(dialog,choice)->worldAction.set(WorldAction.button(WorldInterfaces.QUEST[choice][0])))
         .setNegativeButton("Close",null).show();
     break;
 default: break;
 }
 }

 private void showJournal(){
 if(actor==null||actor.world==null)return;
 java.util.Map<Integer,String> labels=actor.world.labels;
 StringBuilder journal=new StringBuilder();
 for(int i=8147;i<=8195;i++){
     String line=labels.get(i);
     if(line!=null&&!line.isEmpty())journal.append(line).append('\n');
 }
 new AlertDialog.Builder(this).setTitle(labels.getOrDefault(8144,"Quest journal"))
     .setMessage(journal).setPositiveButton("Close",(dialog,choice)->dismissWorldInterface())
     .setOnCancelListener(dialog->dismissWorldInterface()).show();
 }

 private void disconnect() {
     destination = null;
     if (stop != null) stop.set(true);
 }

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
 cancelWalk("Ready");lastPoseX=-1;lastPoseY=-1;lastPosePlane=-1;actor=null;chatHistory.clear();lastNotice="";walk.set(null);action.set(null);worldAction.set(null);rendering.execute(()->scene=null);sceneTargets=java.util.Collections.emptyList();stop=new java.util.concurrent.atomic.AtomicBoolean();final java.util.concurrent.atomic.AtomicBoolean token=stop;
 new Thread(()->{try{AccountLogin.session(host,username,password,(message,pose)->runOnUiThread(()->{if(!isFinishing()&&stop==token){status=message;actor=pose;captureChat();reconcileMovement();advanceWalk();refreshMap();render();}}),token,walk,action,worldAction);}catch(Exception e){runOnUiThread(()->{status="Session failed: "+e.getClass().getSimpleName();render();});}finally{runOnUiThread(()->{checking=false;if(token.get()&&!status.startsWith("Packet error")&&!status.startsWith("Server closed")&&!status.startsWith("Connection lost"))status="Session disconnected";if(!isFinishing())render();});}}).start();}
 @Override protected void onDestroy(){if(stop!=null)stop.set(true);rendering.shutdownNow();super.onDestroy();}
 private int renderedYaw,renderedPitch;
 private float renderedZoom;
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
 final int yaw=cameraYaw,pitch=cameraPitch;
 final float zoom=cameraZoom;
 final java.util.Map<Integer,Integer> groundModels=groundModels(pose);
 final java.util.Map<PlayerAppearance,int[][]> remoteGear=remoteGear(pose);
 final int width=view.sceneWidth(),height=view.sceneHeight(),cycle=renderCycle();
 if(width<2||height<2)return;
 mapLoading=true;
 final java.util.concurrent.atomic.AtomicBoolean session=stop;
 rendering.execute(()->{
 Bitmap next=null,mini=null;
 java.util.List<OriginalScene.Target> targets=java.util.Collections.emptyList();
 String message="";
 try{
 if(scene==null)scene=new OriginalScene(new java.io.File(getFilesDir(),"cache"));
 scene.configure(yaw,pitch,zoom,groundModels,remoteGear);
 int[] pixels=scene.render(x,y,plane,r,rot,heading,gear,pose,parts,width,height,cycle,-1,-1);
 if(top)next=mapBitmap(x,y,plane,r,pose);
 else{
     next=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
     next.setPixels(pixels,0,width,0,0,width,height);
     targets=scene.targets();
     drawCombat(next,targets);
 }
 mini=mapBitmap(x,y,plane,8,pose);
 }catch(Exception error){
 android.util.Log.w("Scapegod","Scene rendering failed",error);
 message="Scene unavailable: "+error.getMessage();
 }
 final Bitmap result=next,small=mini;
 final String info=message;
 final java.util.List<OriginalScene.Target> resultTargets=targets;
 runOnUiThread(()->{
 mapLoading=false;
 if(isDestroyed()||stop!=session||!checking){
 if(result!=null)result.recycle();
 if(small!=null)small.recycle();
 if(!isDestroyed())refreshMap();
 return;
 }
 map=result;sceneTargets=resultTargets;renderedYaw=yaw;renderedPitch=pitch;renderedZoom=zoom;
 if(small!=null)minimap=small;
 renderedX=x;renderedY=y;renderedPlane=plane;renderedRadius=r;renderedRotation=rot;renderedTop=top;mapStatus=info;
 render();
 view.postDelayed(()->{if(!isDestroyed())refreshMap();},result==null?500:80);
 });
 });
 }

 private Bitmap mapBitmap(int x,int y,int plane,int radius,WorldState.Actor pose){
 int size=(radius*2+1)*4;
 Bitmap image=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
 image.setPixels(scene.minimap(x,y,plane,radius),0,size,0,0,size,size);
 if(pose==null||pose.world==null)return image;
 Canvas canvas=new Canvas(image);
 Paint dot=new Paint();
 for(LiveWorld.Entity entity:pose.world.entities){
 dot.setColor(entity.kind==LiveWorld.NPC?0xffffce5c:0xfff1f1ef);
 canvas.drawCircle((entity.x-x+radius)*4+2,(y-entity.y+radius)*4+2,1.5f,dot);
 }
 for(LiveWorld.TileEntity item:pose.world.items){
 if(item.plane!=plane)continue;
 dot.setColor(0xfff17d66);
 canvas.drawCircle((item.x-x+radius)*4+2,(y-item.y+radius)*4+2,1,dot);
 }
 return image;
 }

 private static void drawCombat(Bitmap frame,java.util.List<OriginalScene.Target> targets){
 Canvas canvas=new Canvas(frame);
 Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 paint.setTextSize(11);
 paint.setTextAlign(Paint.Align.CENTER);
 paint.setTypeface(Typeface.DEFAULT_BOLD);
 for(OriginalScene.Target target:targets){
 if(target.hitAge>=300||target.maxHp<=0)continue;
 int x=target.screenX,y=target.screenY;
 paint.setColor(0xff721c19);canvas.drawRect(x-17,y-9,x+17,y-5,paint);
 paint.setColor(0xff68b84e);
 canvas.drawRect(x-17,y-9,x-17+34f*Math.min(target.hp,target.maxHp)/target.maxHp,y-5,paint);
 if(target.hitAge>=65)continue;
 paint.setColor(target.damage==0?0xff224a83:0xff962b24);
 canvas.drawCircle(x,y+10,9,paint);
 paint.setColor(Color.WHITE);
 canvas.drawText(Integer.toString(target.damage),x,y+14,paint);
 }
 }

 private HudLayout.Tab hudTab = HudLayout.Tab.MAP;
 private final MobileHud mobileHud = new MobileHud(new MobileHud.Items() {
     @Override public String name(int id) { return itemInfo(id).name; }
     @Override public Bitmap icon(int id) { return itemIcon(id); }
 });

 private void render(){
 boolean world=inWorld();
 Canvas c=new Canvas(hud);c.drawColor(world?Color.TRANSPARENT:Color.BLACK,PorterDuff.Mode.SRC);Paint p=new Paint(3);
 if(world){
 String instruction = interfaceId() == 15244 ? "Tap the world to play"
         : interfaceId() == 3559 ? "Tap the world to customize your character"
         : interfaceId()==8134 ? "Tap the world to open the journal"
         : dialogueOpen() ? "Tap the chatbox to continue" : worldBlocked()?"Tap the world to close the open interface":selectedSpell!=0?"Tap an NPC to cast":"";
 mobileHud.draw(c, hudTab, status, assets, minimap, overhead,
         destination == null ? movementNotice : "Walking to destination",
         instruction, mapStatus, chatHistory, dialogueOpen() ? chatLines() : new String[0], chatCollapsed, hudOptions());
 if(status.endsWith("UI 15244")){p.setColor(0xff30291d);c.drawRect(100,100,445,285,p);p.setColor(0xffe8cf91);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(22);c.drawText("Welcome to Scapegod",272,145,p);p.setColor(0xff65543a);c.drawRect(135,185,410,250,p);p.setColor(0xffffdf80);c.drawText("Click Here to Play",272,225,p);p.setTextAlign(Paint.Align.LEFT);}
 }else if(assets!=null){Bitmap bg=assets.background;float dw=bg.getWidth()*503f/bg.getHeight();
 c.drawBitmap(bg,null,new RectF(0,0,dw,503),p);c.save();c.translate(765,0);c.scale(-1,1);c.drawBitmap(bg,null,new RectF(0,0,dw,503),p);c.restore();
 c.drawBitmap(assets.box,(765-assets.box.getWidth())/2f,180,p);
 c.drawBitmap(assets.button,302-assets.button.getWidth()/2f,290,p);
 c.drawBitmap(assets.button,462-assets.button.getWidth()/2f,290,p);
 p.setColor(0xffffd700);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(24);c.drawText("Welcome to Scapegod",382,225,p);p.setTextSize(15);c.drawText("New User",302,315,p);c.drawText("Existing User",462,315,p);
 }
 if(!world){
 p.setTextAlign(Paint.Align.CENTER);p.setColor(0xffe8cf91);p.setTextSize(15);
 c.drawText(status,382,480,p);
 if(checking)c.drawText("Tap here to disconnect",382,440,p);
 }

 if (world && menuLabels != null) mobileHud.drawMenu(c, menuX, menuY, menuTitle, menuLabels);
 view.submitFrame(hud,world,map,renderedTop);
 }
 private void itemMenu(int slot, int y, boolean gear) {
     String prefix = gear ? "Equipment " : "Inventory ";
     MobileHud.Item item = MobileHud.slot(MobileHud.field(status, prefix).split(","), slot);
     if (item == null) return;

     ItemInfo info = itemInfo(item.id);
     java.util.ArrayList<String> labels = new java.util.ArrayList<>();
     java.util.ArrayList<Integer> operations = new java.util.ArrayList<>();
     if (gear) {
         labels.add("Remove");
         operations.add(145);
     } else {
         for (int i = 0; i < 2; i++) {
             if (info.actions[i] != null) {
                 labels.add(info.actions[i]);
                 operations.add(i == 0 ? 122 : 41);
             }
         }
         labels.add("Drop");
         operations.add(87);
     }
     labels.add("Examine");
     operations.add(-1);
     labels.add("Cancel");
     operations.add(0);

     menuLabels = labels.toArray(new String[0]);
     menuOps = new int[operations.size()];
     for (int i = 0; i < menuOps.length; i++) menuOps[i] = operations.get(i);
     menuTitle = info.name;
     menuSlot = slot;
     menuId = item.id;
     menuGear = gear;
     menuX = HudLayout.SIDEBAR_X;
     menuY = Math.max(12, Math.min(y, 365 - MobileHud.MENU_HEADER - menuLabels.length * MobileHud.MENU_ROW));
     render();
 }
}
