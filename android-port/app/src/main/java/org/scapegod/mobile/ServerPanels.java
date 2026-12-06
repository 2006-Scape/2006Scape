package org.scapegod.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/** Touch controls for bank, shop and trade widgets driven by the server. */
final class ServerPanels {
    private final Activity activity;
    private final IntFunction<String> itemName;
    private final Consumer<PanelAction> send;
    private final Runnable close;
    private java.util.function.IntFunction<android.graphics.Bitmap> itemIcon;
    void setItemIcon(java.util.function.IntFunction<android.graphics.Bitmap> icons){itemIcon=icons;}
    private java.util.function.Supplier<StreamLoader> media;
    void setMedia(java.util.function.Supplier<StreamLoader> source){media=source;}
    interface FontRenderer {android.graphics.Bitmap draw(OriginalInterface widget,String label,int color);}
    private FontRenderer fonts;
    void setFonts(FontRenderer renderer){fonts=renderer;}
    private android.view.View cachedLabel(int id,String label){
        OriginalInterface[] cache=OriginalInterface.interfaceCache;
        OriginalInterface w=cache!=null&&id>=0&&id<cache.length?cache[id]:null;
        android.widget.LinearLayout lines=new android.widget.LinearLayout(activity);lines.setOrientation(1);
        for(String part:label.replace("\\n","\n").split("\n",-1)){
            android.graphics.Bitmap bitmap=w==null||fonts==null?null:fonts.draw(w,part,0xff000000|w.textColor);
            if(bitmap!=null){
                android.widget.ImageView image=new android.widget.ImageView(activity);image.setImageBitmap(bitmap);image.setContentDescription(part);
                image.setScaleType(android.widget.ImageView.ScaleType.FIT_START);
                float density=activity.getResources().getDisplayMetrics().density;
                lines.addView(image,new android.widget.LinearLayout.LayoutParams(Math.round(bitmap.getWidth()*density),Math.round(bitmap.getHeight()*density)));
            }else{
                android.widget.TextView text=new android.widget.TextView(activity);text.setText(part);lines.addView(text);
            }
        }
        return lines;
    }
    private android.widget.LinearLayout bankContent;
    private String bankSignature="";
    private boolean bankInsert;
    private static final class BankDrag {final int slot,id;BankDrag(int slot,int id){this.slot=slot;this.id=id;}}
    private AlertDialog dialog;
    private int panel=-1,amountRevision;
    private ServerUi.Snapshot snapshot;
    private Map<Integer,String> labels;
    private ArrayAdapter<String> adapter;
    private final List<Runnable> actions=new ArrayList<>();
    private List<String> previous=new ArrayList<>();

    ServerPanels(Activity activity,IntFunction<String> itemName,Consumer<PanelAction> send,Runnable close){
        this.activity=activity;this.itemName=itemName;this.send=send;this.close=close;
    }

    void update(int id,ServerUi.Snapshot incoming,Map<Integer,String> strings){
        if(incoming==null)return;
        snapshot=incoming;
        labels=strings;
        if(!ServerUi.panel(id)){
            dismiss();
            panel=-1;
        }else{
            if(panel!=id){
                dismiss();
                panel=id;
                if(!(id==ServerUi.BANK&&viewportBank())&&!(id==ServerUi.SHOP&&viewportShop())&&!viewportTrade(id)&&!viewportInfo(id))open();
            }
            if(adapter!=null)rows();
            if(bankContent!=null)bankRows();
        }
        if(incoming.amountRevision!=amountRevision){
            amountRevision=incoming.amountRevision;
            if(ServerUi.panel(id)&&((dialog!=null&&dialog.isShowing())||(id==ServerUi.BANK&&viewportBank())||(id==ServerUi.SHOP&&viewportShop())||viewportTrade(id)))promptAmount(id);
        }
    }

    void reset(){
        dismiss();
        panel=-1;
        amountRevision=0;
    }

