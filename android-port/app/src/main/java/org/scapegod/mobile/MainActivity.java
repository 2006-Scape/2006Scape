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
 private String[] menuLabels;private int[] menuOps;private int menuX,menuY,menuSlot,menuId;private boolean menuGear;private String menuTitle;private java.util.List<Runnable> worldMenuCommands;private long menuContact;private boolean menuContactIgnore;

 private void examineItem(int id){
     if(!inWorld()||worldBlocked()||dialogueOpen())return;
     ItemInfo info=itemInfo(id);
     if(info.description!=null&&!info.description.isEmpty()){
         chatHistory.addLast(info.description);
         while(chatHistory.size()>100)chatHistory.removeFirst();
         render();
     }
 }
 private void chooseItemMenu(int x,int y){int row=(y-menuY-MobileHud.MENU_HEADER)/MobileHud.MENU_ROW;String[] labels=menuLabels;java.util.List<Runnable> commands=worldMenuCommands;worldMenuCommands=null;menuLabels=null;if(x>=menuX&&x<menuX+mobileHud.menuWidth(labels)&&y>=menuY+MobileHud.MENU_HEADER&&row>=0&&row<labels.length){if(commands!=null){if(row<commands.size()&&inWorld()&&!worldBlocked()&&!dialogueOpen())commands.get(row).run();render();return;}int op=menuOps[row];if(op==-10||op==-11){if(inWorld()&&!worldBlocked()&&!dialogueOpen()){if(op==-10)contactField(menuContact,false);else contactAction.set(new ContactAction(menuContactIgnore?59:215,menuContact,""));}}else if(op==-2){MobileHud.Item source=MobileHud.slot(MobileHud.field(status,"Inventory ").split(","),menuSlot);if(inWorld()&&!worldBlocked()&&!dialogueOpen()&&source!=null&&source.id==menuId){selectedSpell=0;selectedItemSlot=menuSlot;selectedItemId=menuId;}}else if(op==-1){examineItem(menuId);}else if(op>0){final int[] packet={op,menuSlot,menuId,menuGear?1688:3214};if(op==87)new AlertDialog.Builder(this).setMessage("Drop "+itemInfo(menuId).name+"?").setNegativeButton("Cancel",null).setPositiveButton("Drop",(d,w)->action.set(packet)).show();else action.set(packet);}}render();}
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
 private void captureChat(){String[] f=status.split(" \\| ",-1);for(int i=0;i+2<f.length;i++)if(f[i].startsWith("Chat ")){String msg=f[i+2];if(!msg.isEmpty()&&!msg.equals(lastNotice)){lastNotice=msg;chatHistory.addLast(msg);while(chatHistory.size()>100)chatHistory.removeFirst();}break;}}
 private final int[] chatModes=new int[3];
 private void showChatModes(){
     String[] modes={"On","Friends","Off","Hide"};
     String[] labels={"Public chat","Private chat","Trade"};
     String[] choices=new String[3];
     for(int i=0;i<3;i++)choices[i]=labels[i]+": "+modes[chatModes[i]];
     new AlertDialog.Builder(this).setTitle("Chat modes").setItems(choices,(d,index)->{
         chatModes[index]=(chatModes[index]+1)%(index==0?4:3);
         contactAction.set(ContactAction.chatModes(chatModes[0],chatModes[1],chatModes[2]));
         mobileHud.setChatModes(chatModes);
         render();showChatModes();
     }).setNegativeButton("Close",null).show();
 }
 private int amountPanel=-1;
 private String amountDigits="";
 private void beginAmount(int id){amountPanel=id;amountDigits="";if(chatCollapsed){chatCollapsed=false;view.collapseChat(false);}render();}
 private boolean amountTap(int x,int y){
     if(amountPanel<0)return false;
     if(interfaceId()!=amountPanel){amountPanel=-1;return false;}
     if(y<GameSurface.WORLD_HEIGHT)return true;
     int row=(y-GameSurface.WORLD_HEIGHT-45)/25;
     if(y>=GameSurface.WORLD_HEIGHT+45&&row>=0&&row<2&&x>=20&&x<530){
         int col=(x-20)/85;
         if(col<5){int digit=row*5+col;if(amountDigits.length()<10)amountDigits+=digit;}
         else if(row==0){if(!amountDigits.isEmpty())amountDigits=amountDigits.substring(0,amountDigits.length()-1);}
         else {try{if(panels.submitAmount(amountPanel,Integer.parseInt(amountDigits)))amountPanel=-1;}catch(NumberFormatException ignored){}}
     }else if(y>=GameSurface.WORLD_HEIGHT+95&&x<550)amountPanel=-1;
     render();return true;
 }
 private void drawAmount(Canvas c,Paint p){
     if(amountPanel<0)return;
     if(interfaceId()!=amountPanel){amountPanel=-1;return;}
     int y=GameSurface.WORLD_HEIGHT;
     p.setColor(0xffc6b79a);c.drawRect(0,y,550,y+120,p);
     p.setTextAlign(Paint.Align.CENTER);p.setColor(Color.BLACK);p.setTextSize(15);
     c.drawText("Enter amount:",275,y+17,p);c.drawText(amountDigits+"*",275,y+36,p);
     for(int row=0;row<2;row++)for(int col=0;col<6;col++){
         int x=20+col*85,top=y+45+row*25;
         p.setColor(0xff5d5447);c.drawRect(x,top,x+82,top+23,p);
         p.setColor(Color.WHITE);c.drawText(col<5?Integer.toString(row*5+col):row==0?"Delete":"Enter",x+41,top+17,p);
     }
     p.setColor(Color.BLACK);c.drawText("Cancel",275,y+112,p);p.setTextAlign(Paint.Align.LEFT);
 }
 private android.widget.EditText chatEditor;
 private android.widget.PopupWindow chatKeyboard;
 private void composePublicChat(){beginChatEntry(0,false,true);}
 private void beginChatEntry(long recipient,boolean ignores,boolean publicChat){
     if(!inWorld()||worldBlocked()||dialogueOpen())return;
     if(chatKeyboard!=null)chatKeyboard.dismiss();
     if(chatCollapsed){chatCollapsed=false;view.collapseChat(false);}
     android.widget.EditText editor=new android.widget.EditText(this);
     chatEditor=editor;editor.setSingleLine(true);
     editor.setTextColor(0xff000080);editor.setBackgroundColor(0xffc6b79a);
     editor.setHint(publicChat?"Enter message":recipient==0?"Enter player name":"Message "+ContactAction.decodeName(recipient));
     editor.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(!publicChat&&recipient==0?12:80)});
     editor.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
     android.widget.PopupWindow popup=new android.widget.PopupWindow(editor,Math.max(1,view.getWidth()*550/765),Math.round(42*getResources().getDisplayMetrics().density),true);
     chatKeyboard=popup;popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xffc6b79a));
     popup.setInputMethodMode(android.widget.PopupWindow.INPUT_METHOD_NEEDED);
     popup.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
     popup.setOnDismissListener(()->{if(chatKeyboard==popup){chatKeyboard=null;chatEditor=null;render();}});
     editor.setOnEditorActionListener((v,id,event)->{
         if(id!=android.view.inputmethod.EditorInfo.IME_ACTION_SEND&&(event==null||event.getKeyCode()!=android.view.KeyEvent.KEYCODE_ENTER||event.getAction()!=android.view.KeyEvent.ACTION_DOWN))return false;
         String value=editor.getText().toString().trim();
         if(!inWorld()||worldBlocked()||dialogueOpen()){popup.dismiss();return true;}
         if(value.isEmpty()||(!publicChat&&recipient==0&&!value.matches("[A-Za-z0-9 _]{1,12}"))){editor.setError("Enter a valid "+(!publicChat&&recipient==0?"player name":"message"));return true;}
         contactAction.set(publicChat?ContactAction.publicChat(value):new ContactAction(recipient==0?(ignores?133:188):126,recipient==0?ContactAction.encodeName(value):recipient,value));
         popup.dismiss();return true;
     });
     popup.showAtLocation(view,android.view.Gravity.BOTTOM|android.view.Gravity.LEFT,0,0);
     editor.requestFocus();editor.post(()->{if(chatKeyboard==popup)((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(editor,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);});
     render();
 }
 private void showChat(){
     new AlertDialog.Builder(this).setTitle("Game messages")
         .setMessage(chatHistory.isEmpty()?"No messages yet":android.text.TextUtils.join("\n",chatHistory))
         .setNeutralButton("Chat modes",(d,w)->showChatModes()).setNegativeButton("Close",null).setPositiveButton("Chat",(d,w)->composePublicChat()).show();
 }

 private long lastStep;
 private String movementNotice="Ready";
 private int interfaceId(){java.util.regex.Matcher m=java.util.regex.Pattern.compile("UI (-?\\d+)$").matcher(status);return m.find()?Integer.parseInt(m.group(1)):-2;}
 private void cancelWalk(String reason){destination=null;walk.set(null);stepRetries=0;previousStepX=-1;previousStepY=-1;movementNotice=reason;}
 private int syncX=-1,syncY=-1,syncPlane=-1,sceneGeneration;
 private void reconcileMovement(){if(!status.startsWith("WORLD:"))return;
 java.util.regex.Matcher position=java.util.regex.Pattern.compile("Player (\\d+),(\\d+) \\| Plane ([0-3])").matcher(status);
 if(position.find()){
     int x=Integer.parseInt(position.group(1)),y=Integer.parseInt(position.group(2)),plane=Integer.parseInt(position.group(3));
     if(syncPlane>=0&&(plane!=syncPlane||Math.abs(x-syncX)>2||Math.abs(y-syncY)>2)){
         cancelWalk("Ready");worldAction.set(null);selectedSpell=0;selectedItemSlot=-1;selectedItemId=-1;
         menuLabels=null;worldMenuCommands=null;sceneTargets=java.util.Collections.emptyList();sceneGeneration++;
         lastPoseX=-1;lastPoseY=-1;lastPosePlane=-1;map=null;minimap=null;
     }
     syncX=x;syncY=y;syncPlane=plane;
 }if(worldBlocked())cancelWalk(interfaceId()==3559?"Character creation": "Interface open");else if(destination==null&&(movementNotice.equals("Character creation")||movementNotice.equals("Interface open")))movementNotice="Ready";}

 private int previousStepX=-1,previousStepY=-1,stepRetries;
 private void advanceWalk(){if(destination==null||!checking||!status.startsWith("WORLD:")||worldBlocked())return; java.util.regex.Matcher m=java.util.regex.Pattern.compile("Player (\\d+),(\\d+) \\| Plane ([0-3])").matcher(status);if(!m.find())return;int x=Integer.parseInt(m.group(1)),y=Integer.parseInt(m.group(2)),p=Integer.parseInt(m.group(3));if(p!=destination[2]||(x==destination[0]&&y==destination[1])){cancelWalk("Ready");return;}long now=android.os.SystemClock.elapsedRealtime();if(now-lastStep<1200||walk.get()!=null)return;if(x==previousStepX&&y==previousStepY){if(++stepRetries>=3){cancelWalk("Path blocked - tap another tile");return;}}else{stepRetries=0;previousStepX=x;previousStepY=y;}lastStep=now;walk.set(new int[]{destination[0],destination[1],p});}

 private int chatId(){java.util.regex.Matcher m=java.util.regex.Pattern.compile("Chat (-?\\d+)").matcher(status);return m.find()?Integer.parseInt(m.group(1)):-1;}
 private String[] chatLines(){String[] fields=status.split(" \\| ",-1);for(int i=0;i+1<fields.length;i++)if(fields[i].startsWith("Chat "))return fields[i+1].split("~",-1);return new String[0];}
 private boolean worldBlocked(){return (interfaceId()!=-1&&interfaceId()!=5596)||DialogueProtocol.blocksWorld(chatId());}
 private boolean dialogueOpen(){return DialogueProtocol.isDialogue(chatId());}
 private int portraitNpc(){
     if(actor==null||actor.widgets==null)return -1;
     int widget;
     switch(chatId()){
         case 4882:widget=4883;break;
         case 4887:widget=4888;break;
         case 4893:widget=4894;break;
         case 4900:widget=4901;break;
         default:return -1;
     }
     return actor.widgets.portraits.getOrDefault(widget,-1);
 }

 private Bitmap dialoguePortrait;
 private int dialoguePortraitId=-1;
 private boolean dialoguePortraitBusy;
 private long dialoguePortraitTick;
 private boolean viewportDialogue(){
     int id=chatId();return id!=6179&&dialogueOpen()&&actor!=null&&actor.widgets!=null&&scene!=null&&scene.interfaceMedia()!=null&&!OriginalInterface.layout(id,actor.widgets.offsets,actor.widgets.verticalOffsets).isEmpty();
 }
 private boolean dialogueTap(int x,int y){
     if(!viewportDialogue()||x>=550||y<GameSurface.WORLD_HEIGHT)return false;
     int id=chatId();
     if(DialogueProtocol.hasOptions(id)){
         for(OriginalInterface.Positioned n:OriginalInterface.layout(id,actor.widgets.offsets,actor.widgets.verticalOffsets)){
             if(DialogueProtocol.option(id,n.widget.id)&&x>=n.x&&x<n.x+n.widget.width&&y-GameSurface.WORLD_HEIGHT>=n.y&&y-GameSurface.WORLD_HEIGHT<n.y+Math.max(16,n.widget.height)){action.set(new int[]{id,n.widget.id});return true;}
         }
     }else action.set(new int[]{id,0});
     return true;
 }
 private void drawDialogue(Canvas c,Paint p){
     if(!viewportDialogue()){dialoguePortrait=null;dialoguePortraitId=-1;return;}
     int id=chatId();if(dialoguePortraitId!=id){dialoguePortrait=null;dialoguePortraitId=id;}
     String[] lines=chatLines();int[] fields=DialogueProtocol.textFields(id);
     c.save();c.clipRect(0,GameSurface.WORLD_HEIGHT,550,GameSurface.WORLD_HEIGHT+120);c.translate(0,GameSurface.WORLD_HEIGHT);
     p.setColor(0xffc6b79a);c.drawRect(0,0,550,120,p);
     for(OriginalInterface.Positioned n:OriginalInterface.layout(id,actor.widgets.offsets,actor.widgets.verticalOffsets)){
         OriginalInterface w=n.widget;Bitmap image=null;
         if(w.type==5)image=w.cachedSprite(scene.interfaceMedia(),false);
         else if(w.type==4){String label=w.disabledText;for(int j=0;j<fields.length&&j<lines.length;j++)if(fields[j]==w.id)label=lines[j];if(label!=null&&!label.isEmpty())image=scene.interfaceText(w,label,0xff000000|w.textColor);}
         else if(w.type==6){
             int npc=portraitNpc();PlayerAppearance appearance=actor.appearance;
             long now=android.os.SystemClock.elapsedRealtime();
             if(!dialoguePortraitBusy&&now-dialoguePortraitTick>=100&&(npc>=0||appearance!=null)){
                 dialoguePortraitBusy=true;dialoguePortraitTick=now;final int sequence=w.anInt257;
                 rendering.execute(()->{Bitmap result=null;try{int[] pixels=npc>=0?scene.npcPortrait(npc,80,sequence,renderCycle()):scene.playerPortrait(appearance,80,sequence,renderCycle());if(pixels!=null)result=Bitmap.createBitmap(pixels,80,80,Bitmap.Config.ARGB_8888);}catch(Exception ignored){}finally{final Bitmap ready=result;runOnUiThread(()->{dialoguePortraitBusy=false;if(chatId()==id){dialoguePortrait=ready;render();}});}});
             }
             if(dialoguePortrait!=null){p.setColor(Color.WHITE);c.drawBitmap(dialoguePortrait,null,new android.graphics.Rect(n.x,n.y,n.x+w.width,n.y+w.height),p);}
         }
         if(image!=null){p.setColor(Color.WHITE);c.drawBitmap(image,n.x+(w.type==4&&w.aBoolean223?(w.width-image.getWidth())/2f:0),n.y,p);}
     }c.restore();
 }
 private void tutorialDialog(){
     if(viewportDialogue()){if(chatCollapsed){chatCollapsed=false;view.collapseChat(false);}render();return;}
     int id=chatId();
     String[] lines=chatLines();
     if(actor!=null&&actor.widgets!=null&&OriginalInterface.interfaceCache!=null&&id>=0&&id<OriginalInterface.interfaceCache.length&&OriginalInterface.interfaceCache[id]!=null&&scene!=null&&scene.interfaceMedia()!=null&&showCachedDialogue(id,lines))return;
     if(DialogueProtocol.hasOptions(id)){
         int[] fields=DialogueProtocol.textFields(id);
         if(lines.length==fields.length)new AlertDialog.Builder(this).setTitle("Choose a response")
             .setItems(lines,(dialog,choice)->{if(chatId()==id)action.set(new int[]{id,fields[choice]});}).show();
     }else if(DialogueProtocol.isDialogue(id)){
         LinearLayout content=new LinearLayout(this);
         content.setOrientation(LinearLayout.VERTICAL);
         int padding=Math.round(20*getResources().getDisplayMetrics().density);
         content.setPadding(padding,padding,padding,padding);
         TextView text=new TextView(this);
         int npc=portraitNpc();
         if(npc>=0){
             ImageView head=new ImageView(this);
             int side=padding*4;
             content.addView(head,new LinearLayout.LayoutParams(side,side));
             rendering.execute(()->{
                 try{
                     int[] pixels=scene==null?null:scene.npcPortrait(npc,80);
                     if(pixels!=null){
                         Bitmap portrait=Bitmap.createBitmap(pixels,80,80,Bitmap.Config.ARGB_8888);
                         runOnUiThread(()->{if(head.isAttachedToWindow())head.setImageBitmap(portrait);});
                     }
                 }catch(Exception error){android.util.Log.d("Scapegod","NPC portrait unavailable",error);}
             });
         }
         text.setText(android.text.TextUtils.join("\n",lines).replaceAll("@[a-zA-Z0-9]{3}@",""));
         content.addView(text);
         new AlertDialog.Builder(this).setTitle("Game dialogue").setView(content)
             .setPositiveButton("Continue",(dialog,choice)->{if(chatId()==id)action.set(new int[]{id,0});})
             .setNegativeButton("Close",null).show();
     }
 }

 private android.view.View cachedTextView(OriginalInterface w,String label,int color,float scale){
     Bitmap bitmap=scene==null?null:scene.interfaceText(w,label,color);
     if(bitmap!=null){
         ImageView image=new ImageView(this);image.setImageBitmap(bitmap);
         image.setScaleType(w.aBoolean223?ImageView.ScaleType.FIT_CENTER:ImageView.ScaleType.FIT_START);
         image.setContentDescription(label.replaceAll("@[a-zA-Z0-9]{3}@",""));
         return image;
     }
     TextView text=new TextView(this);text.setText(label.replaceAll("@[a-zA-Z0-9]{3}@",""));text.setTextColor(color);
     text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,12*scale);text.setIncludeFontPadding(false);
     if(w.aBoolean223)text.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
     return text;
 }

 private boolean showCachedDialogue(int id,String[] lines){
     java.util.List<OriginalInterface.Positioned> nodes=OriginalInterface.layout(id,actor.widgets.offsets,actor.widgets.verticalOffsets);
     int[] fields=DialogueProtocol.textFields(id);
     if(nodes.isEmpty()||fields.length!=lines.length)return false;
     OriginalInterface root=OriginalInterface.interfaceCache[id];
     int width=Math.max(1,root.width),height=Math.max(1,root.height);
     if(width>1000||height>500)return false;
     android.widget.FrameLayout panel=new android.widget.FrameLayout(this);
     float scale=Math.min(getResources().getDisplayMetrics().density,(getResources().getDisplayMetrics().widthPixels-48f)/width);
     panel.setMinimumWidth(Math.round(width*scale));panel.setMinimumHeight(Math.round(height*scale));
     AlertDialog dialog=new AlertDialog.Builder(this).setView(panel).setNegativeButton("Close",null).create();
     boolean options=DialogueProtocol.hasOptions(id);
     int choices=0;
     for(OriginalInterface.Positioned node:nodes){
         OriginalInterface w=node.widget;
         int index=-1;for(int j=0;j<fields.length;j++)if(fields[j]==w.id)index=j;
         android.view.View view=null;
         if(w.type==5){
             Bitmap sprite=w.cachedSprite(scene.interfaceMedia(),false);
             if(sprite!=null){ImageView image=new ImageView(this);image.setImageBitmap(sprite);image.setScaleType(ImageView.ScaleType.FIT_XY);view=image;}
         }else if(w.type==4){
             String label=index>=0?lines[index]:w.disabledText;
             if(label==null||label.isEmpty())continue;
             view=cachedTextView(w,label,0xff000000|w.textColor,scale);
             if(options&&index>=0){final int component=fields[index];view.setOnClickListener(v->{if(chatId()==id)action.set(new int[]{id,component});dialog.dismiss();});choices++;}
         }else if(w.type==6&&(portraitNpc()>=0||((id==968||id==973||id==979||id==986)&&actor.appearance!=null))){
             ImageView head=new ImageView(this);view=head;final int npc=portraitNpc();
             final PlayerAppearance appearance=actor.appearance;
             final int sequence=w.anInt257;
             final long started=android.os.SystemClock.elapsedRealtime();
             head.post(new Runnable(){
                 public void run(){
                     if(!head.isAttachedToWindow()||scene==null||chatId()!=id)return;
                     int elapsed=(int)((android.os.SystemClock.elapsedRealtime()-started)/20);
                     rendering.execute(()->{
                         try{
                             int[] pixels=npc>=0?scene.npcPortrait(npc,80,sequence,elapsed):scene.playerPortrait(appearance,80,sequence,elapsed);
                             if(pixels!=null){Bitmap portrait=Bitmap.createBitmap(pixels,80,80,Bitmap.Config.ARGB_8888);runOnUiThread(()->{if(head.isAttachedToWindow())head.setImageBitmap(portrait);});}
                         }catch(Exception error){android.util.Log.d("Scapegod","Dialogue portrait unavailable",error);}
                         finally{runOnUiThread(()->{if(head.isAttachedToWindow())head.postDelayed(this,100);});}
                     });
                 }
             });
         }
         if(view!=null){
             android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(Math.max(1,Math.round(w.width*scale)),Math.max(1,Math.round(w.height*scale)));
             lp.leftMargin=Math.round(node.x*scale);lp.topMargin=Math.round(node.y*scale);panel.addView(view,lp);
         }
     }
     if(options&&choices!=fields.length)return false;
     if(!options)dialog.setButton(AlertDialog.BUTTON_POSITIVE,"Continue",(d,which)->{if(chatId()==id)action.set(new int[]{id,0});});
     dialog.show();return true;
 }

 private int[] creationValues;
 private Bitmap creationBitmap;
 private boolean creationBusy,creationSubmitted;
 private final int[][] creationMale={{0,8},{10,17},{18,25},{26,31},{33,34},{36,40},{42,43},{0,11},{0,15},{0,15},{0,5},{0,7}};
 private final int[][] creationFemale={{45,54},{-1,-1},{56,60},{61,65},{67,68},{70,77},{79,80},{0,11},{0,15},{0,15},{0,5},{0,7}};
 private OriginalInterface creationRoot(){OriginalInterface[] cache=OriginalInterface.interfaceCache;return cache!=null&&cache.length>3559?cache[3559]:null;}
 private void appearanceDialog(){
     if(creationRoot()==null||scene==null){fallbackAppearanceDialog();return;}
     if(creationValues==null){creationValues=new int[13];for(int i=0;i<12;i++)creationValues[i+1]=creationMale[i][0];}
     render();
 }
 private float creationScale(){OriginalInterface root=creationRoot();return Math.min(530f/Math.max(1,root.width), (GameSurface.WORLD_HEIGHT-8f)/Math.max(1,root.height));}
 private boolean creationTap(int x,int y){
     if(creationRoot()==null||scene==null)return false;
     if(creationValues==null)appearanceDialog();
     if(creationSubmitted)return true;
     float scale=creationScale(),left=(550-creationRoot().width*scale)/2,top=4;
     for(OriginalInterface.Positioned node:OriginalInterface.layout(3559,java.util.Collections.emptyMap(),java.util.Collections.emptyMap())){
         OriginalInterface w=node.widget;int code=w.anInt214;
         if(code<300||code>326||x<left+node.x*scale||x>=left+(node.x+w.width)*scale||y<top+node.y*scale||y>=top+(node.y+w.height)*scale)continue;
         if(code==326){creationSubmitted=true;action.set(creationValues.clone());}
         else if(code==324||code==325){int gender=code-324;if(creationValues[0]!=gender){creationValues[0]=gender;int[][] ranges=gender==0?creationMale:creationFemale;for(int i=0;i<7;i++)creationValues[i+1]=ranges[i][0];}}
         else {int i=(code-300)/2;int[] range=(creationValues[0]==0?creationMale:creationFemale)[i];creationValues[i+1]=range[0]+Math.floorMod(creationValues[i+1]-range[0]+(code%2==0?-1:1),range[1]-range[0]+1);}
         render();break;
     }return true;
 }
 private void drawCreation(android.graphics.Canvas c,Paint p){
     if(interfaceId()!=3559){creationValues=null;creationBitmap=null;creationSubmitted=false;return;}
     OriginalInterface root=creationRoot();if(root==null||scene==null)return;
     if(creationValues==null){creationValues=new int[13];for(int i=0;i<12;i++)creationValues[i+1]=creationMale[i][0];}
     float scale=creationScale();c.save();c.translate((550-root.width*scale)/2,4);c.scale(scale,scale);
     p.setColor(0xff30291e);c.drawRect(0,0,root.width,root.height,p);
     for(OriginalInterface.Positioned node:OriginalInterface.layout(3559,java.util.Collections.emptyMap(),java.util.Collections.emptyMap())){
         OriginalInterface w=node.widget;Bitmap bitmap=null;
         if(w.type==5)bitmap=w.cachedSprite(scene.interfaceMedia(),false);
         else if(w.type==4&&w.disabledText!=null)bitmap=scene.interfaceText(w,w.disabledText,0xff000000|w.textColor);
         else if(w.type==6&&w.anInt214==327)bitmap=creationBitmap;
         else if(w.type==3){p.setColor(0xff000000|w.textColor);p.setStyle(w.aBoolean227?Paint.Style.FILL:Paint.Style.STROKE);c.drawRect(node.x,node.y,node.x+w.width,node.y+w.height,p);p.setStyle(Paint.Style.FILL);}
         if(bitmap!=null){p.setColor(Color.WHITE);if(w.type==6)c.drawBitmap(bitmap,null,new android.graphics.Rect(node.x,node.y,node.x+w.width,node.y+w.height),p);else c.drawBitmap(bitmap,node.x+(w.type==4&&w.aBoolean223?(w.width-bitmap.getWidth())/2f:0),node.y,p);}
     }c.restore();
     if(!creationBusy&&!creationSubmitted){creationBusy=true;int[] values=creationValues.clone();int yaw=(int)(Math.sin(android.os.SystemClock.elapsedRealtime()/1000.0)*256)&2047;
         rendering.execute(()->{Bitmap bitmap=null;try{int[] pixels=scene.creationPreview(values,160,yaw);if(pixels!=null)bitmap=Bitmap.createBitmap(pixels,160,160,Bitmap.Config.ARGB_8888);}catch(Exception e){android.util.Log.d("Scapegod","Creation preview",e);}final Bitmap result=bitmap;runOnUiThread(()->{creationBusy=false;if(interfaceId()==3559){creationBitmap=result;new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->{if(interfaceId()==3559)render();},100);}});});
     }
 }
 private void fallbackAppearanceDialog(){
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
 if(button==1&&selectedItemSlot<0&&!candidates.isEmpty()){
 if(chooseWorldAction(candidates.get(0)))return;
 }
 int r=renderedRadius,rot=renderedRotation,yaw=renderedYaw,pitch=renderedPitch;
 boolean usingItem=selectedItemSlot>=0;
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
 for(OriginalScene.Target target:scene.objectsAt(tile,usingItem))candidates.add(target);
 runOnUiThread(()->{
 if(isDestroyed()||stop!=session||!inWorld()||worldBlocked()||overhead||renderedPlane!=p)return;
 if(button==2)showWorldMenu(candidates,tile,x,y,sx,sy);
 else if(selectedItemSlot>=0){
     for(OriginalScene.Target target:candidates)if(target.kind==LiveWorld.OBJECT){
         useSelectedOn(target);break;
     }
 }else if(candidates.isEmpty()||!chooseWorldAction(candidates.get(0)))setDestination(tile,x,y);
 });
 }catch(Exception error){android.util.Log.w("Scapegod","Scene picking failed",error);}
 });
 }
 private int spellTargetOpcode(OriginalScene.Target target){
     OriginalInterface[] cache=OriginalInterface.interfaceCache;
     if(selectedSpell<=0||cache==null||selectedSpell>=cache.length||cache[selectedSpell]==null)return 0;
     int mask=cache[selectedSpell].spellUsableOn;
     if(target.kind==LiveWorld.LOOT&&(mask&1)!=0)return 181;
     if(target.kind==LiveWorld.OBJECT&&(mask&4)!=0)return 35;
     if(target.kind==LiveWorld.NPC&&(mask&2)!=0)return 131;
     if(target.kind==LiveWorld.PLAYER&&(mask&8)!=0)return 249;
     return 0;
 }
 private boolean deferredAttack(OriginalScene.Target target,int option){
     if((target.kind!=LiveWorld.NPC&&target.kind!=LiveWorld.PLAYER)||!"Attack".equalsIgnoreCase(target.actions[option])||actor==null||actor.appearance==null)return false;
     if(target.kind==LiveWorld.PLAYER){
         int localTeam=OriginalScene.playerTeam(actor.appearance);
         if(localTeam!=0&&target.team!=0)return localTeam==target.team;
     }
     return actor.appearance.combatLevel>=0&&target.combatLevel>actor.appearance.combatLevel;
 }
 private java.util.List<Integer> orderedWorldOptions(OriginalScene.Target target){
     java.util.List<Integer> options=new java.util.ArrayList<>();
     if(target.kind==LiveWorld.NPC)for(int i=0;i<target.actions.length;i++)if("Attack".equalsIgnoreCase(target.actions[i])&&!deferredAttack(target,i))options.add(i);
     for(int i=0;i<target.actions.length;i++)if((target.kind!=LiveWorld.NPC||!"Attack".equalsIgnoreCase(target.actions[i]))&&!deferredAttack(target,i))options.add(i);
     return options;
 }
 private boolean chooseWorldAction(OriginalScene.Target target){
 if(selectedSpell!=0){int opcode=spellTargetOpcode(target);if(opcode!=0){sendWorld(target,opcode);return true;}return false;}
 for(int i:orderedWorldOptions(target)){
 String label=target.actions[i];
 int opcode=worldOpcode(target,i);
 if(label!=null&&opcode!=0){sendWorld(target,opcode);return true;}
 }
 return false;
 }
 private int worldOpcode(OriginalScene.Target target,int option){
 if(selectedSpell!=0)return 0;
 switch(target.kind){
 case LiveWorld.OBJECT:return option<WorldAction.OBJECT_OPTIONS.length?WorldAction.OBJECT_OPTIONS[option]:0;
 case LiveWorld.NPC:
 if(target.actions[option]!=null&&target.actions[option].equalsIgnoreCase("Attack"))return selectedSpell==0?72:131;
 if(selectedSpell!=0)return 131;
 return option<WorldAction.NPC_OPTIONS.length?WorldAction.NPC_OPTIONS[option]:0;
 case LiveWorld.PLAYER:
     String label=target.actions[option];
     if("Trade with".equalsIgnoreCase(label))return 139;
     if("Follow".equalsIgnoreCase(label))return 39;
     String action=actor==null||actor.widgets==null?"":actor.widgets.playerOptions.getOrDefault(3,"");
     return action.equalsIgnoreCase("Attack")?(selectedSpell==0?73:249):action.equalsIgnoreCase("Challenge")?128:0;
 case LiveWorld.LOOT:return option==2?236:0;
 default:return 0;
 }
 }
 private void sendWorld(OriginalScene.Target target,int opcode){
 cancelWalk("Ready");
 worldAction.set(new WorldAction(opcode,target.id,target.x,target.y,target.plane,selectedSpell));
 if(opcode==131||opcode==249||opcode==181||opcode==35)selectedSpell=0;
 }
 private static String combatDiffColor(int i,int j){
     int k=i-j;
     if(k< -9)return "@red@";
     if(k< -6)return "@or3@";
     if(k< -3)return "@or2@";
     if(k<0)return "@or1@";
     if(k>9)return "@gre@";
     if(k>6)return "@gr3@";
     if(k>3)return "@gr2@";
     if(k>0)return "@gr1@";
     return "@yel@";
 }
 private void showWorldMenu(java.util.List<OriginalScene.Target> targets,int[] tile,int x,int y,int sx,int sy){
 java.util.List<String> labels=new java.util.ArrayList<>();
 java.util.List<Runnable> commands=new java.util.ArrayList<>();
 java.util.Set<String> keys=new java.util.HashSet<>();
 java.util.List<String> examineLabels=new java.util.ArrayList<>();
 java.util.List<Runnable> examineCommands=new java.util.ArrayList<>();
 java.util.List<String> deferredLabels=new java.util.ArrayList<>();
 java.util.List<Runnable> deferredCommands=new java.util.ArrayList<>();
 for(OriginalScene.Target target:targets){
 if(!keys.add(target.kind+":"+target.id+":"+target.x+":"+target.y))continue;
 String name=target.kind==LiveWorld.LOOT?itemInfo(target.id).name:target.name;
 if((target.kind==LiveWorld.NPC||target.kind==LiveWorld.PLAYER)&&target.combatLevel>0){
     int local=actor==null||actor.appearance==null?-1:actor.appearance.combatLevel;
     name+=(local<0?"@yel@":combatDiffColor(local,target.combatLevel))+" (level-"+target.combatLevel+")";
 }
 name=(target.kind==LiveWorld.NPC?"@yel@":target.kind==LiveWorld.OBJECT?"@cya@":target.kind==LiveWorld.LOOT?"@lre@":"@whi@")+name;
 if(selectedSpell!=0){int cast=spellTargetOpcode(target);if(cast!=0){labels.add("Cast on "+name);commands.add(()->sendWorld(target,cast));}continue;}
 if(selectedItemSlot<0&&target.kind==LiveWorld.LOOT){
     examineLabels.add("Examine "+name);examineCommands.add(()->examineItem(target.id));
 }
 if(selectedItemSlot<0&&target.description!=null&&!target.description.isEmpty()){
     examineLabels.add("Examine "+name);examineCommands.add(()->{chatHistory.addLast(target.description);while(chatHistory.size()>100)chatHistory.removeFirst();render();});
 }
 java.util.List<Integer> options=orderedWorldOptions(target);
 for(int i=0;i<target.actions.length;i++)if(deferredAttack(target,i))options.add(i);
 for(int i:options){
 int opcode=worldOpcode(target,i);
 if(target.actions[i]!=null&&opcode!=0){
 (deferredAttack(target,i)?deferredLabels:labels).add((opcode==131||opcode==249?"Cast on":target.actions[i])+" "+name);
 (deferredAttack(target,i)?deferredCommands:commands).add(()->sendWorld(target,opcode));
 if(opcode==131)break;
 }
 }
 }
 if(selectedItemSlot>=0)for(OriginalScene.Target target:targets)if(target.kind==LiveWorld.OBJECT){
     labels.add(0,"Use "+itemInfo(selectedItemId).name+" on @cya@"+target.name);
     commands.add(0,()->useSelectedOn(target));
     break;
 }
 if(tile!=null){labels.add("Walk here");commands.add(()->setDestination(tile,x,y));}
 labels.addAll(deferredLabels);commands.addAll(deferredCommands);
 labels.addAll(examineLabels);commands.addAll(examineCommands);
 if(labels.isEmpty())return;
 if(MobileHud.MENU_HEADER+(labels.size()+1)*MobileHud.MENU_ROW>GameSurface.WORLD_HEIGHT){
     new AlertDialog.Builder(this).setTitle("World actions").setItems(labels.stream().map(label->label.replaceAll("@[a-zA-Z0-9]{3}@","")).toArray(String[]::new),(dialog,index)->{if(inWorld()&&!worldBlocked()&&!dialogueOpen())commands.get(index).run();}).setNegativeButton("Cancel",null).show();return;
 }
 labels.add("Cancel");worldMenuCommands=commands;menuLabels=labels.toArray(new String[0]);menuTitle="World actions";
 menuX=Math.max(0,Math.min(sx,765-mobileHud.menuWidth(menuLabels)));
 menuY=Math.max(0,Math.min(sy,GameSurface.WORLD_HEIGHT-MobileHud.MENU_HEADER-menuLabels.length*MobileHud.MENU_ROW));render();
 }

 private void useSelectedOn(OriginalScene.Target target){
     cancelWalk("Ready");
     panelAction.set(PanelAction.useOnObject(selectedItemSlot,selectedItemId,target.id,target.x,target.y));
     selectedItemSlot=-1;
     render();
 }

 private void setDestination(int[] target,int x,int y){
 if(target==null||(target[0]==x&&target[1]==y))return;
 movementNotice="Ready";destination=target;lastStep=0;previousStepX=-1;previousStepY=-1;stepRetries=0;advanceWalk();
 }
 private int renderCycle(){return (int)(android.os.SystemClock.elapsedRealtime()/20);}

 private void immersive(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)immersive();}
 public void onCreate(Bundle b){super.onCreate(b);immersive();view=new GameSurface(this);setContentView(view);
 audio=new MobileAudio(this);
 panels=new ServerPanels(this,id->itemInfo(id).name,panelAction::set,this::dismissWorldInterface);
 panels.setAmountEntry(this::beginAmount);
 panels.setMenuHud(mobileHud);
 panels.setItemIcon(this::itemIcon);
 panels.setMedia(()->scene==null?null:scene.interfaceMedia());
 panels.setFonts((widget,label,color)->scene==null?null:scene.interfaceText(widget,label,color));
 mobileHud.setCacheFont((font,shadow,label,color)->scene==null?null:scene.cacheText(font,shadow,label,color));
 mobileHud.setChatMedia(()->scene==null?null:scene.interfaceMedia());
 loadSettings();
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

     @Override public boolean scrollSidebar(float x,float y,float dy){
         if(inWorld()&&!chatCollapsed&&!dialogueOpen()&&mobileHud.scrollChat(x,y,dy,mobileHud.visibleChatCount(chatHistory),false)){render();return true;}
         if(!inWorld()||menuLabels!=null||dialogueOpen()||(hudTab!=HudLayout.Tab.QUESTS&&auxiliaryTab!=13&&auxiliaryTab!=8&&auxiliaryTab!=9))return false;
         float px=(x-COMBAT_X)/COMBAT_SCALE,py=(y-COMBAT_Y)/COMBAT_SCALE;
         for(OriginalInterface.Positioned node:questContainers()){
             OriginalInterface w=node.widget;
             if(px<node.x||px>=node.x+w.width+16||py<node.y||py>=node.y+w.height)continue;
             int max=w.scrollMax-w.height;
             if(max<=0||w.height<=0)continue;
             float delta=dy/COMBAT_SCALE;
             if(px>=node.x+w.width){
                 if(w.height<=32)return true;
                 int thumb=Math.min(w.height-32,Math.max(8,(w.height-32)*w.height/w.scrollMax));
                 int track=w.height-32-thumb;
                 if(track>0)delta=-delta*max/track;else delta=0;
             }
             int current=questScroll.getOrDefault(w.id,0);
             questScroll.put(w.id,Math.max(0,Math.min(max,current+Math.round(delta))));
             render();return true;
         }
         return false;
     }

     @Override public Bitmap worldDragIcon(int x,int y){return panels==null?null:panels.bankDragIcon(x,y);}
     @Override public void worldDrop(int x,int y){if(panels!=null){panels.bankDrop(x,y);render();}}
     @Override public Bitmap sidebarDragIcon(int x,int y){
         if(!inWorld()||worldBlocked()||dialogueOpen()||menuLabels!=null||hudTab!=HudLayout.Tab.INVENTORY||selectedItemSlot>=0||selectedSpell!=0)return null;
         int slot=inventorySlot(x,y);if(slot<0)return null;
         MobileHud.Item item=MobileHud.slot(MobileHud.field(status,"Inventory ").split(","),slot);
         return item==null?null:itemIcon(item.id);
     }
     @Override public void sidebarDrop(int x,int y,int toX,int toY){
         if(!inWorld()||worldBlocked()||dialogueOpen()||menuLabels!=null||hudTab!=HudLayout.Tab.INVENTORY||selectedItemSlot>=0||selectedSpell!=0)return;
         int from=inventorySlot(x,y),to=inventorySlot(toX,toY);
         if(from<0||to<0||from==to)return;
         MobileHud.Item item=MobileHud.slot(MobileHud.field(status,"Inventory ").split(","),from);
         if(item!=null)panelAction.set(PanelAction.inventorySwap(from,item.id,to));
     }
     @Override public void drag(float dx,float dy) {
         if(inWorld()&&!overhead&&menuLabels==null){
             cameraYaw=(cameraYaw+Math.round(dx*1024*sensitivity))&2047;
             cameraPitch=Math.max(128,Math.min(383,cameraPitch+Math.round(dy*300*sensitivity*(invertCamera?-1:1))));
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
 private final java.util.concurrent.atomic.AtomicReference<PanelAction> panelAction=new java.util.concurrent.atomic.AtomicReference<>();
 private final java.util.concurrent.atomic.AtomicReference<ContactAction> contactAction=new java.util.concurrent.atomic.AtomicReference<>();
 private ServerPanels panels;
 private MobileAudio audio;
 private boolean foreground=true, invertCamera;
 private float musicVolume,effectVolume,brightness=0.8f,sensitivity=1f;
 private int frameDelay=80,flashAcknowledged=-1,lastXpRevision,selectedItemSlot=-1,selectedItemId=-1;
 private String xpNotice="";
 private long xpUntil;

 private void sessionUi(){
     if(actor==null||actor.widgets==null||actor.world==null)return;
     panels.update(interfaceId(),actor.widgets,actor.world.labels);
     if(actor.widgets.xpRevision!=lastXpRevision){
         lastXpRevision=actor.widgets.xpRevision;
         String skill=MobileHud.skillName(actor.widgets.skill);
         xpNotice=actor.widgets.levelUp>0?skill+" level "+actor.widgets.levelUp:
                 "+"+actor.widgets.xpDrop+" "+skill+" XP";
         xpUntil=android.os.SystemClock.elapsedRealtime()+2400;
     }
 }

 private int setting(int id){
     return actor==null||actor.world==null?0:actor.world.settings.getOrDefault(id,0);
 }

 private void ackTab(int index){
     if(actor!=null&&actor.widgets!=null&&actor.widgets.flashTab==index
             &&actor.widgets.flashRevision!=flashAcknowledged){
         flashAcknowledged=actor.widgets.flashRevision;
         panelAction.set(PanelAction.tab(index));
     }
 }

 private void more(){
     String energy=actor==null||actor.world==null?"—":actor.world.labels.getOrDefault(149,"—");
     int weight=actor==null||actor.widgets==null?0:actor.widgets.weight;
     String run=(setting(173)==1?"Turn run off":"Turn run on")+" · "+energy+" · "+weight+" kg";
     String[] choices={"Settings",run,"Friends","Ignore list","Music","Emotes","Equipment bonuses","World atlas"};
     new AlertDialog.Builder(this).setTitle("Game controls").setItems(choices,(window,index)->{
         switch(index){
             case 0:ackTab(11);if(!openAuxiliary(11))showGameSettings();break;
             case 1:worldAction.set(WorldAction.button(74192));break;
             case 2:ackTab(8);if(!openAuxiliary(8))showContacts(false);break;
             case 3:ackTab(9);if(!openAuxiliary(9))showContacts(true);break;
             case 4:ackTab(13);if(!openAuxiliary(13))showMusic();break;
             case 5:ackTab(12);if(!openAuxiliary(12))showEmotes();break;
             case 6:equipmentBonuses();break;
             case 7:openAtlas();break;
         }
     }).show();
 }

 private void openAtlas(){
     rendering.execute(()->{
         try{
             if(terrain==null)terrain=new CacheMap(this);
             java.util.List<WorldAtlas.Destination> destinations=terrain.destinations();
             runOnUiThread(()->{if(!isDestroyed())showAtlas(destinations);});
         }catch(java.io.IOException error){
             runOnUiThread(()->{if(!isDestroyed())Toast.makeText(this,"World map unavailable",Toast.LENGTH_SHORT).show();});
         }
     });
 }

 private void showAtlas(java.util.List<WorldAtlas.Destination> destinations){
     LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
     EditText search=new EditText(this);search.setHint("Town, dungeon or region");search.setSingleLine();
     content.addView(search);
     ListView list=new ListView(this);
     content.addView(list,new LinearLayout.LayoutParams(-1,0,1f));
     ArrayAdapter<WorldAtlas.Destination> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new java.util.ArrayList<>(destinations));
     list.setAdapter(adapter);
     AlertDialog atlas=new AlertDialog.Builder(this).setTitle("World atlas").setView(content)
         .setNegativeButton("Close",null).create();
     search.addTextChangedListener(new android.text.TextWatcher(){
         public void beforeTextChanged(CharSequence value,int start,int count,int after){}
         public void onTextChanged(CharSequence value,int start,int before,int count){adapter.getFilter().filter(value);}
         public void afterTextChanged(android.text.Editable value){}
     });
     list.setOnItemClickListener((parent,row,position,id)->showRegion(adapter.getItem(position)));
     atlas.show();
     int height=(int)(getResources().getDisplayMetrics().heightPixels*.62f);
     content.getLayoutParams().height=height;
     content.requestLayout();
 }

 private void showRegion(WorldAtlas.Destination destination){
     if(destination==null)return;
     rendering.execute(()->{
         try{
             Bitmap preview=terrain.preview(destination,destination.plane);
             runOnUiThread(()->{
                 if(isDestroyed())return;
                 ImageView image=new ImageView(this);
                 image.setImageBitmap(preview);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                 image.setAdjustViewBounds(true);
                 image.setMaxHeight((int)(getResources().getDisplayMetrics().heightPixels*.62f));
                 new AlertDialog.Builder(this).setTitle(destination.toString()).setView(image)
                     .setNegativeButton("Close",null).show();
             });
         }catch(java.io.IOException error){
             runOnUiThread(()->{if(!isDestroyed())Toast.makeText(this,"No terrain file for this region",Toast.LENGTH_SHORT).show();});
         }
     });
 }

 private boolean cachedSkillTap(int x,int y){
     java.util.List<OriginalInterface.Positioned> nodes=combatLayout();
     if(nodes.isEmpty())return false;
     for(int i=nodes.size()-1;i>=0;i--){
         OriginalInterface.Positioned node=nodes.get(i);OriginalInterface w=node.widget;
         float left=COMBAT_X+node.x*COMBAT_SCALE,top=COMBAT_Y+node.y*COMBAT_SCALE;
         if(x<left||x>=left+w.width*COMBAT_SCALE||y<top||y>=top+w.height*COMBAT_SCALE)continue;
         if(w.atActionType==1||w.atActionType==4||w.atActionType==5){
             worldAction.set(WorldAction.widgetButton(w.id));return true;
         }
         if(w.valueIndexArray!=null)for(int[] code:w.valueIndexArray){
             if(code!=null&&code.length>=3&&(code[0]==1||code[0]==2||code[0]==3||code[0]==6)&&code[1]>=0&&actor!=null&&code[1]<actor.skills.length){
                 showSkill(code[1]);return true;
             }
         }
     }
     return true;
 }

 private void showSkill(int skill){
     int experience=actor==null||actor.widgets==null?-1:actor.widgets.experience(skill);
     if(experience<0)return;
     int level=ServerUi.level(experience);
     int current=actor.skills.length>skill?actor.skills[skill]:level;
     String values="Level "+level+(current==level?"":" (current "+current+")")
         +"\n"+java.text.NumberFormat.getIntegerInstance().format(experience)+" XP";
     if(level<99)values+="\n"+java.text.NumberFormat.getIntegerInstance().format(ServerUi.levelXp(level+1)-experience)+" XP to level "+(level+1);
     new AlertDialog.Builder(this).setTitle(MobileHud.skillName(skill)).setMessage(values)
         .setPositiveButton("Close",null).show();
 }

 private void equipmentBonuses(){
     if(scene!=null&&actor!=null&&actor.widgets!=null&&actor.world!=null){
         java.util.List<OriginalInterface.Positioned> nodes=OriginalInterface.layout(ServerUi.EQUIPMENT_STATS,actor.widgets.offsets,actor.widgets.verticalOffsets);
         if(!nodes.isEmpty()){
             int panelWidth=512,panelHeight=334;
             for(OriginalInterface.Positioned node:nodes){
                 OriginalInterface w=node.widget;
                 panelWidth=Math.max(panelWidth,node.x+Math.max(0,w.width));
                 panelHeight=Math.max(panelHeight,node.y+Math.max(0,w.height));
                 if(w.type==4){
                     String line=actor.world.labels.getOrDefault(w.id,w.disabledText);
                     if(line!=null)panelHeight=Math.max(panelHeight,node.y+13*line.replace("\\n","\n").split("\n").length+4);
                 }
             }
             Bitmap panel=Bitmap.createBitmap(panelWidth,panelHeight,Bitmap.Config.ARGB_8888);
             Canvas canvas=new Canvas(panel);
             Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
             for(OriginalInterface.Positioned node:nodes){
                 OriginalInterface w=node.widget;
                 boolean selected=w.selected(this::setting,actor);
                 if(w.type==5){
                     Bitmap sprite=w.cachedSprite(scene.interfaceMedia(),selected);
                     if(sprite!=null){paint.setColor(Color.WHITE);canvas.drawBitmap(sprite,node.x,node.y,paint);}
                 }else if(w.type==3){
                     paint.setColor(0xff000000|(selected?w.anInt219:w.textColor));
                     paint.setStyle(w.aBoolean227?Paint.Style.FILL:Paint.Style.STROKE);
                     canvas.drawRect(node.x,node.y,node.x+w.width,node.y+w.height,paint);
                     paint.setStyle(Paint.Style.FILL);
                 }else if(w.type==4){
                     String line=actor.world.labels.getOrDefault(w.id,selected&&w.enabledText!=null&&!w.enabledText.isEmpty()?w.enabledText:w.disabledText);
                     if(line==null)continue;
                     paint.setColor(0xff000000|(selected?w.anInt219:w.textColor));
                     paint.setTextSize(12);paint.setTextAlign(w.aBoolean223?Paint.Align.CENTER:Paint.Align.LEFT);
                     int y=node.y+12;
                     for(String part:line.replace("\\n","\n").split("\n")){
                         Bitmap glyphs=scene.interfaceText(w,part,paint.getColor());
                         if(glyphs!=null)canvas.drawBitmap(glyphs,node.x+(w.aBoolean223?(w.width-glyphs.getWidth())/2f:0),y-12,null);
                         else canvas.drawText(part.replaceAll("@[a-zA-Z0-9]{3}@",""),node.x+(w.aBoolean223?w.width/2f:0),y,paint);
                         y+=13;
                     }
                 }
             }
             ImageView view=new ImageView(this);view.setImageBitmap(panel);view.setAdjustViewBounds(true);
             ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.addView(view,new ScrollView.LayoutParams(-1,-2));
             AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Equipment bonuses").setView(scroll)
                 .setPositiveButton("Close",null).show();
             final Bitmap background=panel;
             final OriginalScene previewScene=scene;
             Runnable refresh=new Runnable(){
                 public void run(){
                     if(!dialog.isShowing()||isDestroyed())return;
                     final WorldState.Actor current=actor;
                     rendering.execute(()->{
                         Bitmap frame=background.copy(Bitmap.Config.ARGB_8888,true);
                         Canvas output=new Canvas(frame);
                         for(OriginalInterface.Positioned node:nodes){
                             OriginalInterface w=node.widget;
                             if(w.type!=6||w.width<=0||w.height<=0||w.width>512||w.height>334)continue;
                             try{
                                 int[] image=previewScene.equipmentPreview(current,w,w.width,w.height);
                                 if(image!=null)output.drawBitmap(Bitmap.createBitmap(image,w.width,w.height,Bitmap.Config.ARGB_8888),node.x,node.y,null);
                             }catch(java.io.IOException|RuntimeException ignored){}
                         }
                         runOnUiThread(()->{if(dialog.isShowing()&&!isDestroyed()){view.setImageBitmap(frame);view.postDelayed(this,100);}});
                     });
                 }
             };
             view.post(refresh);
             return;
         }
     }
     java.util.List<String> bonuses=new java.util.ArrayList<>();
     if(actor!=null&&actor.world!=null&&actor.widgets!=null){
         for(OriginalInterface.Positioned node:OriginalInterface.layout(ServerUi.EQUIPMENT_STATS,actor.widgets.offsets,actor.widgets.verticalOffsets)){
             OriginalInterface w=node.widget;
             if(w.type!=4)continue;
             String line=actor.world.labels.getOrDefault(w.id,w.disabledText);
             if(line!=null&&!line.trim().isEmpty())bonuses.add(line.replaceAll("@[a-zA-Z0-9]{3}@",""));
         }
         if(bonuses.isEmpty())for(int i=1675;i<=1688;i++){
             String line=actor.world.labels.get(i);
             if(line!=null&&!line.isEmpty())bonuses.add(line);
         }
         bonuses.add("Weight: "+actor.widgets.weight+" kg");
     }
     new AlertDialog.Builder(this).setTitle("Equipment bonuses")
         .setMessage(bonuses.isEmpty()?"Waiting for equipment statistics":android.text.TextUtils.join("\n",bonuses))
         .setPositiveButton("Close",null).show();
 }

 private void showMusic(){
     int song=actor==null||actor.widgets==null?-1:actor.widgets.music;
     if(actor!=null&&actor.widgets!=null){
         int root=actor.widgets.sidebars.getOrDefault(13,-1);
         java.util.ArrayList<String> tracks=new java.util.ArrayList<>();
         for(OriginalInterface.Positioned node:OriginalInterface.layout(root,actor.widgets.offsets,actor.widgets.verticalOffsets)){
             OriginalInterface w=node.widget;
             if(w.type!=4)continue;
             String label=w.disabledText;
             if(actor.world!=null)label=actor.world.labels.getOrDefault(w.id,label);
             label=w.resolveText(label,this::setting,actor);
             if(label!=null&&!label.trim().isEmpty())tracks.add(label.replaceAll("@[a-zA-Z0-9]{3}@",""));
         }
         if(!tracks.isEmpty()){
             new AlertDialog.Builder(this).setTitle("Music").setItems(tracks.toArray(new String[0]),null)
                 .setPositiveButton("Audio settings",(dialog,which)->showSettings()).setNegativeButton("Close",null).show();
             return;
         }
     }
     new AlertDialog.Builder(this).setTitle("Music")
             .setMessage(song<0?"No zone track is playing.":"Zone track "+song)
             .setPositiveButton("Audio settings",(dialog,which)->showSettings()).setNegativeButton("Close",null).show();
 }

 private void showEmotes(){
     if(actor!=null&&actor.widgets!=null&&scene!=null){
         int root=actor.widgets.sidebars.getOrDefault(12,-1);
         java.util.List<OriginalInterface.Positioned> nodes=OriginalInterface.layout(root,actor.widgets.offsets,actor.widgets.verticalOffsets);
         java.util.ArrayList<OriginalInterface> buttons=new java.util.ArrayList<>();
         java.util.ArrayList<String> labels=new java.util.ArrayList<>();
         for(OriginalInterface.Positioned node:nodes){
             OriginalInterface w=node.widget;
             if(w.atActionType!=1||w.tooltip==null||w.tooltip.trim().isEmpty())continue;
             buttons.add(w);labels.add(w.tooltip);
         }
         if(!buttons.isEmpty()){
             new AlertDialog.Builder(this).setTitle("Emotes").setItems(labels.toArray(new String[0]),(dialog,which)->{
                 if(inWorld()&&!worldBlocked()&&!dialogueOpen())worldAction.set(WorldAction.widgetButton(buttons.get(which).id));
             }).show();return;
         }
     }
     String[] names={"Yes","No","Bow","Angry","Think","Wave","Shrug","Cheer","Beckon","Laugh",
             "Jump for joy","Yawn","Dance","Jig","Spin","Headbang"};
     int[] ids={168,169,164,167,162,163,13370,171,165,170,13366,13368,166,13363,13364,13365};
     new AlertDialog.Builder(this).setTitle("Emotes")
             .setItems(names,(dialog,which)->worldAction.set(WorldAction.button(ids[which]))).show();
 }

 private void showGameSettings(){
     if(actor==null||actor.widgets==null||!inWorld())return;
     int root=actor.widgets.sidebars.getOrDefault(11,-1);
     java.util.ArrayList<OriginalInterface> buttons=new java.util.ArrayList<>();
     java.util.ArrayList<String> labels=new java.util.ArrayList<>();
     for(OriginalInterface.Positioned node:OriginalInterface.layout(root,actor.widgets.offsets,actor.widgets.verticalOffsets)){
         OriginalInterface w=node.widget;
         if((w.atActionType!=1&&w.atActionType!=4&&w.atActionType!=5)||w.tooltip==null||w.tooltip.trim().isEmpty())continue;
         buttons.add(w);labels.add(w.tooltip);
     }
     if(buttons.isEmpty()){showSettings();return;}
     new AlertDialog.Builder(this).setTitle("Game settings").setItems(labels.toArray(new String[0]),(dialog,which)->{
         if(inWorld()&&!worldBlocked()&&!dialogueOpen()&&actor!=null&&actor.widgets!=null&&actor.widgets.sidebars.getOrDefault(11,-1)==root)
             worldAction.set(WorldAction.widgetButton(buttons.get(which).id));
     }).setPositiveButton("Mobile settings",(dialog,which)->showSettings()).setNegativeButton("Close",null).show();
 }

 private void showSettings(){
     LinearLayout form=new LinearLayout(this);
     form.setOrientation(LinearLayout.VERTICAL);
     int pad=Math.round(18*getResources().getDisplayMetrics().density);
     form.setPadding(pad,0,pad,0);
     slider(form,"Brightness",Math.round((1.2f-brightness)*100),value->brightness=1.2f-value/100f);
     slider(form,"Music volume",Math.round(musicVolume*100),value->musicVolume=value/100f);
     slider(form,"Sound effects",Math.round(effectVolume*100),value->effectVolume=value/100f);
     slider(form,"Camera sensitivity",Math.round(sensitivity*40),value->sensitivity=Math.max(.2f,value/40f));
     Switch invert=new Switch(this);
     invert.setText("Invert vertical camera drag");invert.setChecked(invertCamera);
     invert.setOnCheckedChangeListener((button,checked)->invertCamera=checked);
     form.addView(invert);
     Switch battery=new Switch(this);
     battery.setText("Battery saver");battery.setChecked(frameDelay>=120);
     battery.setOnCheckedChangeListener((button,checked)->{
         frameDelay=checked?145:80;
         view.setRenderScale(checked?.75f:1);
     });
     form.addView(battery);
     ScrollView scroll=new ScrollView(this);scroll.addView(form);
     new AlertDialog.Builder(this).setTitle("Mobile settings").setView(scroll)
             .setPositiveButton("Done",(dialog,choice)->saveSettings()).setOnCancelListener(dialog->saveSettings()).show();
 }

 private void slider(LinearLayout body,String label,int progress,java.util.function.IntConsumer setter){
     TextView title=new TextView(this);title.setText(label);body.addView(title);
     SeekBar slider=new SeekBar(this);slider.setMax(100);slider.setProgress(progress);body.addView(slider);
     slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
         public void onStartTrackingTouch(SeekBar bar){}
         public void onStopTrackingTouch(SeekBar bar){}
         public void onProgressChanged(SeekBar bar,int value,boolean user){
             if(user){setter.accept(value);audio.volume(musicVolume,effectVolume);}
         }
     });
 }

 private void loadSettings(){
     android.content.SharedPreferences prefs=getPreferences(0);
     brightness=prefs.getFloat("sceneBrightness",.8f);
     musicVolume=prefs.getFloat("musicVolume",.5f);
     effectVolume=prefs.getFloat("effectVolume",.7f);
     invertCamera=prefs.getBoolean("invertCamera",false);
     sensitivity=prefs.getFloat("cameraSensitivity",1);
     frameDelay=prefs.getBoolean("batterySaver",false)?145:80;
     view.setRenderScale(frameDelay>=120?.75f:1);
     audio.volume(musicVolume,effectVolume);
 }

 private void saveSettings(){
     getPreferences(0).edit().putFloat("sceneBrightness",brightness).putFloat("musicVolume",musicVolume)
             .putFloat("effectVolume",effectVolume).putFloat("cameraSensitivity",sensitivity)
             .putBoolean("invertCamera",invertCamera).putBoolean("batterySaver",frameDelay>=120).apply();
 }

 private boolean socialContactTap(int x,int y){
     if(actor==null||actor.widgets==null)return false;
     boolean ignores=auxiliaryTab==9;
     java.util.List<Long> names=new java.util.ArrayList<>(ignores?actor.widgets.ignored:actor.widgets.friends.keySet());
     if(!ignores)names.sort((a,b)->Boolean.compare(actor.widgets.friends.getOrDefault(b,0)>0,actor.widgets.friends.getOrDefault(a,0)>0));
     java.util.List<OriginalInterface.Positioned> nodes=combatLayout();
     for(int i=nodes.size()-1;i>=0;i--){
         OriginalInterface.Positioned node=nodes.get(i);OriginalInterface w=node.widget;
         if(w.type!=4)continue;
         float left=COMBAT_X+node.x*COMBAT_SCALE,top=COMBAT_Y+node.y*COMBAT_SCALE;
         if(x<left||x>=left+w.width*COMBAT_SCALE||y<top||y>=top+w.height*COMBAT_SCALE)continue;
         int t=w.anInt214,index=-1;
         if(ignores){if(t>=401&&t<=500)index=t-401;}
         else if(t>=1&&t<=100)index=t-1;
         else if(t>=101&&t<=200)index=t-101;
         else if(t>=701&&t<=800)index=t-601;
         else if(t>=801&&t<=900)index=t-701;
         if(index>=0&&index<names.size()){openContactMenu(names.get(index),ignores,y);return true;}
     }
     return false;
 }

 private void openContactMenu(long name,boolean ignores,int y){
     menuContact=name;menuContactIgnore=ignores;
     String label=ContactAction.decodeName(name);
     menuLabels=ignores?new String[]{"Remove "+label,"Cancel"}:new String[]{"Message "+label,"Remove "+label,"Cancel"};
     menuOps=ignores?new int[]{-11,0}:new int[]{-10,-11,0};
     menuTitle=label;
     menuX=Math.max(0,Math.min(HudLayout.SIDEBAR_X,765-mobileHud.menuWidth(menuLabels)));
     menuY=Math.max(12,Math.min(y,365-MobileHud.MENU_HEADER-menuLabels.length*MobileHud.MENU_ROW));
     render();
 }

 private String socialWidgetText(OriginalInterface widget,String fallback){
     if(actor==null||actor.widgets==null)return fallback;
     int type=widget.anInt214;
     java.util.List<Long> names=new java.util.ArrayList<>(actor.widgets.friends.keySet());
     names.sort((a,b)->Boolean.compare(actor.widgets.friends.getOrDefault(b,0)>0,actor.widgets.friends.getOrDefault(a,0)>0));
     int index=-1;boolean status=false;
     if(type>=1&&type<=100)index=type-1;
     else if(type>=101&&type<=200){index=type-101;status=true;}
     else if(type>=701&&type<=800)index=type-601;
     else if(type>=801&&type<=900){index=type-701;status=true;}
     if(auxiliaryTab==8&&index>=0){
         if(index>=names.size())return "";
         long name=names.get(index);
         return status?(actor.widgets.friends.getOrDefault(name,0)>0?"@gre@Online":"@red@Offline"):ContactAction.decodeName(name);
     }
     if(auxiliaryTab==9&&type>=401&&type<=500){
         java.util.List<Long> ignored=new java.util.ArrayList<>(actor.widgets.ignored);
         index=type-401;return index<ignored.size()?ContactAction.decodeName(ignored.get(index)):"";
     }
     return fallback;
 }

 private void showContacts(boolean ignores){
     ServerUi.Snapshot state=actor==null?null:actor.widgets;
     java.util.List<Long> names=new java.util.ArrayList<>();
     if(state!=null){
         names.addAll(ignores?state.ignored:state.friends.keySet());
         if(!ignores)names.sort((a,b)->Boolean.compare(state.friends.getOrDefault(b,0)>0,state.friends.getOrDefault(a,0)>0));
     }
     String[] labels=new String[names.size()];
     for(int i=0;i<labels.length;i++){
         long encoded=names.get(i);
         labels[i]=ContactAction.decodeName(encoded)+(ignores?"":state.friends.get(encoded)>0?" · Online":" · Offline");
     }
     new AlertDialog.Builder(this).setTitle(ignores?"Ignore list":"Friends")
             .setItems(labels,(dialog,which)->contactOptions(names.get(which),ignores))
             .setPositiveButton("Add",(dialog,which)->contactField(0,ignores))
             .setNegativeButton("Close",null).show();
 }

 private void contactOptions(long name,boolean ignores){
     if(!inWorld()||worldBlocked()||dialogueOpen())return;
     if(ignores){
         new AlertDialog.Builder(this).setTitle(ContactAction.decodeName(name))
                 .setItems(new String[]{"Remove"},(dialog,which)->contactAction.set(new ContactAction(59,name,""))).show();
     }else{
         new AlertDialog.Builder(this).setTitle(ContactAction.decodeName(name))
                 .setItems(new String[]{"Message","Remove"},(dialog,which)->{
                     if(which==0)contactField(name,false);
                     else contactAction.set(new ContactAction(215,name,""));
                 }).show();
     }
 }

 private void contactField(long recipient,boolean ignores){beginChatEntry(recipient,ignores,false);}
 private boolean inWorld() {
     return checking && status.startsWith("WORLD:");
 }

 private void rotateCamera(int direction) {
     rotation = (rotation + direction) & 3;
     cameraYaw=(cameraYaw+direction*512)&2047;
     refreshMap();
 }

 private void handleTap(int x, int y, int button) {
     if(amountTap(x,y))return;
     if(button==1&&dialogueTap(x,y))return;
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
         int mode=mobileHud.chatModeAt(x,y);
         if(mode>=0){
             chatModes[mode]=(chatModes[mode]+1)%(mode==0?4:3);
             contactAction.set(ContactAction.chatModes(chatModes[0],chatModes[1],chatModes[2]));
             mobileHud.setChatModes(chatModes);render();return;
         }
         if(!dialogueOpen()&&mobileHud.scrollChat(x,y,0,mobileHud.visibleChatCount(chatHistory),true)){render();return;}
         if (dialogueOpen() && interfaceId() == -1) tutorialDialog();
         else composePublicChat();
         return;
     }
     if(button==1&&questScrollTap(x,y))return;
     if(panels!=null&&panels.viewportInfo(interfaceId())&&x<HudLayout.SIDEBAR_X&&y<GameSurface.WORLD_HEIGHT){if(panels.infoTap(x,y)){render();return;}}
     if(panels!=null&&panels.viewportTrade(interfaceId())){
         if(x<HudLayout.SIDEBAR_X&&y<GameSurface.WORLD_HEIGHT){if(panels.tradeTap(x,y)){render();return;}}
         else if(hudTab==HudLayout.Tab.INVENTORY){int slot=inventorySlot(x,y);if(slot>=0&&panels.tradeOffer(slot)){render();return;}}
     }
     if(interfaceId()==ServerUi.SHOP&&panels!=null&&panels.viewportShop()){
         if(x<HudLayout.SIDEBAR_X&&y<GameSurface.WORLD_HEIGHT){if(panels.shopTap(x,y)){render();return;}}
         else if(hudTab==HudLayout.Tab.INVENTORY){int slot=inventorySlot(x,y);if(slot>=0&&panels.shopSell(slot)){render();return;}}
     }
     if(interfaceId()==ServerUi.BANK&&panels!=null&&panels.viewportBank()){
         if(x<HudLayout.SIDEBAR_X&&y<GameSurface.WORLD_HEIGHT){if(panels.bankTap(x,y)){render();return;}}
         else if(hudTab==HudLayout.Tab.INVENTORY){int slot=inventorySlot(x,y);if(slot>=0&&panels.bankDeposit(slot)){render();return;}}
     }
     if (x >= HudLayout.SIDEBAR_X) {
         HudLayout.Tab selected = HudLayout.tabAt(x, y);
         if (button == 1 && selected != null) {
             auxiliaryTab=-1;
             cachedTooltip=-1;
             hudTab = selected;
             ackTab(selected.serverTab);
             render();
         } else if (button == 1 && hudTab == HudLayout.Tab.MAP && HudLayout.MAP.contains(x, y)) {
             HudLayout.Box box=HudLayout.MAP;
             float dx=x-(box.x+box.width/2f),dy=y-(box.y+box.height/2f);
             if(x<box.x+33&&y<box.y+33){cameraYaw=0;render();refreshMap();}
             else if(dx*dx+dy*dy<=74*74&&renderedX>=0&&inWorld()&&!worldBlocked()){
                 double angle=cameraYaw*Math.PI/1024.0;
                 double east=dx*Math.cos(angle)-dy*Math.sin(angle);
                 double south=dx*Math.sin(angle)+dy*Math.cos(angle);
                 setDestination(new int[]{renderedX+(int)Math.round(east*8.5/74),renderedY-(int)Math.round(south*8.5/74),renderedPlane},renderedX,renderedY);
                 render();
             }
         } else if (button == 1 && hudTab == HudLayout.Tab.MAP && HudLayout.ROTATE.contains(x, y)) {
             rotateCamera(1);
         } else if(button==1 && HudLayout.MORE.contains(x,y)){
             more();
         } else if(button==1 && hudTab==HudLayout.Tab.SKILLS){
             if(!cachedSkillTap(x,y)){
                 int skill=HudLayout.skillAt(x,y);if(skill>=0)showSkill(skill);
             }
         } else if((button==1||(button==2&&(hudTab==HudLayout.Tab.PRAYER||hudTab==HudLayout.Tab.MAGIC))) && hudTab.ordinal()>=HudLayout.Tab.COMBAT.ordinal()
                 && !worldBlocked()){
             if((auxiliaryTab==8||auxiliaryTab==9)&&y>=42&&y<295){
                 if(!dialogueOpen()&&!socialContactTap(x,y))showContacts(auxiliaryTab==9);
                 return;
             }
             if(originalSidebar()&&!combatLayout().isEmpty()){
                 java.util.List<OriginalInterface.Positioned> layout=combatLayout();
                 for(int i=layout.size()-1;i>=0;i--){
                     OriginalInterface.Positioned node=layout.get(i);OriginalInterface w=node.widget;
                     if(w.atActionType!=1&&w.atActionType!=2&&w.atActionType!=4&&w.atActionType!=5&&w.atActionType!=6)continue;
                     float left=COMBAT_X+node.x*COMBAT_SCALE,top=COMBAT_Y+node.y*COMBAT_SCALE;
                     if(x>=left&&x<left+w.width*COMBAT_SCALE&&y>=top&&y<top+w.height*COMBAT_SCALE){if(button==2){inspectCachedTooltip(w);}else if(w.atActionType==2&&hudTab==HudLayout.Tab.MAGIC&&auxiliaryTab<0){inspectOriginalSpell(w);}else {cachedTooltip=-1;worldAction.set(WorldAction.widgetButton(w.id));render();}break;}
                 }
                 return;
             }
             String[] options=hudOptions();
             for(int i=0;i<options.length;i++)if(HudLayout.option(i).contains(x,y)){
                 interfaceOption(i);
                 break;
             }
         } else {
             int slot = inventorySlot(x,y);
             if (slot >= 0 && !worldBlocked()) {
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
         if(!creationTap(x,y))appearanceDialog();
     } else if (interfaceId() == 8134) {
         showJournal();
     } else if (interfaceId() == -1 && DialogueProtocol.blocksWorld(chatId()) && dialogueOpen()) {
         tutorialDialog();
     } else if (worldBlocked()) {
         if(actor!=null&&ServerUi.panel(interfaceId()))sessionUi();
         else dismissWorldInterface();
     } else {
         worldTap(x, y, button);
     }
 }

 private void dismissWorldInterface() {
     worldAction.set(new WorldAction(130,0,0,0,-1,0));
 }

 private int cachedTooltip=-1;
 private HudLayout.Tab cachedTooltipTab;
 private void inspectCachedTooltip(OriginalInterface widget){
     cachedTooltip=cachedTooltip==widget.anInt230?-1:widget.anInt230;
     cachedTooltipTab=hudTab;
     render();
 }
 private void inspectOriginalSpell(OriginalInterface spell){
     cachedTooltip=-1;
     selectedItemSlot=-1;selectedItemId=-1;
     if(selectedSpell==spell.id){selectedSpell=0;render();return;}
     if(!spell.selected(this::setting,actor)){inspectCachedTooltip(spell);return;}
     if(spell.spellUsableOn!=0){selectedSpell=spell.id;}
     else {selectedSpell=0;worldAction.set(WorldAction.button(spell.id));}
     render();
 }
 private OriginalInterface.Positioned inventoryLayout(){
     if(hudTab!=HudLayout.Tab.INVENTORY&&hudTab!=HudLayout.Tab.EQUIPMENT)return null;
     int widgetId=hudTab==HudLayout.Tab.EQUIPMENT?1688:3214;
     for(OriginalInterface.Positioned node:combatLayout())if(node.widget.type==2&&node.widget.id==widgetId)return node;
     return null;
 }
 private int inventorySlot(int x,int y){
     OriginalInterface.Positioned node=inventoryLayout();
     if(node==null)return HudLayout.itemAt(hudTab,x,y);
     OriginalInterface w=node.widget;
     for(int i=0;i<w.width*w.height;i++){
         int sx=node.x+(i%w.width)*(32+w.invSpritePadX)+(i<20&&w.spritesX!=null?w.spritesX[i]:0);
         int sy=node.y+(i/w.width)*(32+w.invSpritePadY)+(i<20&&w.spritesY!=null?w.spritesY[i]:0);
         float left=COMBAT_X+sx*COMBAT_SCALE,top=COMBAT_Y+sy*COMBAT_SCALE;
         if(x>=left&&x<left+32*COMBAT_SCALE&&y>=top&&y<top+32*COMBAT_SCALE)return i;
     }
     return -1;
 }
 private boolean originalSidebar(){return hudTab==HudLayout.Tab.COMBAT||hudTab==HudLayout.Tab.PRAYER||hudTab==HudLayout.Tab.MAGIC||hudTab==HudLayout.Tab.QUESTS||hudTab==HudLayout.Tab.SKILLS;}
 private final OriginalScrollbar questScrollbar=new OriginalScrollbar();
 private final java.util.Map<Integer,Integer> questScroll=new java.util.HashMap<>();
 private java.util.List<OriginalInterface.Positioned> questContainers(){
     if(actor==null||actor.widgets==null||(hudTab!=HudLayout.Tab.QUESTS&&auxiliaryTab!=13&&auxiliaryTab!=8&&auxiliaryTab!=9))return java.util.Collections.emptyList();
     return OriginalInterface.scrollContainers(actor.widgets.sidebars.getOrDefault(auxiliaryTab>=0?auxiliaryTab:hudTab.serverTab,-1),actor.widgets.offsets,actor.widgets.verticalOffsets);
 }
 private boolean questScrollTap(int x,int y){
     if(dialogueOpen()||worldBlocked())return false;
     float px=(x-COMBAT_X)/COMBAT_SCALE,py=(y-COMBAT_Y)/COMBAT_SCALE;
     for(OriginalInterface.Positioned node:questContainers()){
         OriginalInterface w=node.widget;int left=node.x+w.width;
         if(px<left||px>=left+16||py<node.y||py>=node.y+w.height)continue;
         int current=questScroll.getOrDefault(w.id,0),max=w.scrollMax-w.height;
         if(max<=0||w.height<=32)return true;
         if(py<node.y+16)current-=4;
         else if(py>=node.y+w.height-16)current+=4;
         else {int thumb=Math.min(w.height-32,Math.max(8,(w.height-32)*w.height/w.scrollMax));int track=w.height-32-thumb;if(track>0)current=Math.round((py-node.y-16-thumb/2f)*max/track);}
         questScroll.put(w.id,Math.max(0,Math.min(max,current)));render();return true;
     }
     return false;
 }
 private java.util.List<OriginalInterface.Positioned> combatLayout(){
     if(actor==null||actor.widgets==null)return java.util.Collections.emptyList();
     if(hudTab==HudLayout.Tab.QUESTS||auxiliaryTab==13||auxiliaryTab==8||auxiliaryTab==9)return OriginalInterface.scrolledLayout(actor.widgets.sidebars.getOrDefault(auxiliaryTab>=0?auxiliaryTab:hudTab.serverTab,-1),actor.widgets.offsets,actor.widgets.verticalOffsets,questScroll);
     return OriginalInterface.layout(actor.widgets.sidebars.getOrDefault(auxiliaryTab>=0?auxiliaryTab:hudTab.serverTab,-1),actor.widgets.offsets,actor.widgets.verticalOffsets);
 }
 private static final float COMBAT_SCALE=0.94f;
 private static final int COMBAT_X=557,COMBAT_Y=42;
 private java.util.List<OriginalInterface> combatButtons(){
     if(actor==null||actor.widgets==null)return java.util.Collections.emptyList();
     return OriginalInterface.buttons(actor.widgets.sidebars.getOrDefault(0,-1));
 }
 private String[] hudOptions(){
 switch(hudTab){
 case COMBAT:
     java.util.List<OriginalInterface> buttons=combatButtons();
     if(!buttons.isEmpty()){
         String[] names=new String[buttons.size()];
         for(int i=0;i<names.length;i++)names[i]=buttons.get(i).tooltip;
         return names;
     }
     int[] special=specialWeapon();
     if(special==null)return WorldInterfaces.STYLE_NAMES;
     String[] controls=java.util.Arrays.copyOf(WorldInterfaces.STYLE_NAMES,5);
     int energy=0;
     for(int i=1;i<=10;i++)if(actor.widgets.offsets.getOrDefault(special[2]-i,0)>=500)energy+=10;
     String specialLabel=actor.world==null?null:actor.world.labels.get(special[2]+1);
     controls[4]=specialLabel!=null&&specialLabel.contains("%")?specialLabel.replaceAll("@[a-zA-Z0-9]{3}@",""):"Special · "+energy+"%";
     return controls;
 case PRAYER:return new String[]{"Open prayer list"};
 case MAGIC:return new String[]{"Combat spells","Teleports"};
 case QUESTS:return new String[]{"Open quest list"};
 default:return new String[0];
 }
 }

 private void interfaceOption(int index){
 switch(hudTab){
 case COMBAT:
     java.util.List<OriginalInterface> buttons=combatButtons();
     if(!buttons.isEmpty()){
         if(index>=0&&index<buttons.size())worldAction.set(WorldAction.widgetButton(buttons.get(index).id));
         break;
     }
     int[] special=specialWeapon();
     if(index<4)worldAction.set(WorldAction.button(WorldInterfaces.STYLE[index]));
     else if(special!=null)worldAction.set(WorldAction.button(special[1]));
     break;
 case PRAYER:
     showPrayers();
     break;
 case MAGIC:
     showSpells(index==1);
     break;
 case QUESTS:
     java.util.Map<Integer,String> labels=actor==null||actor.world==null?null:actor.world.labels;
     new AlertDialog.Builder(this).setTitle("Quest journal — "+(labels==null?"QP: unknown":labels.getOrDefault(3985,"QP: unknown")))
         .setItems(WorldInterfaces.questNames(labels),(dialog,choice)->{
             if(WorldInterfaces.QUEST_AVAILABLE[choice])worldAction.set(WorldAction.button(WorldInterfaces.QUEST[choice][0]));
             else new AlertDialog.Builder(this).setTitle(WorldInterfaces.QUEST_NAMES[choice]).setMessage("This quest is not implemented on the server yet.").setPositiveButton("Close",null).show();
         })
         .setNegativeButton("Close",null).show();
     break;
 default: break;
 }
 }

 private int[] specialWeapon(){
     if(actor==null||actor.widgets==null)return null;
     ServerUi.Stack[] equipped=actor.widgets.items(ServerUi.EQUIPMENT);
     if(equipped.length<=3||equipped[3]==null)return null;
     for(int[] weapon:WorldInterfaces.SPECIAL)if(weapon[0]==equipped[3].id)return weapon;
     return null;
 }

 private void showPrayers(){
     String[] rows=WorldInterfaces.PRAYER_NAMES.clone();
     for(int i=0;i<rows.length;i++)
         rows[i]=(setting(WorldInterfaces.PRAYER_GLOW[i])==1?"✓ ":"")+rows[i]+" · Level "+WorldInterfaces.PRAYER_LEVEL[i];
     int points=actor!=null&&actor.skills.length>5?actor.skills[5]:0;
     new AlertDialog.Builder(this).setTitle("Prayer · "+points+" points")
         .setItems(rows,(dialog,index)->worldAction.set(WorldAction.button(WorldInterfaces.PRAYER[index])))
         .setNegativeButton("Close",null).show();
 }

 private void showSpells(boolean teleports){
     boolean ancient=actor!=null&&actor.widgets!=null&&actor.widgets.sidebars.getOrDefault(6,1151)==12855;
     java.util.List<Spellbook.Spell> entries=new java.util.ArrayList<>();
     java.util.List<String> names=new java.util.ArrayList<>();
     for(Spellbook.Spell spell:Spellbook.SPELLS)if(spell.teleport==teleports&&spell.ancient==ancient){
         entries.add(spell);names.add(spell.name+" · "+spell.level);
     }
     new AlertDialog.Builder(this).setTitle(teleports?"Teleports":"Combat spells")
         .setItems(names.toArray(new String[0]),(dialog,index)->spellDetails(entries.get(index)))
         .setNegativeButton("Close",null).show();
 }

 private void spellDetails(Spellbook.Spell spell){
     android.widget.LinearLayout panel=new android.widget.LinearLayout(this);
     panel.setOrientation(android.widget.LinearLayout.VERTICAL);
     panel.setPadding(24,12,24,12);
     android.widget.TextView level=new android.widget.TextView(this);
     level.setText("Magic level "+spell.level+(actor!=null&&actor.skills.length>6?" (current: "+actor.skills[6]+")":""));
     panel.addView(level);
     boolean known=actor!=null&&actor.widgets!=null&&actor.widgets.containers.containsKey(ServerUi.INVENTORY);
     for(int i=0;i<spell.ingredients.length;i+=2){
         int id=spell.ingredients[i],required=spell.ingredients[i+1],available=0;
         if(known)for(ServerUi.Stack stack:actor.widgets.items(ServerUi.INVENTORY))if(stack!=null&&stack.id==id)available+=stack.quantity;
         android.widget.LinearLayout row=new android.widget.LinearLayout(this);
         row.setGravity(android.view.Gravity.CENTER_VERTICAL);
         android.widget.ImageView image=new android.widget.ImageView(this);
         Bitmap bitmap=itemIcon(id);
         if(bitmap!=null)image.setImageBitmap(bitmap);
         row.addView(image,new android.widget.LinearLayout.LayoutParams(48,48));
         android.widget.TextView count=new android.widget.TextView(this);
         count.setText(itemInfo(id).name+"  "+(known?available:"?")+" / "+required);
         if(known)count.setTextColor(available>=required?0xff339933:0xffcc4444);
         row.addView(count);panel.addView(row);
     }
     new AlertDialog.Builder(this).setTitle(spell.name).setView(panel)
         .setNegativeButton("Cancel",null).setPositiveButton(spell.teleport?"Teleport":"Select",(dialog,which)->{
             if(spell.teleport)worldAction.set(WorldAction.button(spell.id));
             else selectedSpell=spell.id;
             render();
         }).show();
 }

 private void showJournal(){
 if(actor==null||actor.world==null)return;
 java.util.Map<Integer,String> labels=actor.world.labels;
 if(scene!=null&&scene.interfaceMedia()!=null&&actor.widgets!=null&&OriginalInterface.interfaceCache!=null&&OriginalInterface.interfaceCache.length>8134&&OriginalInterface.interfaceCache[8134]!=null){
     java.util.List<OriginalInterface.Positioned> nodes=OriginalInterface.layout(8134,actor.widgets.offsets,actor.widgets.verticalOffsets);
     if(!nodes.isEmpty()){
         android.widget.FrameLayout page=new android.widget.FrameLayout(this);
         float scale=Math.min(getResources().getDisplayMetrics().density,(getResources().getDisplayMetrics().widthPixels-48f)/512f);
         int bottom=334;
         for(OriginalInterface.Positioned node:nodes){
             OriginalInterface w=node.widget;
             android.view.View view=null;
             if(w.type==5){
                 Bitmap sprite=w.cachedSprite(scene.interfaceMedia(),false);
                 if(sprite!=null){ImageView image=new ImageView(this);image.setImageBitmap(sprite);image.setScaleType(ImageView.ScaleType.FIT_XY);view=image;}
             }else if(w.type==4){
                 String line=labels.getOrDefault(w.id,w.disabledText);
                 if(line==null||line.isEmpty())continue;
                 view=cachedTextView(w,line,0xff000000|w.textColor,scale);
             }
             if(view!=null){
                 int h=Math.max(w.height,14);
                 android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(Math.max(1,Math.round(w.width*scale)),Math.max(1,Math.round(h*scale)));
                 lp.leftMargin=Math.round(node.x*scale);lp.topMargin=Math.round(node.y*scale);page.addView(view,lp);
                 bottom=Math.max(bottom,node.y+h);
             }
         }
         page.setMinimumHeight(Math.round(bottom*scale));page.setMinimumWidth(Math.round(512*scale));
         ScrollView scroll=new ScrollView(this);scroll.addView(page);
         new AlertDialog.Builder(this).setView(scroll).setPositiveButton("Close",(dialog,choice)->dismissWorldInterface()).setOnCancelListener(dialog->dismissWorldInterface()).show();
         return;
     }
 }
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
 questScroll.clear();panels.reset();audio.resetSession();panelAction.set(null);contactAction.set(null);lastXpRevision=0;xpUntil=0;flashAcknowledged=-1;selectedItemSlot=-1;
 cancelWalk("Ready");syncX=-1;syncY=-1;syncPlane=-1;sceneGeneration++;lastPoseX=-1;lastPoseY=-1;lastPosePlane=-1;actor=null;chatHistory.clear();mobileHud.resetChatScroll();lastNotice="";walk.set(null);action.set(null);worldAction.set(null);rendering.execute(()->scene=null);sceneTargets=java.util.Collections.emptyList();stop=new java.util.concurrent.atomic.AtomicBoolean();final java.util.concurrent.atomic.AtomicBoolean token=stop;
 new Thread(()->{try{AccountLogin.session(host,username,password,(message,pose)->runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&stop==token){status=message;actor=pose;mobileHud.setChatContacts(actor==null?null:actor.widgets,username);sessionUi();captureChat();reconcileMovement();advanceWalk();refreshMap();render();}}),token,walk,action,worldAction,panelAction,contactAction,audio);}catch(Exception e){runOnUiThread(()->{if(isFinishing()||isDestroyed()||stop!=token)return;status="Session failed: "+e.getClass().getSimpleName();render();});}finally{runOnUiThread(()->{if(isFinishing()||isDestroyed()||stop!=token)return;checking=false;walk.set(null);action.set(null);worldAction.set(null);panelAction.set(null);contactAction.set(null);destination=null;panels.reset();audio.resetSession();if(token.get()&&!status.startsWith("Packet error")&&!status.startsWith("Server closed")&&!status.startsWith("Connection lost"))status="Session disconnected";if(!isFinishing())render();});}}).start();}
 @Override protected void onResume(){super.onResume();foreground=true;if(audio!=null)audio.foreground(true);if(view!=null)refreshMap();}
 @Override protected void onPause(){foreground=false;if(audio!=null)audio.foreground(false);super.onPause();}
 @Override protected void onDestroy(){if(stop!=null)stop.set(true);if(panels!=null)panels.reset();if(audio!=null)audio.destroy();rendering.shutdownNow();super.onDestroy();}
 private int renderedYaw,renderedPitch;
 private float renderedZoom;
 private void refreshMap(){
 if(!checking||!foreground||mapLoading||isDestroyed())return;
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
 final float zoom=cameraZoom,light=brightness;
 final java.util.Map<Integer,Integer> groundModels=groundModels(pose);
 final java.util.Map<PlayerAppearance,int[][]> remoteGear=remoteGear(pose);
 final int width=view.sceneWidth(),height=view.sceneHeight(),cycle=renderCycle();
 if(width<2||height<2)return;
 mapLoading=true;
 final java.util.concurrent.atomic.AtomicBoolean session=stop;
 final int generation=sceneGeneration;
 rendering.execute(()->{
 Bitmap next=null,mini=null;
 java.util.List<OriginalScene.Target> targets=java.util.Collections.emptyList();
 String message="";
 try{
 if(scene==null)scene=new OriginalScene(new java.io.File(getFilesDir(),"cache"));
 scene.configure(yaw,pitch,zoom,groundModels,remoteGear);
 scene.setBrightness(light);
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
 if(isDestroyed()||stop!=session||!checking||generation!=sceneGeneration){
 if(result!=null)result.recycle();
 if(small!=null)small.recycle();
 if(!isDestroyed())refreshMap();
 return;
 }
 map=result;sceneTargets=resultTargets;renderedYaw=yaw;renderedPitch=pitch;renderedZoom=zoom;
 if(small!=null)minimap=small;
 renderedX=x;renderedY=y;renderedPlane=plane;renderedRadius=r;renderedRotation=rot;renderedTop=top;mapStatus=info;
 render();
 view.postDelayed(()->{if(!isDestroyed())refreshMap();},result==null?500:frameDelay);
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
 int localTeam=OriginalScene.playerTeam(pose.appearance);
 for(LiveWorld.Entity entity:pose.world.entities){
     float px=(entity.x-x+radius)*4+2,py=(y-entity.y+radius)*4+2;
     int type=entity.kind==LiveWorld.NPC?1:2;
     if(entity.kind==LiveWorld.PLAYER&&entity.appearance!=null&&pose.widgets!=null){
         long name=ContactAction.encodeName(entity.appearance.name);
         if(pose.widgets.friends.getOrDefault(name,0)>0)type=3;
         else if(localTeam!=0&&localTeam==OriginalScene.playerTeam(entity.appearance))type=4;
     }
     drawMapDot(canvas,px,py,type,dot);
 }
 for(LiveWorld.TileEntity item:pose.world.items){
     if(item.plane!=plane)continue;
     drawMapDot(canvas,(item.x-x+radius)*4+2,(y-item.y+radius)*4+2,0,dot);
 }
 drawMapHint(canvas,x,y,radius,pose);
 return image;
 }

 private final Bitmap[] originalMapDots=new Bitmap[5];
 private void drawMapDot(Canvas canvas,float x,float y,int type,Paint paint){
     if(originalMapDots[type]==null&&scene!=null&&scene.interfaceMedia()!=null)
         originalMapDots[type]=OriginalInterface.decodeSprite(scene.interfaceMedia(),"mapdots,"+type);
     Bitmap sprite=originalMapDots[type];
     if(sprite!=null)canvas.drawBitmap(sprite,x-sprite.getWidth()/2f,y-sprite.getHeight()/2f,null);
     else{
         paint.setColor(type==0?0xfff17d66:type==1?0xffffce5c:type==3?0xff00ff00:type==4?0xff00ffff:0xfff1f1ef);
         canvas.drawCircle(x,y,type==0?1:1.5f,paint);
     }
 }

 private Bitmap mapHintMarker,mapHintEdge;
 private void drawMapHint(Canvas canvas,int x,int y,int radius,WorldState.Actor pose){
     if(pose.widgets==null||scene==null||OriginalScene.tick%20>=10)return;
     ServerUi.Snapshot hint=pose.widgets;
     int dx=0,dy=0;
     if(hint.hintType==2){
         dx=(hint.hintX-x)*4+hint.hintOffsetX/32-2;
         dy=(hint.hintY-y)*4+hint.hintOffsetY/32-2;
     }else if(hint.hintType==1||hint.hintType==10){
         LiveWorld.Entity found=null;
         for(LiveWorld.Entity e:pose.world.entities){
             if(e.index==hint.hintIndex&&e.kind==(hint.hintType==1?LiveWorld.NPC:LiveWorld.PLAYER)){found=e;break;}
         }
         if(found==null)return;
         dx=(found.x-x)*4;dy=(found.y-y)*4;
     }else return;
     int distance=dx*dx+dy*dy;
     if(distance>=90000)return;
     if(mapHintMarker==null)mapHintMarker=OriginalInterface.decodeSprite(scene.interfaceMedia(),"mapmarker,1");
     if(mapHintEdge==null)mapHintEdge=OriginalInterface.decodeSprite(scene.interfaceMedia(),"mapedge,0");
     float center=radius*4+2;
     // The current mobile map is north-up; adapt the original edge ellipse to its bitmap bounds.
     if(distance>4225||Math.abs(dx)>center-6||Math.abs(dy)>center-6){
         if(mapHintEdge==null)return;
         double angle=Math.atan2(dx,dy);
         float edgeX=center+(float)Math.sin(angle)*(center-6);
         float edgeY=center-(float)Math.cos(angle)*(center-6);
         canvas.save();canvas.translate(edgeX,edgeY);canvas.rotate((float)Math.toDegrees(angle));
         float scale=Math.min(1f,center/65f);
         canvas.scale(scale,scale);canvas.drawBitmap(mapHintEdge,-mapHintEdge.getWidth()/2f,-mapHintEdge.getHeight()/2f,null);canvas.restore();
     }else if(mapHintMarker!=null){
         canvas.drawBitmap(mapHintMarker,center+dx-mapHintMarker.getWidth()/2f,center-dy-mapHintMarker.getHeight()/2f,null);
     }
 }

 private void drawCombat(Bitmap frame,java.util.List<OriginalScene.Target> targets){
 Canvas canvas=new Canvas(frame);
 Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 paint.setTextSize(11);
 paint.setTextAlign(Paint.Align.CENTER);
 paint.setTypeface(Typeface.DEFAULT_BOLD);
 ServerUi.Snapshot hints=actor==null?null:actor.widgets;
 if(scene!=null&&hints!=null){
     int[] point=scene.groundHint(hints);
     Bitmap arrow=point==null?null:scene.hintSprite(0);
     if(arrow!=null)canvas.drawBitmap(arrow,point[0]-12,point[1]-28,null);
 }
 java.util.ArrayList<int[]> speechBounds=new java.util.ArrayList<>();
 for(OriginalScene.Target target:targets){
 int x=target.screenX,y=target.screenY;
 if(assets!=null){
     Bitmap skull=target.skullIcon>=0&&target.skullIcon<assets.skulls.length?assets.skulls[target.skullIcon]:null;
     Bitmap prayer=target.prayerIcon>=0&&target.prayerIcon<assets.prayers.length?assets.prayers[target.prayerIcon]:null;
     int offset=30;
     if(skull!=null&&target.skullIcon<2){canvas.drawBitmap(skull,target.headX-12,target.headY-offset,null);offset+=25;}
     if(prayer!=null&&(target.kind==LiveWorld.NPC||target.prayerIcon<7))canvas.drawBitmap(prayer,target.headX-12,target.headY-offset,null);
 }
 if(scene!=null&&hints!=null&&target.id==hints.hintIndex){
     if(hints.hintType==1&&target.kind==LiveWorld.NPC&&OriginalScene.tick%20<10){
         Bitmap arrow=scene.hintSprite(0);
         if(arrow!=null)canvas.drawBitmap(arrow,target.headX-12,target.headY-28,null);
     }else if(hints.hintType==10&&target.kind==LiveWorld.PLAYER){
         Bitmap arrow=scene.hintSprite(1);
         int offset=30+(target.skullIcon>=0&&target.skullIcon<2?25:0)+(target.prayerIcon>=0&&target.prayerIcon<7?18:0);
         if(arrow!=null)canvas.drawBitmap(arrow,target.headX-12,target.headY-offset,null);
     }
 }
 if(!target.overheadText.isEmpty()&&mobileHud.visibleOverhead(target)){
     Bitmap speech=scene==null?null:scene.overheadSpeech(target);
     if(speech!=null){
         int sx=target.speechX,sy=target.speechY,half=Math.max(1,(speech.getWidth()-24)/2),height=speech.getHeight()-64;
         boolean overlap=true;
         while(overlap){
             overlap=false;
             for(int[] prior:speechBounds){
                 if(sy+2>prior[1]-prior[3]&&sy-height<prior[1]+2&&sx-half<prior[0]+prior[2]&&sx+half>prior[0]-prior[2]&&prior[1]-prior[3]<sy){
                     sy=prior[1]-prior[3];overlap=true;
                 }
             }
         }
         speechBounds.add(new int[]{sx,sy,half,height});
         canvas.drawBitmap(speech,sx-speech.getWidth()/2f,sy-speech.getHeight()+32,null);
     }
     else{
         paint.setColor(Color.BLACK);canvas.drawText(target.overheadText,x+1,y-53,paint);
         paint.setColor(0xffffff00);canvas.drawText(target.overheadText,x,y-54,paint);
     }
 }
 long combatCycle=System.nanoTime()/20_000_000L;
 if(target.healthUntil>combatCycle&&target.maxHp>0){
 int filled=(int)(30L*Math.max(0,Math.min(target.hp,target.maxHp))/target.maxHp);
 paint.setColor(0xff00ff00);canvas.drawRect(target.headX-15,target.headY-3,target.headX-15+filled,target.headY+2,paint);
 paint.setColor(0xffff0000);canvas.drawRect(target.headX-15+filled,target.headY-3,target.headX+15,target.headY+2,paint);
 }
 for(int slot=0;slot<4;slot++){
 if(target.hitExpiry[slot]<=combatCycle)continue;
 float hx=target.hitX+(slot==2?-15:slot==3?15:0),hy=target.hitY-(slot==1?20:slot>=2?10:0);
 int type=target.hitTypes[slot];
 Bitmap hit=assets!=null&&type>=0&&type<assets.hitsplats.length?assets.hitsplats[type]:null;
 if(hit!=null){
 paint.setColor(Color.WHITE);canvas.drawBitmap(hit,hx-12,hy-12,paint);
 String damage=Integer.toString(target.hitAmounts[slot]);
 Bitmap black=scene==null?null:scene.cacheText(0,false,damage,0xff000000);
 Bitmap white=scene==null?null:scene.cacheText(0,false,damage,0xffffffff);
 if(black!=null&&white!=null){
     canvas.drawBitmap(black,hx-black.getWidth()/2f,hy+4-black.getHeight()+4,null);
     canvas.drawBitmap(white,hx-1-white.getWidth()/2f,hy+3-white.getHeight()+4,null);
 }else{
     paint.setTextAlign(Paint.Align.CENTER);paint.setColor(Color.BLACK);canvas.drawText(damage,hx,hy+4,paint);
     paint.setColor(Color.WHITE);canvas.drawText(damage,hx-1,hy+3,paint);
 }
 }
 }

 }
 }

 private HudLayout.Tab hudTab = HudLayout.Tab.MAP;
 private int auxiliaryTab=-1;
 private boolean openAuxiliary(int tab){
     if(!inWorld()||worldBlocked()||dialogueOpen()||actor==null||actor.widgets==null||scene==null)return false;
     int root=actor.widgets.sidebars.getOrDefault(tab,-1);
     if(OriginalInterface.layout(root,actor.widgets.offsets,actor.widgets.verticalOffsets).isEmpty())return false;
     questScroll.clear();auxiliaryTab=tab;hudTab=HudLayout.Tab.COMBAT;render();return true;
 }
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
         : chatId()==6179 ? ""
         : dialogueOpen() ? "Tap the chatbox to continue" : worldBlocked()?"Tap the world to close the open interface":selectedSpell!=0?"Tap an NPC to cast":"";
 if(selectedItemSlot>=0){
     MobileHud.Item source=MobileHud.slot(MobileHud.field(status,"Inventory ").split(","),selectedItemSlot);
     if(source==null||source.id!=selectedItemId){selectedItemSlot=-1;selectedItemId=-1;}
     else instruction="Use "+itemInfo(selectedItemId).name+" on an item or object";
 }
 else if(instruction.isEmpty()&&actor!=null&&actor.widgets!=null){
     int flashed=actor.widgets.flashTab;
     if(flashed>=0&&actor.widgets.flashRevision!=flashAcknowledged)
         instruction="Open "+HudLayout.TAB_PROMPTS[flashed<14?flashed:0];
 }
 if(chatId()!=6179&&instruction.isEmpty()&&android.os.SystemClock.elapsedRealtime()<xpUntil)instruction=xpNotice;
 if(instruction.isEmpty()&&actor!=null&&actor.widgets!=null&&actor.widgets.walkable==197&&actor.world!=null)
     instruction="Wilderness · "+actor.world.labels.getOrDefault(199,"PvP area");
 mobileHud.setAuxiliaryTitle(auxiliaryTab==11?"Settings":auxiliaryTab==12?"Emotes":auxiliaryTab==13?"Music":auxiliaryTab==8?"Friends":auxiliaryTab==9?"Ignore list":null);
 mobileHud.setCameraYaw(cameraYaw);
 mobileHud.setPlayerStatus(actor!=null&&actor.skills.length>5?Integer.toString(actor.skills[5]):"—",
         actor==null||actor.world==null?"—":actor.world.labels.getOrDefault(149,"—"));
 mobileHud.draw(c, hudTab, status, assets, minimap, overhead,
         destination == null ? movementNotice : "Walking to destination",
         instruction, mapStatus, chatHistory, dialogueOpen() ? chatLines() : new String[0], chatCollapsed, inventoryLayout()!=null?null:originalSidebar()&&!combatLayout().isEmpty()?new String[0]:hudOptions());
 OriginalInterface.Positioned inventoryNode=inventoryLayout();
 if(inventoryNode!=null){
     c.save();c.clipRect(550,42,759,295);c.translate(COMBAT_X,COMBAT_Y);c.scale(COMBAT_SCALE,COMBAT_SCALE);
     OriginalInterface w=inventoryNode.widget;
     String[] slots=MobileHud.field(status,hudTab==HudLayout.Tab.EQUIPMENT?"Equipment ":"Inventory ").split(",");
     for(int i=0;i<w.width*w.height;i++){
         int sx=inventoryNode.x+(i%w.width)*(32+w.invSpritePadX)+(i<20&&w.spritesX!=null?w.spritesX[i]:0);
         int sy=inventoryNode.y+(i/w.width)*(32+w.invSpritePadY)+(i<20&&w.spritesY!=null?w.spritesY[i]:0);
         MobileHud.Item item=MobileHud.slot(slots,i);if(item==null){Bitmap empty=scene==null?null:w.slotSprite(scene.interfaceMedia(),i);if(empty!=null){p.setColor(Color.WHITE);c.drawBitmap(empty,sx,sy,p);}continue;}
         Bitmap icon=itemIcon(item.id);if(icon!=null){p.setColor(Color.WHITE);c.drawBitmap(icon,null,new android.graphics.Rect(sx,sy,sx+32,sy+32),p);}
         if(hudTab==HudLayout.Tab.INVENTORY&&selectedItemSlot==i&&selectedItemId==item.id){p.setColor(Color.WHITE);p.setStyle(Paint.Style.STROKE);c.drawRect(sx,sy,sx+32,sy+32,p);p.setStyle(Paint.Style.FILL);}
         if(item.quantity!=1){String amount=item.quantity<100000?Integer.toString(item.quantity):item.quantity<10000000?item.quantity/1000+"K":item.quantity/1000000+"M";p.setTextSize(11);p.setTextAlign(Paint.Align.LEFT);p.setColor(Color.BLACK);c.drawText(amount,sx+1,sy+10,p);p.setColor(item.quantity<100000?0xffffff00:item.quantity<10000000?0xffffffff:0xff00ff80);c.drawText(amount,sx,sy+9,p);}
     }
     c.restore();
 }
 if(chatId()==6179&&scene!=null&&actor!=null&&actor.widgets!=null){
     java.util.List<OriginalInterface.Positioned> achievement=OriginalInterface.layout(6179,actor.widgets.offsets,actor.widgets.verticalOffsets);
     if(!achievement.isEmpty()){
         c.save();c.clipRect(0,GameSurface.WORLD_HEIGHT,550,c.getHeight());
         c.translate(0,GameSurface.WORLD_HEIGHT);
         String[] lines=chatLines();int[] fields=DialogueProtocol.textFields(6179);
         for(OriginalInterface.Positioned node:achievement){
             OriginalInterface w=node.widget;
             if(w.type==3){p.setColor(0xff000000|w.textColor);p.setStyle(w.aBoolean227?Paint.Style.FILL:Paint.Style.STROKE);c.drawRect(node.x,node.y,node.x+w.width,node.y+w.height,p);p.setStyle(Paint.Style.FILL);}
             else if(w.type==5){
                 Bitmap sprite=w.cachedSprite(scene.interfaceMedia(),false);
                 if(sprite!=null){p.setColor(Color.WHITE);c.drawBitmap(sprite,node.x,node.y,p);}
             }else if(w.type==4){
                 String label=w.disabledText;
                 for(int j=0;j<fields.length&&j<lines.length;j++)if(fields[j]==w.id)label=lines[j];
                 if(actor.world!=null)label=actor.world.labels.getOrDefault(w.id,label);
                 if(label==null||label.isEmpty())continue;
                 Bitmap glyph=scene.interfaceText(w,label,0xff000000|w.textColor);
                 if(glyph!=null){p.setColor(Color.WHITE);c.drawBitmap(glyph,node.x+(w.aBoolean223?(w.width-glyph.getWidth())/2f:0),node.y,p);}
                 else {p.setColor(0xff000000|w.textColor);p.setTextSize(12);p.setTextAlign(w.aBoolean223?Paint.Align.CENTER:Paint.Align.LEFT);c.drawText(label.replaceAll("@[a-zA-Z0-9]{3}@",""),node.x+(w.aBoolean223?w.width/2f:0),node.y+12,p);p.setTextAlign(Paint.Align.LEFT);}
             }
         }
         c.restore();
     }
 }
 if((originalSidebar()||hudTab==HudLayout.Tab.EQUIPMENT)&&scene!=null){
     c.save();c.clipRect(550,42,759,295);
     c.translate(COMBAT_X,COMBAT_Y);c.scale(COMBAT_SCALE,COMBAT_SCALE);
     for(OriginalInterface.Positioned node:combatLayout()){
         if(cachedTooltip>=0&&cachedTooltipTab==hudTab&&hudTab==HudLayout.Tab.MAGIC&&!worldBlocked()&&!dialogueOpen())continue;
         OriginalInterface widget=node.widget;
         if(hudTab==HudLayout.Tab.SKILLS&&widget.type==4&&widget.disabledText!=null&&widget.disabledText.contains("\\n"))continue;
         boolean selected=widget.selected(this::setting,actor);
         if(widget.type==5){
             Bitmap sprite=widget.cachedSprite(scene.interfaceMedia(),selected);
             if(sprite!=null){p.setColor(Color.WHITE);c.drawBitmap(sprite,node.x,node.y,p);}
             if(hudTab==HudLayout.Tab.MAGIC&&selectedSpell==widget.id){p.setColor(Color.WHITE);p.setStyle(Paint.Style.STROKE);c.drawRect(node.x,node.y,node.x+widget.width,node.y+widget.height,p);p.setStyle(Paint.Style.FILL);}
         }else if(widget.type==3){
             p.setColor(0xff000000|(selected?widget.anInt219:widget.textColor));
             p.setStyle(widget.aBoolean227?Paint.Style.FILL:Paint.Style.STROKE);
             c.drawRect(node.x,node.y,node.x+widget.width,node.y+widget.height,p);
             p.setStyle(Paint.Style.FILL);
         }else if(widget.type==4){
             String label=selected&&widget.enabledText!=null&&!widget.enabledText.isEmpty()?widget.enabledText:widget.disabledText;
             if(actor!=null&&actor.world!=null)label=actor.world.labels.getOrDefault(widget.id,label);
             label=widget.resolveText(label,this::setting,actor);
             if(auxiliaryTab==8||auxiliaryTab==9)label=socialWidgetText(widget,label);
             if(label==null)continue;
             p.setColor(0xff000000|(selected?widget.anInt219:widget.textColor));p.setTextSize(12);
             p.setTextAlign(widget.aBoolean223?Paint.Align.CENTER:Paint.Align.LEFT);
             if(hudTab==HudLayout.Tab.QUESTS||auxiliaryTab==8||auxiliaryTab==9){
                 if(label.startsWith("@red@"))p.setColor(0xffff0000);
                 else if(label.startsWith("@yel@"))p.setColor(0xffffff00);
                 else if(label.startsWith("@gre@"))p.setColor(0xff00ff00);
                 label=label.replaceAll("@[a-zA-Z0-9]{3}@","");
             }
             Bitmap originalText=scene.interfaceText(widget,label,p.getColor());
             if(originalText!=null){
                 p.setColor(Color.WHITE);
                 c.drawBitmap(originalText,node.x+(widget.aBoolean223?(widget.width-originalText.getWidth())/2f:0),node.y,p);
             }else c.drawText(label,node.x+(widget.aBoolean223?widget.width/2f:0),node.y+12,p);
             p.setTextAlign(Paint.Align.LEFT);
         }
     }
     if(cachedTooltip>=0&&cachedTooltipTab==hudTab&&!worldBlocked()&&!dialogueOpen()){
         p.setColor(0xff30291f);c.drawRect(0,0,190,260,p);
         for(OriginalInterface.Positioned node:OriginalInterface.layout(cachedTooltip,java.util.Collections.emptyMap(),java.util.Collections.emptyMap())){
             OriginalInterface w=node.widget;
             int x=node.x,y=node.y;
             boolean selected=w.selected(this::setting,actor);
             if(w.type==5){Bitmap sprite=w.cachedSprite(scene.interfaceMedia(),selected);if(sprite!=null){p.setColor(Color.WHITE);c.drawBitmap(sprite,x,y,p);}}
             else if(w.type==3){p.setColor(0xff000000|w.textColor);p.setStyle(w.aBoolean227?Paint.Style.FILL:Paint.Style.STROKE);c.drawRect(x,y,x+w.width,y+w.height,p);p.setStyle(Paint.Style.FILL);}
             else if(w.type==4||w.type==8){
                 String label=selected&&w.enabledText!=null&&!w.enabledText.isEmpty()?w.enabledText:w.disabledText;
                 if(actor!=null&&actor.world!=null)label=actor.world.labels.getOrDefault(w.id,label);
                 label=w.resolveText(label,this::setting,actor);
                 if(label==null)continue;
                 Bitmap glyph=scene.interfaceText(w,label,0xff000000|(selected?w.anInt219:w.textColor));
                 if(glyph!=null){p.setColor(Color.WHITE);c.drawBitmap(glyph,x+(w.aBoolean223?(w.width-glyph.getWidth())/2f:0),y,p);}
             }
         }
     }
     for(OriginalInterface.Positioned node:questContainers()){
         OriginalInterface w=node.widget;
         questScrollbar.draw(c,scene.interfaceMedia(),node.x+w.width,node.y,w.height,w.scrollMax,questScroll.getOrDefault(w.id,0));
     }
     c.restore();
 }
 drawCreation(c,p);
 if(panels!=null){panels.drawBank(c,p);panels.drawShop(c,p);panels.drawTrade(c,p);panels.drawInfo(c,p);}
 // Read the existing Pest Control server messages without changing game rules.
 java.util.regex.Matcher pcPosition=java.util.regex.Pattern.compile("Player (\\d+),(\\d+)").matcher(status);
 if(pcPosition.find()){
     int px=Integer.parseInt(pcPosition.group(1)),py=Integer.parseInt(pcPosition.group(2));
     if(px>=2620&&px<=2690&&py>=2560&&py<=2635){
         String[] stats={"Time remaining:","The knights current health is","Your current pc damage is"};
         String[] values=new String[3];
         java.util.Iterator<String> messages=chatHistory.descendingIterator();
         while(messages.hasNext()){
             String msg=messages.next();
             if(msg.contains("The Pest Control game has begun!"))break;
             for(int i=0;i<stats.length;i++)if(values[i]==null&&msg.startsWith(stats[i]))values[i]=msg;
         }
         p.setColor(0xe6221b12);c.drawRoundRect(12,52,280,143,7,7,p);
         p.setTextAlign(Paint.Align.LEFT);p.setTypeface(Typeface.DEFAULT_BOLD);
         p.setTextSize(15);p.setColor(0xffefca76);c.drawText("Pest Control",22,72,p);
         p.setTypeface(Typeface.DEFAULT);p.setTextSize(12);p.setColor(0xfff5ead4);
         for(int i=0;i<values.length;i++)c.drawText(values[i]==null?"Awaiting server update":values[i],22,91+i*19,p);
     }
 }
 // Fight Caves uses the server's own wave announcement and exact arena bounds.
 java.util.regex.Matcher cavePosition=java.util.regex.Pattern.compile("Player (\\d+),(\\d+)").matcher(status);
 if(cavePosition.find()){
     int cx=Integer.parseInt(cavePosition.group(1)),cy=Integer.parseInt(cavePosition.group(2));
     if(cx>=2360&&cx<=2445&&cy>=5045&&cy<=5125){
         String wave="Awaiting wave announcement";
         java.util.Iterator<String> history=chatHistory.descendingIterator();
         while(history.hasNext()){
             String msg=history.next().replaceAll("@[a-zA-Z0-9]{3}@","");
             if(msg.startsWith("You are now on wave ")){wave=msg;break;}
         }
         p.setColor(0xe6221b12);c.drawRoundRect(12,52,280,104,7,7,p);
         p.setTextAlign(Paint.Align.LEFT);p.setTypeface(Typeface.DEFAULT_BOLD);
         p.setTextSize(15);p.setColor(0xffefca76);c.drawText("Fight Caves",22,72,p);
         p.setTypeface(Typeface.DEFAULT);p.setTextSize(12);p.setColor(0xfff5ead4);
         c.drawText(wave,22,91,p);
     }
 }
 // Castle Wars uses server-owned walkable interfaces, not a blocking dialog.
 if(actor!=null&&actor.widgets!=null&&actor.world!=null){
     int overlay=interfaceId()==5596||actor.widgets.walkable==11908?5596:actor.widgets.walkable;
     int[] ids=overlay==6673?new int[]{6570,6572,6664}:overlay==11146?new int[]{11147,11148,11155}:overlay==5596?new int[]{11935,11937,11938}:overlay==4535?new int[]{4536}:null;
     if(ids!=null){
         p.setColor(0xe6221b12);c.drawRoundRect(12,52,280,143,7,7,p);
         p.setTextAlign(Paint.Align.LEFT);p.setTypeface(Typeface.DEFAULT_BOLD);
         p.setTextSize(15);p.setColor(0xffefca76);
         c.drawText(overlay==6673?"Castle Wars - Waiting room":overlay==5596?"Fishing Trawler":overlay==4535?"Barrows":"Castle Wars - Match",22,72,p);
         p.setTypeface(Typeface.DEFAULT);p.setTextSize(12);p.setColor(0xfff5ead4);
         for(int i=0;i<ids.length;i++){
             String line=actor.world.labels.getOrDefault(ids[i],"");
             if(overlay==5596)line=new String[]{"Net: ","Fish caught: ","Time: "}[i]+line.replaceAll("@[a-zA-Z0-9]{3}@","");
             c.drawText(line,22,91+i*19,p);
         }
     }
 }
 if(chatId()!=6179&&android.os.SystemClock.elapsedRealtime()<xpUntil){
     p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(17);
     p.setColor(0xdd211b15);c.drawRoundRect(134,11,401,44,8,8,p);
     p.setColor(0xffefca76);c.drawText(xpNotice,267,33,p);
     p.setTypeface(Typeface.DEFAULT);p.setTextAlign(Paint.Align.LEFT);
 }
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
 if(world){drawDialogue(c,p);drawAmount(c,p);}
 view.submitFrame(hud,world,map,renderedTop);
 }
 private void itemMenu(int slot, int y, boolean gear) {
     String prefix = gear ? "Equipment " : "Inventory ";
     MobileHud.Item item = MobileHud.slot(MobileHud.field(status, prefix).split(","), slot);
     if (item == null) return;

     if(!gear&&selectedSpell!=0){
         OriginalInterface[] cache=OriginalInterface.interfaceCache;
         if(cache!=null&&selectedSpell<cache.length&&cache[selectedSpell]!=null&&(cache[selectedSpell].spellUsableOn&16)!=0){
             panelAction.set(PanelAction.castOnItem(slot,item.id,selectedSpell));selectedSpell=0;render();
         }
         return;
     }
     if(!gear&&selectedItemSlot>=0){
         MobileHud.Item source=MobileHud.slot(MobileHud.field(status,"Inventory ").split(","),selectedItemSlot);
         if(selectedItemSlot!=slot&&source!=null&&source.id==selectedItemId)
             panelAction.set(PanelAction.useOnItem(selectedItemSlot,selectedItemId,slot,item.id));
         selectedItemSlot=-1;
         render();
         return;
     }
     ItemInfo info = itemInfo(item.id);
     java.util.ArrayList<String> labels = new java.util.ArrayList<>();
     java.util.ArrayList<Integer> operations = new java.util.ArrayList<>();
     if (gear) {
         labels.add("Remove");
         operations.add(145);
     } else {
         for (int i = 0; i < 3; i++) {
             if (info.actions[i] != null) {
                 labels.add(info.actions[i]+" @lre@"+info.name);
                 operations.add(i == 0 ? 122 : i==1?41:16);
             }
         }
         labels.add("Use @lre@"+info.name);
         operations.add(-2);
         if(info.actions[3]!=null){labels.add(info.actions[3]+" @lre@"+info.name);operations.add(75);}
         labels.add((info.actions[4]==null?"Drop":info.actions[4])+" @lre@"+info.name);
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
     menuX = Math.max(0,Math.min(HudLayout.SIDEBAR_X,765-mobileHud.menuWidth(menuLabels)));
     menuY = Math.max(12, Math.min(y, 365 - MobileHud.MENU_HEADER - menuLabels.length * MobileHud.MENU_ROW));
     render();
 }
}
