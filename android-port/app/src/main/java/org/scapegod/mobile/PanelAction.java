package org.scapegod.mobile;

final class PanelAction {
    final int opcode,panel,widget,slot,item,value,x,y;
    private PanelAction(int opcode,int panel,int widget,int slot,int item,int value,int x,int y){
        this.opcode=opcode;this.panel=panel;this.widget=widget;this.slot=slot;
        this.item=item;this.value=value;this.x=x;this.y=y;
    }
    static PanelAction item(int opcode,int panel,int widget,int slot,int id){
        return new PanelAction(opcode,panel,widget,slot,id,0,0,0);
    }
    static PanelAction inventorySwap(int slot,int item,int destination){
        return new PanelAction(214,-1,3214,slot,item,destination,0,0);
    }
    static PanelAction rearrange(int slot,int item,int destination,boolean insert){
        return new PanelAction(214,ServerUi.BANK,ServerUi.BANK_ITEMS,slot,item,destination,insert?1:0,0);
    }
    static PanelAction button(int panel,int id){
        return new PanelAction(185,panel,0,0,0,id,0,0);
    }
    static PanelAction amount(int panel,int value){
        return new PanelAction(208,panel,0,0,0,value,0,0);
    }
    static PanelAction tab(int index){
        return new PanelAction(120,-1,0,0,0,index,0,0);
    }
    static PanelAction castOnItem(int slot,int item,int spell){
        return new PanelAction(237,-1,3214,slot,item,spell,0,0);
    }
    static PanelAction useOnItem(int sourceSlot,int sourceId,int targetSlot,int targetId){
        return new PanelAction(53,-1,3214,sourceSlot,sourceId,targetSlot,targetId,0);
    }
    static PanelAction useOnObject(int sourceSlot,int sourceId,int targetId,int x,int y){
        return new PanelAction(192,-1,3214,sourceSlot,sourceId,targetId,x,y);
    }

    boolean allowed(int current,boolean amountPending,ServerUi state){
        if(opcode==120)return value>=0&&value<14;
        if(panel!=current)return false;
        if(opcode==214)return slot!=value&&state.contains(widget,slot,item)&&state.validSlot(widget,value);
        if(opcode==208)return amountPending&&value>0;
        if(opcode==185)return value>=0&&value/1000<=255&&value%1000<=255;
        if(opcode==237)return value>=0&&value<=65535&&state.contains(widget,slot,item);
        if(opcode==53||opcode==192)
            return state.contains(widget,slot,item)&&(opcode!=53||state.contains(widget,value,x));
        return ServerUi.available(panel,widget)&&state.contains(widget,slot,item);
    }

    byte[] encode(int key){
        int length=opcode==120?2:opcode==185?3:opcode==208?5:opcode==192||opcode==53?13:opcode==237?9:opcode==214?8:7;
        Stream out=new Stream(new byte[length]);
        out.writeWordBigEndian(opcode+key);
        switch(opcode){
            case 120:out.writeWordBigEndian(value);break;
            case 185:out.writeWordBigEndian(value/1000);out.writeWordBigEndian(value%1000);break;
            case 208:out.writeDWord(value);break;
            case 145:out.method432(widget);out.method432(slot);out.method432(item);break;
            case 117:out.method433(widget);out.method433(item);out.method431(slot);break;
            case 43:out.method431(widget);out.method432(item);out.method432(slot);break;
            case 129:out.method432(slot);out.writeWord(widget);out.method432(item);break;
            case 135:out.method431(slot);out.method432(widget);out.method431(item);break;
            case 214:out.method433(widget);out.method424(x);out.method433(slot);out.method431(value);break;
            case 237:out.writeWord(slot);out.method432(item);out.writeWord(widget);out.method432(value);break;
            case 53:
                out.writeWord(value);out.method432(slot);out.method433(x);
                out.writeWord(3214);out.method431(item);out.writeWord(3214);break;
            case 192:
                out.writeWord(3214);out.method431(value);out.method433(y);
                out.method431(slot);out.method433(x);out.writeWord(item);break;
            default:throw new IllegalArgumentException("Unsupported interface opcode");
        }
        return out.buffer;
    }
}