    private final class CacheScrollView extends android.widget.ScrollView {
        private final OriginalScrollbar scrollbar=new OriginalScrollbar();
        private final float density;
        private boolean thumbDrag;
        CacheScrollView(){
            super(activity);density=activity.getResources().getDisplayMetrics().density;
            setVerticalScrollBarEnabled(false);setPadding(0,0,Math.round(16*density),0);
        }
        private int contentHeight(){return getChildCount()==0?0:getChildAt(0).getHeight();}
        @Override protected void dispatchDraw(android.graphics.Canvas canvas){
            super.dispatchDraw(canvas);
            int height=Math.round(getHeight()/density),maximum=Math.round(contentHeight()/density);
            if(maximum<=height)return;
            canvas.save();canvas.translate(getWidth()-16*density,getScrollY());canvas.scale(density,density);
            scrollbar.draw(canvas,media==null?null:media.get(),0,0,height,maximum,Math.round(getScrollY()/density));
            canvas.restore();
        }
        @Override public boolean onInterceptTouchEvent(android.view.MotionEvent event){
            if(event.getActionMasked()==android.view.MotionEvent.ACTION_DOWN){
                thumbDrag=event.getX()>=getWidth()-16*density&&contentHeight()>getHeight();
                if(thumbDrag)return true;
            }
            return thumbDrag||super.onInterceptTouchEvent(event);
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent event){
            int action=event.getActionMasked();
            if(action==android.view.MotionEvent.ACTION_DOWN&&event.getX()>=getWidth()-16*density&&contentHeight()>getHeight())thumbDrag=true;
            if(!thumbDrag)return super.onTouchEvent(event);
            if(action==android.view.MotionEvent.ACTION_DOWN||action==android.view.MotionEvent.ACTION_MOVE){
                int height=Math.round(getHeight()/density),maximum=Math.round(contentHeight()/density);
                float y=event.getY()/density;
                int position=Math.round(getScrollY()/density);
                if(y<16)position-=4;
                else if(y>=height-16)position+=4;
                else if(height>32&&maximum>height){
                    int thumb=Math.min(height-32,Math.max(8,(height-32)*height/maximum));
                    int track=height-32-thumb;
                    if(track>0)position=Math.round((y-16-thumb/2f)*(maximum-height)/track);
                }
                scrollTo(0,Math.round(Math.max(0,Math.min(maximum-height,position))*density));invalidate();
            }
            if(action==android.view.MotionEvent.ACTION_UP||action==android.view.MotionEvent.ACTION_CANCEL)thumbDrag=false;
            return true;
        }
    }
    boolean viewportBank(){
        if(OriginalInterface.interfaceCache==null||media==null||media.get()==null)return false;
        for(OriginalInterface.Positioned n:OriginalInterface.layout(ServerUi.BANK,java.util.Collections.emptyMap(),java.util.Collections.emptyMap()))if(n.widget.id==ServerUi.BANK_ITEMS&&n.widget.type==2)return true;
        return false;
    }
    boolean viewportInfo(int id){
        if(id!=12140&&id!=1908&&id!=ServerUi.EQUIPMENT_STATS&&id!=ServerUi.PIN&&id!=ServerUi.PIN_SETTINGS)return false;
        if(OriginalInterface.interfaceCache==null||media==null||media.get()==null||fonts==null)return false;
        java.util.List<OriginalInterface.Positioned> nodes=OriginalInterface.layout(id,java.util.Collections.emptyMap(),java.util.Collections.emptyMap());
        if(id==ServerUi.PIN){int digits=0;for(OriginalInterface.Positioned n:nodes)for(int label:ServerUi.PIN_LABELS)if(n.widget.id==label)digits++;return digits==ServerUi.PIN_LABELS.length;}
        if(id==ServerUi.PIN_SETTINGS){for(OriginalInterface.Positioned n:nodes)if(n.widget.id==15078)return true;return false;}
        return !nodes.isEmpty();
    }
    void drawInfo(android.graphics.Canvas c,android.graphics.Paint p){
        if(snapshot==null||dialog!=null||!viewportInfo(panel))return;
        c.save();c.translate(19,4);p.setColor(0xff30291e);c.drawRect(0,0,512,334,p);
        for(OriginalInterface.Positioned n:OriginalInterface.layout(panel,snapshot.offsets,snapshot.verticalOffsets)){
            OriginalInterface w=n.widget;android.graphics.Bitmap bitmap=null;
            if(w.type==5)bitmap=w.cachedSprite(media.get(),false);
            else if(w.type==4)bitmap=fonts.draw(w,text(w.id,w.disabledText==null?"":w.disabledText),0xff000000|w.textColor);
            else if(w.type==3){p.setColor(0xff000000|w.textColor);p.setStyle(w.aBoolean227?android.graphics.Paint.Style.FILL:android.graphics.Paint.Style.STROKE);c.drawRect(n.x,n.y,n.x+w.width,n.y+w.height,p);p.setStyle(android.graphics.Paint.Style.FILL);}
            if(bitmap!=null){p.setColor(0xffffffff);c.drawBitmap(bitmap,n.x+(w.type==4&&w.aBoolean223?(w.width-bitmap.getWidth())/2f:0),n.y,p);}
        }c.restore();
    }
    boolean infoTap(int x,int y){
        if(snapshot==null||dialog!=null||!viewportInfo(panel))return false;
        x-=19;y-=4;
        java.util.List<OriginalInterface.Positioned> nodes=OriginalInterface.layout(panel,snapshot.offsets,snapshot.verticalOffsets);
        if(panel==ServerUi.PIN){
            for(OriginalInterface.Positioned n:nodes)for(int i=0;i<ServerUi.PIN_LABELS.length;i++)if(n.widget.id==ServerUi.PIN_LABELS[i]){
                String digit=text(n.widget.id,"");
                if(digit.length()==1&&Character.isDigit(digit.charAt(0))&&x>=n.x-8&&x<n.x+Math.max(20,n.widget.width)+8&&y>=n.y-8&&y<n.y+Math.max(16,n.widget.height)+8){send.accept(PanelAction.button(panel,58025+i));return true;}
            }
        }
        for(OriginalInterface.Positioned n:nodes){
            OriginalInterface w=n.widget;
            if(w.atActionType==0||x<n.x||y<n.y||x>=n.x+w.width||y>=n.y+w.height)continue;
            String tip=w.tooltip==null?"":w.tooltip.toLowerCase(java.util.Locale.ROOT);
            if(w.atActionType==3||tip.contains("close"))close.run();
            else if(panel==ServerUi.PIN_SETTINGS&&w.id==15078)send.accept(PanelAction.button(panel,58230));
            else if(panel!=ServerUi.PIN)send.accept(PanelAction.button(panel,w.id));
            return true;
        }return true;
    }
    boolean viewportTrade(int id){
        if(id!=ServerUi.TRADE&&id!=ServerUi.TRADE_CONFIRM)return false;
        if(OriginalInterface.interfaceCache==null||media==null||media.get()==null)return false;
        int accept=id==ServerUi.TRADE?13092:13218;
        for(OriginalInterface.Positioned n:OriginalInterface.layout(id,java.util.Collections.emptyMap(),java.util.Collections.emptyMap()))if(n.widget.id==accept)return true;
        return false;
    }
    void drawTrade(android.graphics.Canvas c,android.graphics.Paint p){
        if(snapshot==null||dialog!=null||!viewportTrade(panel))return;
        c.save();c.translate(19,4);p.setColor(0xff30291e);c.drawRect(0,0,512,334,p);
        for(OriginalInterface.Positioned n:OriginalInterface.layout(panel,snapshot.offsets,snapshot.verticalOffsets)){
            OriginalInterface w=n.widget;android.graphics.Bitmap bitmap=null;
            if(w.type==5)bitmap=w.cachedSprite(media.get(),false);
            else if(w.type==4&&fonts!=null)bitmap=fonts.draw(w,text(w.id,w.disabledText==null?"":w.disabledText),0xff000000|w.textColor);
            else if(w.type==3){p.setColor(0xff000000|w.textColor);p.setStyle(w.aBoolean227?android.graphics.Paint.Style.FILL:android.graphics.Paint.Style.STROKE);c.drawRect(n.x,n.y,n.x+w.width,n.y+w.height,p);p.setStyle(android.graphics.Paint.Style.FILL);}
            if(bitmap!=null){p.setColor(0xffffffff);c.drawBitmap(bitmap,n.x+(w.type==4&&w.aBoolean223?(w.width-bitmap.getWidth())/2f:0),n.y,p);}
            if(w.type==2&&w.width>0&&(w.id==ServerUi.TRADE_OFFER||w.id==ServerUi.TRADE_OTHER)){
                ServerUi.Stack[] items=snapshot.items(w.id);
                for(int j=0;j<Math.min(items.length,w.width*w.height);j++){ServerUi.Stack item=items[j];if(item==null)continue;
                    int x=n.x+j%w.width*(32+w.invSpritePadX),y=n.y+j/w.width*(32+w.invSpritePadY);
                    android.graphics.Bitmap icon=itemIcon==null?null:itemIcon.apply(item.id);if(icon!=null){p.setColor(0xffffffff);c.drawBitmap(icon,x,y,p);}
                    if(item.quantity!=1){p.setTextAlign(android.graphics.Paint.Align.LEFT);p.setTextSize(11);p.setColor(0xffffff00);c.drawText(Integer.toString(item.quantity),x,y+10,p);}
                }
            }
        }if(panel==ServerUi.TRADE)drawBankMenu(c,p);c.restore();
    }
    boolean tradeTap(int x,int y){
        if(snapshot==null||dialog!=null||!viewportTrade(panel))return false;
        x-=19;y-=4;if(panel==ServerUi.TRADE&&bankMenuTap(x,y))return true;
        for(OriginalInterface.Positioned n:OriginalInterface.layout(panel,snapshot.offsets,snapshot.verticalOffsets)){
            OriginalInterface w=n.widget;
            if(panel==ServerUi.TRADE&&w.type==2&&w.id==ServerUi.TRADE_OFFER&&w.width>0&&x>=n.x&&y>=n.y&&x<n.x+w.width*(32+w.invSpritePadX)&&y<n.y+w.height*(32+w.invSpritePadY)){
                int slot=(y-n.y)/(32+w.invSpritePadY)*w.width+(x-n.x)/(32+w.invSpritePadX);ServerUi.Stack[] items=snapshot.items(w.id);
                if(slot<items.length&&items[slot]!=null)openBankMenu(w.id,slot,items[slot]);return true;
            }
            if(x>=n.x&&y>=n.y&&x<n.x+w.width&&y<n.y+w.height){
                if(w.id==(panel==ServerUi.TRADE?13092:13218)){send.accept(PanelAction.button(panel,w.id));return true;}
                if(w.atActionType!=0&&w.tooltip!=null){String tip=w.tooltip.toLowerCase(java.util.Locale.ROOT);if(tip.contains("decline")||tip.contains("close")){close.run();return true;}}
            }
        }return true;
    }
    boolean tradeOffer(int slot){
        if(panel!=ServerUi.TRADE||snapshot==null||dialog!=null||!viewportTrade(panel))return false;
        ServerUi.Stack[] items=snapshot.items(ServerUi.TRADE_PACK);if(slot>=0&&slot<items.length&&items[slot]!=null)openBankMenu(ServerUi.TRADE_PACK,slot,items[slot]);return true;
    }
    boolean viewportShop(){
        if(OriginalInterface.interfaceCache==null||media==null||media.get()==null)return false;
        for(OriginalInterface.Positioned n:OriginalInterface.layout(ServerUi.SHOP,java.util.Collections.emptyMap(),java.util.Collections.emptyMap()))if(n.widget.id==ServerUi.SHOP_ITEMS&&n.widget.type==2)return true;
        return false;
    }
    void drawShop(android.graphics.Canvas c,android.graphics.Paint p){
        if(panel!=ServerUi.SHOP||snapshot==null||dialog!=null||!viewportShop())return;
        c.save();c.translate(19,4);p.setColor(0xff30291e);c.drawRect(0,0,512,334,p);
        for(OriginalInterface.Positioned n:OriginalInterface.layout(ServerUi.SHOP,snapshot.offsets,snapshot.verticalOffsets)){
            OriginalInterface w=n.widget;android.graphics.Bitmap bitmap=null;
            if(w.type==5)bitmap=w.cachedSprite(media.get(),false);
            else if(w.type==4&&fonts!=null)bitmap=fonts.draw(w,text(w.id,w.disabledText==null?"":w.disabledText),0xff000000|w.textColor);
            else if(w.type==3){p.setColor(0xff000000|w.textColor);p.setStyle(w.aBoolean227?android.graphics.Paint.Style.FILL:android.graphics.Paint.Style.STROKE);c.drawRect(n.x,n.y,n.x+w.width,n.y+w.height,p);p.setStyle(android.graphics.Paint.Style.FILL);}
            if(bitmap!=null){p.setColor(0xffffffff);c.drawBitmap(bitmap,n.x+(w.type==4&&w.aBoolean223?(w.width-bitmap.getWidth())/2f:0),n.y,p);}
            if(w.type==2&&w.id==ServerUi.SHOP_ITEMS&&w.width>0){
                ServerUi.Stack[] items=snapshot.items(w.id);
                for(int j=0;j<Math.min(items.length,w.width*w.height);j++){ServerUi.Stack item=items[j];if(item==null)continue;
                    int x=n.x+j%w.width*(32+w.invSpritePadX),y=n.y+j/w.width*(32+w.invSpritePadY);
                    android.graphics.Bitmap icon=itemIcon==null?null:itemIcon.apply(item.id);if(icon!=null){p.setColor(0xffffffff);c.drawBitmap(icon,x,y,p);}
                    p.setTextAlign(android.graphics.Paint.Align.LEFT);p.setTextSize(11);p.setColor(item.quantity==0?0xffff0000:0xffffff00);c.drawText(Integer.toString(item.quantity),x,y+10,p);
                }
            }
        }drawBankMenu(c,p);c.restore();
    }
    boolean shopTap(int x,int y){
        if(panel!=ServerUi.SHOP||snapshot==null||dialog!=null||!viewportShop())return false;
        x-=19;y-=4;if(bankMenuTap(x,y))return true;
        for(OriginalInterface.Positioned n:OriginalInterface.layout(ServerUi.SHOP,snapshot.offsets,snapshot.verticalOffsets)){
            OriginalInterface w=n.widget;
            if(w.type==2&&w.id==ServerUi.SHOP_ITEMS&&w.width>0&&x>=n.x&&y>=n.y&&x<n.x+w.width*(32+w.invSpritePadX)&&y<n.y+w.height*(32+w.invSpritePadY)){
                int slot=(y-n.y)/(32+w.invSpritePadY)*w.width+(x-n.x)/(32+w.invSpritePadX);ServerUi.Stack[] items=snapshot.items(w.id);
                if(slot<items.length&&items[slot]!=null)openBankMenu(w.id,slot,items[slot]);return true;
            }
            if(w.atActionType!=0&&w.tooltip!=null&&w.tooltip.toLowerCase(java.util.Locale.ROOT).contains("close")&&x>=n.x&&y>=n.y&&x<n.x+w.width&&y<n.y+w.height){close.run();return true;}
        }return true;
    }
    boolean shopSell(int slot){
        if(panel!=ServerUi.SHOP||snapshot==null||dialog!=null||!viewportShop())return false;
        ServerUi.Stack[] items=snapshot.items(ServerUi.SHOP_PACK);if(slot>=0&&slot<items.length&&items[slot]!=null)openBankMenu(ServerUi.SHOP_PACK,slot,items[slot]);return true;
    }
    private int bankScroll;
    private float bankScale(){return 1f;}
    private java.util.List<OriginalInterface.Positioned> bankNodes(){return OriginalInterface.layout(ServerUi.BANK,snapshot.offsets,snapshot.verticalOffsets);}
    private int bankHeight(OriginalInterface.Positioned n){
        for(OriginalInterface.Positioned container:OriginalInterface.scrollContainers(ServerUi.BANK,snapshot.offsets,snapshot.verticalOffsets)){
            if(n.x>=container.x&&n.y>=container.y&&n.y<container.y+container.widget.height)
                return Math.max(1,container.y+container.widget.height-n.y);
        }
        return Math.max(32,250-n.y);
    }
    void drawBank(android.graphics.Canvas c,android.graphics.Paint p){
        if(panel!=ServerUi.BANK||snapshot==null||!viewportBank()||dialog!=null)return;
        c.save();c.translate(19,4);c.scale(bankScale(),bankScale());
        p.setColor(0xff30291e);c.drawRect(0,0,512,334,p);
        for(OriginalInterface.Positioned n:bankNodes()){
            OriginalInterface w=n.widget;android.graphics.Bitmap bitmap=null;
            if(w.type==5)bitmap=w.cachedSprite(media.get(),false);
            else if(w.type==4&&fonts!=null)bitmap=fonts.draw(w,text(w.id,w.disabledText==null?"":w.disabledText),0xff000000|w.textColor);
            else if(w.type==3){p.setColor(0xff000000|w.textColor);p.setStyle(w.aBoolean227?android.graphics.Paint.Style.FILL:android.graphics.Paint.Style.STROKE);c.drawRect(n.x,n.y,n.x+w.width,n.y+w.height,p);p.setStyle(android.graphics.Paint.Style.FILL);}
            if(bitmap!=null){p.setColor(0xffffffff);c.drawBitmap(bitmap,n.x+(w.type==4&&w.aBoolean223?(w.width-bitmap.getWidth())/2f:0),n.y,p);}
            if(w.id==ServerUi.BANK_ITEMS&&w.type==2){
                int h=bankHeight(n),step=32+w.invSpritePadY;bankScroll=Math.max(0,Math.min(bankScroll,Math.max(0,w.height*step-h)));
                c.save();c.clipRect(n.x,n.y,n.x+w.width*(32+w.invSpritePadX),n.y+h);
                ServerUi.Stack[] items=snapshot.items(w.id);
                for(int j=0;j<w.width*w.height;j++){ServerUi.Stack item=j<items.length?items[j]:null;int x=n.x+j%w.width*(32+w.invSpritePadX),y=n.y+j/w.width*step-bankScroll;
                    if(j<20&&w.spritesX!=null&&w.spritesY!=null){x+=w.spritesX[j];y+=w.spritesY[j];}
                    if(y+32<n.y||y>=n.y+h)continue;
                    if(item==null){android.graphics.Bitmap empty=w.slotSprite(media.get(),j);if(empty!=null){p.setColor(0xffffffff);c.drawBitmap(empty,x,y,p);}continue;}
                    android.graphics.Bitmap icon=itemIcon==null?null:itemIcon.apply(item.id);if(icon!=null){p.setColor(0xffffffff);c.drawBitmap(icon,x,y,p);}
                    if(item.quantity!=1){p.setTextAlign(android.graphics.Paint.Align.LEFT);p.setTextSize(11);p.setColor(0xffffff00);c.drawText(Integer.toString(item.quantity),x,y+10,p);}
                }c.restore();new OriginalScrollbar().draw(c,media.get(),n.x+w.width*(32+w.invSpritePadX),n.y,h,Math.max(h,w.height*step),bankScroll);
            }
        }drawBankMenu(c,p);c.restore();
    }
    private int bankMenuSlot=-1,bankMenuWidget,bankMenuId;
    private void openBankMenu(int widget,int slot,ServerUi.Stack item){bankMenuWidget=widget;bankMenuSlot=slot;bankMenuId=item.id;}
    private MobileHud menuHud;
    void setMenuHud(MobileHud hud){menuHud=hud;}
    private String[] bankMenuLabels(){
        String verb=bankMenuWidget==ServerUi.SHOP_ITEMS?"Buy":bankMenuWidget==ServerUi.SHOP_PACK?"Sell":bankMenuWidget==ServerUi.BANK_ITEMS?"Withdraw":bankMenuWidget==ServerUi.TRADE_OFFER?"Remove":bankMenuWidget==ServerUi.TRADE_PACK?"Offer":"Deposit";
        String[] amounts=panel==ServerUi.SHOP?new String[]{"price","1","10","all","X"}:new String[]{"1","5","10","all","X"};
        String[] labels=new String[6];
        for(int i=0;i<5;i++)labels[i]=(panel==ServerUi.SHOP&&i==0?"Check price":verb+" "+amounts[i])+" @lre@"+itemName.apply(bankMenuId);
        labels[5]="Cancel";return labels;
    }
    private int bankMenuX(){return Math.max(0,Math.min(140,512-menuHud.menuWidth(bankMenuLabels())));}
    private void drawBankMenu(android.graphics.Canvas c,android.graphics.Paint p){
        if(bankMenuSlot<0||menuHud==null)return;
        menuHud.drawMenu(c,bankMenuX(),55,"Choose Option",bankMenuLabels());
    }
    private boolean bankMenuTap(int x,int y){
        if(bankMenuSlot<0)return false;
        int slot=bankMenuSlot;bankMenuSlot=-1;
        if(menuHud!=null&&x>=bankMenuX()&&x<bankMenuX()+menuHud.menuWidth(bankMenuLabels())&&y>=55+MobileHud.MENU_HEADER&&y<55+MobileHud.MENU_HEADER+5*MobileHud.MENU_ROW){
            int choice=(y-55-MobileHud.MENU_HEADER)/MobileHud.MENU_ROW;ServerUi.Stack[] items=snapshot.items(bankMenuWidget);
            if(ServerUi.available(panel,bankMenuWidget)&&slot>=0&&slot<items.length&&items[slot]!=null&&items[slot].id==bankMenuId)send.accept(PanelAction.item(new int[]{145,117,43,129,135}[choice],panel,bankMenuWidget,slot,bankMenuId));
        }return true;
    }
    private int bankDragSlot=-1,bankDragId;
    private int bankSlotAt(int x,int y){
        if(panel!=ServerUi.BANK||snapshot==null||dialog!=null||!viewportBank())return -1;
        x-=19;y-=4;
        for(OriginalInterface.Positioned n:bankNodes()){
            OriginalInterface w=n.widget;
            if(w.id==ServerUi.BANK_ITEMS&&w.type==2&&x>=n.x&&x<n.x+w.width*(32+w.invSpritePadX)&&y>=n.y&&y<n.y+bankHeight(n))
                return (y-n.y+bankScroll)/(32+w.invSpritePadY)*w.width+(x-n.x)/(32+w.invSpritePadX);
        }return -1;
    }
    android.graphics.Bitmap bankDragIcon(int x,int y){
        bankDragSlot=-1;if(bankMenuSlot>=0)return null;
        int slot=bankSlotAt(x,y);if(slot<0)return null;
        ServerUi.Stack[] items=snapshot.items(ServerUi.BANK_ITEMS);
        if(slot>=items.length||items[slot]==null||itemIcon==null)return null;
        android.graphics.Bitmap icon=itemIcon.apply(items[slot].id);
        if(icon!=null){bankDragSlot=slot;bankDragId=items[slot].id;}return icon;
    }
    void bankDrop(int x,int y){
        int from=bankDragSlot;bankDragSlot=-1;int to=bankSlotAt(x,y);
        if(from<0||to<0||from==to)return;
        ServerUi.Stack[] items=snapshot.items(ServerUi.BANK_ITEMS);
        if(from>=items.length||items[from]==null||items[from].id!=bankDragId)return;
        send.accept(PanelAction.rearrange(from,bankDragId,to,bankInsert&&to<items.length&&items[to]!=null));
    }
    boolean bankTap(int x,int y){
        if(panel!=ServerUi.BANK||snapshot==null||!viewportBank()||dialog!=null)return false;
        x-=19;y-=4;
        if(bankMenuTap(x,y))return true;
        for(OriginalInterface.Positioned n:bankNodes()){
            OriginalInterface w=n.widget;
            if(w.id==ServerUi.BANK_ITEMS&&w.type==2){
                int width=w.width*(32+w.invSpritePadX),h=bankHeight(n);
                if(y>=n.y&&y<n.y+h&&x>=n.x+width&&x<n.x+width+16){bankScroll=Math.max(0,Math.min(Math.max(0,w.height*(32+w.invSpritePadY)-h),bankScroll+(y<n.y+h/2?-64:64)));return true;}
                if(x>=n.x&&x<n.x+width&&y>=n.y&&y<n.y+h){int slot=(y-n.y+bankScroll)/(32+w.invSpritePadY)*w.width+(x-n.x)/(32+w.invSpritePadX);ServerUi.Stack[] items=snapshot.items(w.id);if(slot>=0&&slot<items.length&&items[slot]!=null)openBankMenu(w.id,slot,items[slot]);return true;}
            }
            if(w.atActionType!=0&&x>=n.x&&x<n.x+w.width&&y>=n.y&&y<n.y+w.height){
                String tip=w.tooltip==null?"":w.tooltip.toLowerCase(java.util.Locale.ROOT);
                if(tip.contains("close"))close.run();else if(tip.contains("note")||tip.contains("item"))send.accept(PanelAction.button(panel,tip.contains("note")?21010:21011));else if(tip.contains("insert")||tip.contains("swap"))bankInsert=tip.contains("insert");
            }
        }return true;
    }
    boolean bankDeposit(int slot){
        if(panel!=ServerUi.BANK||snapshot==null||dialog!=null||!viewportBank())return false;
        ServerUi.Stack[] items=snapshot.items(ServerUi.BANK_PACK);
        if(slot>=0&&slot<items.length&&items[slot]!=null)openBankMenu(ServerUi.BANK_PACK,slot,items[slot]);
        return true;
    }
    private void open(){
        if((panel==ServerUi.BANK||panel==ServerUi.SHOP||panel==ServerUi.TRADE||panel==ServerUi.TRADE_CONFIRM||panel==12140)&&OriginalInterface.interfaceCache!=null){
            bankContent=new android.widget.LinearLayout(activity);bankContent.setOrientation(1);
            android.widget.ScrollView scroll=new CacheScrollView();scroll.addView(bankContent);
            dialog=new AlertDialog.Builder(activity).setTitle(title()).setView(scroll).setNegativeButton("Close",(w,i)->close.run()).setOnCancelListener(w->close.run()).create();
            bankSignature="";bankRows();dialog.show();return;
        }
        adapter=new ArrayAdapter<>(activity,android.R.layout.simple_list_item_1,new ArrayList<>());
        dialog=new AlertDialog.Builder(activity).setTitle(title())
                .setSingleChoiceItems(adapter,-1,(window,index)->{
                    if(index<actions.size()&&actions.get(index)!=null)actions.get(index).run();
                }).setNegativeButton("Close",(window,which)->close.run())
                .setOnCancelListener(window->close.run()).create();
        rows();
        dialog.show();
    }

    private void dismiss(){
        if(dialog!=null)dialog.dismiss();
        dialog=null;
        adapter=null;
        bankContent=null;bankSignature="";bankMenuSlot=-1;bankDragSlot=-1;bankScroll=0;
        previous=new ArrayList<>();
    }

    private String title(){
        switch(panel){
            case ServerUi.BANK:return text(5383,"Bank");
            case ServerUi.PIN:return "Bank PIN";
            case ServerUi.PIN_SETTINGS:return "Bank PIN settings";
            case ServerUi.SHOP:return text(3901,"Shop");
            case ServerUi.TRADE:return "Trade offer";
            case ServerUi.TRADE_CONFIRM:return "Confirm trade";
            case ServerUi.EQUIPMENT_STATS:return "Equipment bonuses";
            case 1908:return "Wilderness warning";
            case 12140:return "Quest complete";
            case ServerUi.SMITHING:return "Smithing";
            case ServerUi.TREASURE_REWARD:return "Treasure trail reward";
            case 4465:return "Deposit box";
            default:return "";
        }
    }

    private void rows(){
        List<String> current=new ArrayList<>();
        actions.clear();
        switch(panel){
            case ServerUi.BANK:
                addButton(current,"Withdraw as items",21011);
                addButton(current,"Withdraw as notes",21010);
                items(current,"Inventory · deposit",ServerUi.BANK_PACK);
                items(current,"Bank · withdraw",ServerUi.BANK_ITEMS);
                break;
            case ServerUi.TREASURE_REWARD:
                items(current,"Recovered treasure",ServerUi.TREASURE_ITEMS);
                break;
            case ServerUi.SMITHING:
                for(int column=1119;column<=1123;column++)smithing(current,column);
                break;
            case 4465:
                items(current,"Inventory · deposit",ServerUi.DEPOSIT_PACK);break;
            case ServerUi.SHOP:
                items(current,"Stock · buy",ServerUi.SHOP_ITEMS);
                items(current,"Inventory · sell",ServerUi.SHOP_PACK);
                break;
            case ServerUi.PIN:
                add(current,text(15313,"Waiting for keypad…"),null);
                for(int i=0;i<ServerUi.PIN_LABELS.length;i++){
                    String digit=text(ServerUi.PIN_LABELS[i],"");
                    if(digit.length()==1&&Character.isDigit(digit.charAt(0)))addButton(current,digit,58025+i);
                }
                break;
            case ServerUi.PIN_SETTINGS:
                add(current,text(15105,"Bank PIN status"),null);
                addButton(current,text(15078,"Manage PIN"),58230);
                break;
            case ServerUi.TRADE:
                add(current,text(3417,"Trading"),null);
                add(current,text(3431,"Review both offers before accepting."),null);
                addButton(current,"Accept offer",13092);
                items(current,"Your offer",ServerUi.TRADE_OFFER);
                items(current,"Other player’s offer",ServerUi.TRADE_OTHER);
                items(current,"Inventory · offer",ServerUi.TRADE_PACK);
                break;
            case ServerUi.TRADE_CONFIRM:
                add(current,text(3535,"Review the final offer."),null);
                add(current,"You give",null);
                for(String line:text(3557,"Nothing").split("\\n|\\\\n"))add(current,line,null);
                add(current,"You receive",null);
                for(String line:text(3558,"Nothing").split("\\n|\\\\n"))add(current,line,null);
                addButton(current,"Confirm trade",13218);
                break;
            case ServerUi.EQUIPMENT_STATS:
                for(int i=1675;i<=1688;i++){
                    String bonus=text(i,"");
                    if(!bonus.isEmpty())add(current,bonus,null);
                }
                break;
            case 1908:
                add(current,text(6940,"Warning"),null);
                add(current,"Other players can attack you in the Wilderness.",null);
                add(current,"Close this warning to continue.",null);
                break;
            case 12140:
                add(current,text(12144,"Quest completed"),null);
                add(current,"Quest points: "+text(12147,"—"),null);
                for(int i=12150;i<=12155;i++){
                    String line=text(i,"");
                    if(!line.isEmpty())add(current,line,null);
                }
                break;
            default:break;
        }
        if(!current.equals(previous)){
            previous=current;
            adapter.setNotifyOnChange(false);
            adapter.clear();
            adapter.addAll(current);
            adapter.notifyDataSetChanged();
        }
    }

    private void bankRows(){
        boolean shop=panel==ServerUi.SHOP,trade=panel==ServerUi.TRADE,confirm=panel==ServerUi.TRADE_CONFIRM,reward=panel==12140;
        int[] widgets=(confirm||reward)?new int[0]:trade?new int[]{ServerUi.TRADE_OFFER,ServerUi.TRADE_OTHER,ServerUi.TRADE_PACK}:shop?new int[]{ServerUi.SHOP_ITEMS,ServerUi.SHOP_PACK}:new int[]{ServerUi.BANK_ITEMS,ServerUi.BANK_PACK};
        StringBuilder signature=new StringBuilder();
        if(reward)for(int id=12140;id<=12160;id++)signature.append(text(id,"")).append('|');
        if(confirm)signature.append(text(3535,"Review the final offer.")).append('|').append(text(3557,"Nothing")).append('|').append(text(3558,"Nothing"));
        if(trade)signature.append(text(3417,"Trading")).append('|').append(text(3431,""));
        for(int widget:widgets)for(ServerUi.Stack item:snapshot.items(widget))signature.append(item==null?"-":item.id+":"+item.quantity).append(';');
        if(signature.toString().equals(bankSignature))return;
        bankSignature=signature.toString();bankContent.removeAllViews();
        if(media!=null&&media.get()!=null){
            java.util.List<OriginalInterface.Positioned> nodes=OriginalInterface.layout(panel,snapshot.offsets,snapshot.verticalOffsets);
            android.graphics.Bitmap background=android.graphics.Bitmap.createBitmap(512,334,android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas=new android.graphics.Canvas(background);
            android.graphics.Paint paint=new android.graphics.Paint();
            boolean drawn=false;
            for(OriginalInterface.Positioned node:nodes){
                OriginalInterface w=node.widget;
                if(w.type==5&&w.atActionType==0){
                    android.graphics.Bitmap sprite=w.cachedSprite(media.get(),false);
                    if(sprite!=null){canvas.drawBitmap(sprite,node.x,node.y,paint);drawn=true;}
                }else if(w.type==3&&w.atActionType==0){
                    paint.setColor(0xff000000|w.textColor);
                    paint.setStyle(w.aBoolean227?android.graphics.Paint.Style.FILL:android.graphics.Paint.Style.STROKE);
                    canvas.drawRect(node.x,node.y,node.x+w.width,node.y+w.height,paint);
                    paint.setStyle(android.graphics.Paint.Style.FILL);drawn=true;
                }
            }
            if(drawn)bankContent.setBackground(new android.graphics.drawable.BitmapDrawable(activity.getResources(),background));
        }

        if(panel==ServerUi.BANK&&cachedBank())return;
        if(reward){
            java.util.List<OriginalInterface.Positioned> nodes=OriginalInterface.layout(panel,snapshot.offsets,snapshot.verticalOffsets);
            android.widget.FrameLayout page=new android.widget.FrameLayout(activity);
            float scale=Math.min(activity.getResources().getDisplayMetrics().density,(activity.getResources().getDisplayMetrics().widthPixels-48f)/512f);
            page.setMinimumHeight(Math.round(334*scale));
            page.setMinimumWidth(Math.round(512*scale));
            for(OriginalInterface.Positioned node:nodes){
                OriginalInterface w=node.widget;
                android.view.View view=null;
                if(w.type==4){
                    String label=text(w.id,w.disabledText==null?"":w.disabledText);
                    if(label.isEmpty())continue;
                    android.graphics.Bitmap glyphs=fonts==null?null:fonts.draw(w,label,0xff000000|w.textColor);
                    if(glyphs!=null){
                        android.widget.ImageView image=new android.widget.ImageView(activity);image.setImageBitmap(glyphs);image.setScaleType(w.aBoolean223?android.widget.ImageView.ScaleType.FIT_CENTER:android.widget.ImageView.ScaleType.FIT_START);image.setContentDescription(label);view=image;
                    }else view=cachedLabel(w.id,label);
                }else if(w.type==5&&media!=null&&media.get()!=null){
                    android.graphics.Bitmap sprite=w.cachedSprite(media.get(),false);
                    if(sprite!=null){android.widget.ImageView image=new android.widget.ImageView(activity);image.setImageBitmap(sprite);image.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);view=image;}
                }
                if(view!=null){
                    android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(Math.max(1,Math.round(w.width*scale)),Math.max(1,Math.round(Math.max(w.height,14)*scale)));
                    lp.leftMargin=Math.round(node.x*scale);lp.topMargin=Math.round(node.y*scale);page.addView(view,lp);
                    if(w.atActionType==1&&w.tooltip!=null&&w.tooltip.toLowerCase(java.util.Locale.ROOT).contains("close"))view.setOnClickListener(v->close.run());
                }
            }
            if(page.getChildCount()>0){bankContent.setBackground(null);bankContent.addView(page);}
            else for(int id:new int[]{12144,12147,12150,12151,12152,12153,12154,12155}){
                android.widget.TextView line=new android.widget.TextView(activity);line.setText(text(id,""));bankContent.addView(line);
            }
            return;
        }
        if(confirm){
            bankContent.addView(cachedLabel(3535,text(3535,"Review the final offer.")));
            android.widget.LinearLayout offers=new android.widget.LinearLayout(activity);
            offers.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            for(int id:new int[]{3557,3558}){
                android.view.View offer=cachedLabel(id,(id==3557?"You give":"You receive")+"\n\n"+text(id,"Nothing"));
                offer.setPadding(8,8,8,8);
                offers.addView(offer,new android.widget.LinearLayout.LayoutParams(0,-2,1));
            }
            bankContent.addView(offers);
            android.widget.Button accept=new android.widget.Button(activity);accept.setText("Confirm trade");
            accept.setOnClickListener(v->send.accept(PanelAction.button(panel,13218)));bankContent.addView(accept);
            return;
        }
        if(!trade&&!confirm&&!reward){int titleId=shop?3901:5383;bankContent.addView(cachedLabel(titleId,text(titleId,shop?"Shop":"Bank")));}
        if(trade){
            bankContent.addView(cachedLabel(3417,text(3417,"Trading")));bankContent.addView(cachedLabel(3431,text(3431,"")));
        }
        for(int widget:widgets){
            android.widget.TextView heading=new android.widget.TextView(activity);
            heading.setText(widget==ServerUi.TRADE_OFFER?"Your offer":widget==ServerUi.TRADE_OTHER?"Other player’s offer":widget==ServerUi.SHOP_ITEMS?"Stock":widget==ServerUi.BANK_ITEMS?"Bank":"Inventory");bankContent.addView(heading);
            OriginalInterface[] cache=OriginalInterface.interfaceCache;
            OriginalInterface def=widget<cache.length?cache[widget]:null;
            int columns=def!=null&&def.width>0?def.width:4;
            android.widget.GridLayout grid=new android.widget.GridLayout(activity);grid.setColumnCount(columns);
            ServerUi.Stack[] stock=snapshot.items(widget);
            int count=def!=null?Math.max(stock.length,def.width*def.height):stock.length;
            for(int i=0;i<count;i++){
                final int slot=i;final ServerUi.Stack item=i<stock.length?stock[i]:null;
                android.widget.FrameLayout cell=new android.widget.FrameLayout(activity);
                float density=activity.getResources().getDisplayMetrics().density;
                int size=Math.round(32*density);
                android.widget.GridLayout.LayoutParams position=new android.widget.GridLayout.LayoutParams(android.widget.GridLayout.spec(i/columns),android.widget.GridLayout.spec(i%columns));
                position.width=size;position.height=size;
                position.rightMargin=Math.round((def==null?0:def.invSpritePadX)*density);
                position.bottomMargin=Math.round((def==null?0:def.invSpritePadY)*density);
                grid.addView(cell,position);
                if(def!=null&&i<20&&def.spritesX!=null){cell.setTranslationX(def.spritesX[i]*density);cell.setTranslationY(def.spritesY[i]*density);}
                if(item==null&&def!=null&&media!=null){
                    android.graphics.Bitmap empty=def.slotSprite(media.get(),i);
                    if(empty!=null)cell.setBackground(new android.graphics.drawable.BitmapDrawable(activity.getResources(),empty));
                }
                if(widget==ServerUi.BANK_ITEMS){
                    cell.setOnDragListener((v,event)->{
                        if(!(event.getLocalState() instanceof BankDrag))return false;
                        if(event.getAction()==android.view.DragEvent.ACTION_DROP){
                            BankDrag drag=(BankDrag)event.getLocalState();
                            if(panel!=ServerUi.BANK||snapshot==null)return false;
                            ServerUi.Stack[] current=snapshot.items(ServerUi.BANK_ITEMS);
                            if(drag.slot>=0&&drag.slot<current.length&&current[drag.slot]!=null&&current[drag.slot].id==drag.id&&drag.slot!=slot)
                                send.accept(PanelAction.rearrange(drag.slot,drag.id,slot,bankInsert&&slot<current.length&&current[slot]!=null));
                        }
                        return true;
                    });
                    if(item!=null)cell.setOnLongClickListener(v->v.startDragAndDrop(android.content.ClipData.newPlainText("bank",""),new android.view.View.DragShadowBuilder(v),new BankDrag(slot,item.id),0));
                }
                if(item==null)continue;
                android.widget.ImageView image=new android.widget.ImageView(activity);
                if(itemIcon!=null)image.setImageBitmap(itemIcon.apply(item.id));
                cell.addView(image,new android.widget.FrameLayout.LayoutParams(-1,-1));
                if(item.quantity!=1){
                    android.widget.TextView amount=new android.widget.TextView(activity);amount.setTextColor(item.quantity<100000?0xffffff00:item.quantity<10000000?0xffffffff:0xff00ff80);amount.setTextSize(10);amount.setShadowLayer(1,1,1,0xff000000);
                    amount.setText(item.quantity<100000?Integer.toString(item.quantity):item.quantity<10000000?item.quantity/1000+"K":item.quantity/1000000+"M");
                    cell.addView(amount);
                }
                cell.setContentDescription(itemName.apply(item.id));if(widget!=ServerUi.TRADE_OTHER)cell.setOnClickListener(v->itemMenu(widget,slot,item));
            }
            bankContent.addView(grid);
        }
        if(trade){
            android.widget.Button accept=new android.widget.Button(activity);accept.setText("Accept offer");accept.setOnClickListener(v->send.accept(PanelAction.button(panel,13092)));bankContent.addView(accept);return;
        }
        if(shop)return;
        android.widget.Switch insert=new android.widget.Switch(activity);
        insert.setText("Insert mode");insert.setChecked(bankInsert);
        insert.setOnCheckedChangeListener((v,checked)->bankInsert=checked);bankContent.addView(insert);
        for(int i=0;i<2;i++){
            final int button=i==0?21011:21010;
            android.widget.Button mode=new android.widget.Button(activity);mode.setText(i==0?"Withdraw as items":"Withdraw as notes");
            if(media!=null&&media.get()!=null){
                int raw=(button/1000)*256+button%1000;
                OriginalInterface[] cache=OriginalInterface.interfaceCache;
                OriginalInterface w=raw<cache.length?cache[raw]:null;
                if(w!=null){
                    android.graphics.Bitmap sprite=w.cachedSprite(media.get(),false);
                    if(sprite!=null)mode.setBackground(new android.graphics.drawable.BitmapDrawable(activity.getResources(),sprite));
                }
            }
            mode.setOnClickListener(v->send.accept(PanelAction.button(panel,button)));bankContent.addView(mode);
        }
    }

    private boolean cachedBank(){
        if(media==null||media.get()==null)return false;
        java.util.List<OriginalInterface.Positioned> nodes=OriginalInterface.layout(panel,snapshot.offsets,snapshot.verticalOffsets);
        OriginalInterface.Positioned bank=null;
        for(OriginalInterface.Positioned node:nodes)if(node.widget.id==ServerUi.BANK_ITEMS&&node.widget.type==2)bank=node;
        if(bank==null||bank.widget.width<=0)return false;
        float scale=Math.min(activity.getResources().getDisplayMetrics().density,(activity.getResources().getDisplayMetrics().widthPixels-64f)/512f);
        android.widget.FrameLayout page=new android.widget.FrameLayout(activity);
        page.setMinimumWidth(Math.round(512*scale));page.setMinimumHeight(Math.round(334*scale));
        for(OriginalInterface.Positioned node:nodes){
            OriginalInterface w=node.widget;
            android.view.View view=null;
            if(w.type==5){
                android.graphics.Bitmap bitmap=w.cachedSprite(media.get(),false);
                if(bitmap!=null){android.widget.ImageView image=new android.widget.ImageView(activity);image.setImageBitmap(bitmap);image.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);view=image;}
            }else if(w.type==4){
                String label=text(w.id,w.disabledText==null?"":w.disabledText);
                if(!label.isEmpty()){android.graphics.Bitmap bitmap=fonts==null?null:fonts.draw(w,label,0xff000000|w.textColor);
                    if(bitmap!=null){android.widget.ImageView image=new android.widget.ImageView(activity);image.setImageBitmap(bitmap);image.setScaleType(w.aBoolean223?android.widget.ImageView.ScaleType.FIT_CENTER:android.widget.ImageView.ScaleType.FIT_START);view=image;}
                    else view=cachedLabel(w.id,label);
                }
            }else if(w.type==3){
                view=new android.view.View(activity);android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
                if(w.aBoolean227)bg.setColor(0xff000000|w.textColor);else bg.setStroke(1,0xff000000|w.textColor);view.setBackground(bg);
            }
            if(view==null)continue;
            android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(Math.max(1,Math.round(w.width*scale)),Math.max(1,Math.round(w.height*scale)));
            lp.leftMargin=Math.round(node.x*scale);lp.topMargin=Math.round(node.y*scale);page.addView(view,lp);
            if(w.atActionType==1||w.atActionType==4||w.atActionType==5){
                String tip=w.tooltip==null?"":w.tooltip.toLowerCase(java.util.Locale.ROOT);
                if(tip.contains("close"))view.setOnClickListener(v->close.run());
                else if(tip.contains("insert")||tip.contains("swap"))view.setOnClickListener(v->{bankInsert=tip.contains("insert");v.setAlpha(0.7f);});
                else if(tip.contains("note")||tip.contains("item"))view.setOnClickListener(v->send.accept(PanelAction.button(panel,tip.contains("note")?21010:21011)));
            }
        }
        OriginalInterface def=bank.widget;
        int height=Math.max(32,250-bank.y);
        for(OriginalInterface.Positioned node:nodes)if(node.widget.type==0&&node.widget.scrollMax>node.widget.height&&node.widget.children!=null){
            for(int child:node.widget.children)if(child==def.id)height=node.widget.height;
        }
        android.widget.ScrollView scroll=new android.widget.ScrollView(activity);
        android.widget.GridLayout grid=bankGrid(ServerUi.BANK_ITEMS,def,scale);
        scroll.addView(grid);
        android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(Math.round((def.width*(32+def.invSpritePadX)+16)*scale),Math.round(height*scale));
        lp.leftMargin=Math.round(bank.x*scale);lp.topMargin=Math.round(bank.y*scale);page.addView(scroll,lp);
        bankContent.setBackground(null);bankContent.addView(page);
        OriginalInterface[] cache=OriginalInterface.interfaceCache;
        OriginalInterface pack=ServerUi.BANK_PACK<cache.length?cache[ServerUi.BANK_PACK]:null;
        if(pack!=null&&pack.width>0){bankContent.addView(bankGrid(ServerUi.BANK_PACK,pack,scale));}
        android.widget.Switch insert=new android.widget.Switch(activity);insert.setText("Insert mode");insert.setChecked(bankInsert);insert.setOnCheckedChangeListener((v,checked)->bankInsert=checked);bankContent.addView(insert);
        for(int i=0;i<2;i++){final int button=i==0?21011:21010;android.widget.Button mode=new android.widget.Button(activity);mode.setText(i==0?"Withdraw as items":"Withdraw as notes");mode.setOnClickListener(v->send.accept(PanelAction.button(panel,button)));bankContent.addView(mode);}
        return true;
    }
    private android.widget.GridLayout bankGrid(int widget,OriginalInterface def,float scale){
        android.widget.GridLayout grid=new android.widget.GridLayout(activity);grid.setColumnCount(def.width);
        ServerUi.Stack[] stock=snapshot.items(widget);
        int count=Math.max(stock.length,def.width*def.height);
        for(int i=0;i<count;i++){
            final int slot=i;final ServerUi.Stack item=i<stock.length?stock[i]:null;
            android.widget.FrameLayout cell=new android.widget.FrameLayout(activity);
            android.widget.GridLayout.LayoutParams lp=new android.widget.GridLayout.LayoutParams(android.widget.GridLayout.spec(i/def.width),android.widget.GridLayout.spec(i%def.width));
            lp.width=lp.height=Math.max(1,Math.round(32*scale));lp.rightMargin=Math.round(def.invSpritePadX*scale);lp.bottomMargin=Math.round(def.invSpritePadY*scale);grid.addView(cell,lp);
            if(widget==ServerUi.BANK_ITEMS){
                cell.setOnDragListener((v,event)->{
                    if(!(event.getLocalState() instanceof BankDrag))return false;
                    if(event.getAction()==android.view.DragEvent.ACTION_DROP){
                        BankDrag drag=(BankDrag)event.getLocalState();if(panel!=ServerUi.BANK||snapshot==null)return false;
                        ServerUi.Stack[] current=snapshot.items(widget);
                        if(drag.slot>=0&&drag.slot<current.length&&current[drag.slot]!=null&&current[drag.slot].id==drag.id&&drag.slot!=slot)send.accept(PanelAction.rearrange(drag.slot,drag.id,slot,bankInsert&&slot<current.length&&current[slot]!=null));
                    }return true;
                });
                if(item!=null)cell.setOnLongClickListener(v->v.startDragAndDrop(android.content.ClipData.newPlainText("bank",""),new android.view.View.DragShadowBuilder(v),new BankDrag(slot,item.id),0));
            }
            if(item==null)continue;
            android.widget.ImageView image=new android.widget.ImageView(activity);if(itemIcon!=null)image.setImageBitmap(itemIcon.apply(item.id));cell.addView(image,new android.widget.FrameLayout.LayoutParams(-1,-1));
            if(item.quantity!=1){android.widget.TextView amount=new android.widget.TextView(activity);amount.setTextColor(item.quantity<100000?0xffffff00:item.quantity<10000000?0xffffffff:0xff00ff80);amount.setTextSize(10);amount.setShadowLayer(1,1,1,0xff000000);amount.setText(item.quantity<100000?Integer.toString(item.quantity):item.quantity<10000000?item.quantity/1000+"K":item.quantity/1000000+"M");cell.addView(amount);}
            cell.setContentDescription(itemName.apply(item.id));cell.setOnClickListener(v->itemMenu(widget,slot,item));
        }return grid;
    }

    private void smithing(List<String> rows,int column){
        ServerUi.Stack[] products=snapshot.items(column);
        for(int slot=0;slot<products.length;slot++){
            ServerUi.Stack item=products[slot];
            if(item==null)continue;
            int row=slot;
            add(rows,itemName.apply(item.id),()->new AlertDialog.Builder(activity).setTitle(itemName.apply(item.id))
                    .setItems(new String[]{"Make 1","Make 5","Make 10"},(dialog,choice)->
                       send.accept(PanelAction.item(new int[]{145,117,43}[choice],ServerUi.SMITHING,column,row,item.id)))
                    .setNegativeButton("Cancel",null).show());
        }
    }

    private void items(List<String> rows,String heading,int widget){
        add(rows,heading,null);
        ServerUi.Stack[] stock=snapshot.items(widget);
        boolean empty=true;
        for(int i=0;i<stock.length;i++){
            ServerUi.Stack item=stock[i];
            if(item==null || (item.quantity==0&&widget!=ServerUi.SHOP_ITEMS))continue;
            empty=false;
            final int slot=i;
            add(rows,itemName.apply(item.id)+" × "+item.quantity,
                    (widget==ServerUi.TRADE_OTHER||widget==ServerUi.TREASURE_ITEMS)?null:()->itemMenu(widget,slot,item));
        }
        if(empty)add(rows,"Empty",null);
    }

    private void itemMenu(int widget,int slot,ServerUi.Stack item){
        int[] opcodes={145,117,43,129,135};
        String operation=widget==ServerUi.BANK_ITEMS?"Withdraw":
                widget==ServerUi.SHOP_ITEMS?"Buy":widget==ServerUi.SHOP_PACK?"Sell":
                widget==ServerUi.TRADE_OFFER?"Remove":widget==ServerUi.TRADE_PACK?"Offer":"Deposit";
        String[] choices={operation+" 1",operation+" 5",operation+" 10",operation+" all",operation+" X"};
        if(widget==ServerUi.SHOP_ITEMS||widget==ServerUi.SHOP_PACK){
            choices[0]="Check price";
            choices[1]=operation+" 1";
        }
        final int openedPanel=panel;
        new AlertDialog.Builder(activity).setTitle(itemName.apply(item.id))
                .setItems(choices,(window,index)->{
                    if(panel!=openedPanel||snapshot==null||!ServerUi.available(panel,widget))return;
                    ServerUi.Stack[] current=snapshot.items(widget);
                    if(slot<0||slot>=current.length||current[slot]==null||current[slot].id!=item.id)return;
                    send.accept(PanelAction.item(opcodes[index],openedPanel,widget,slot,item.id));
                })
                .setNegativeButton("Cancel",null).show();
    }

    private java.util.function.IntConsumer amountEntry;
    void setAmountEntry(java.util.function.IntConsumer entry){amountEntry=entry;}
    boolean submitAmount(int id,int number){if(panel!=id||number<=0)return false;send.accept(PanelAction.amount(id,number));return true;}
    private void promptAmount(int id){
        if(dialog==null&&amountEntry!=null){amountEntry.accept(id);return;}
        EditText amount=new EditText(activity);
        amount.setInputType(InputType.TYPE_CLASS_NUMBER);
        amount.setSingleLine();
        AlertDialog prompt=new AlertDialog.Builder(activity).setTitle("Enter amount").setView(amount)
                .setNegativeButton("Cancel",null).setPositiveButton("Confirm",null).create();
        prompt.setOnShowListener(ignored->prompt.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button->{
            try{
                int number=Integer.parseInt(amount.getText().toString());
                if(number<=0)throw new NumberFormatException();
                if(panel!=id){prompt.dismiss();return;}
                send.accept(PanelAction.amount(id,number));
                prompt.dismiss();
            }catch(NumberFormatException invalid){
                amount.setError("Enter a positive whole number");
            }
        }));
        prompt.show();
    }

    private void addButton(List<String> rows,String label,int button){
        add(rows,label,()->send.accept(PanelAction.button(panel,button)));
    }

    private void add(List<String> rows,String label,Runnable action){
        rows.add(label);actions.add(action);
    }

    private String text(int component,String fallback){
        String value=labels.get(component);
        return value==null||value.isEmpty()?fallback:value;
    }
}
