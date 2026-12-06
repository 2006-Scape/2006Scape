package org.scapegod.mobile;

/** Outgoing world interactions in the desktop client's wire format. */
final class WorldAction {
    static final int[] NPC_OPTIONS = {155,17,21,0,0};
    static final int[] OBJECT_OPTIONS = {132,252,70,234,228};
    static final int BUTTON = 185;
    final int opcode, id, x, y, plane, spell;

    WorldAction(int opcode,int id,int x,int y,int plane,int spell) {
        this.opcode=opcode;this.id=id;this.x=x;this.y=y;this.plane=plane;this.spell=spell;
    }

    static WorldAction widgetButton(int widgetId){return button((widgetId>>>8)*1000+(widgetId&255));}
    static WorldAction button(int actionId) {
        return new WorldAction(BUTTON,actionId,0,0,-1,0);
    }

    byte[] encode(int key) {
        int size=opcode==181||opcode==35?9:opcode==130?1:(opcode==131||opcode==249)?5:opcode==132||opcode==252||opcode==70||opcode==234||opcode==228||opcode==236?7:3;
        Stream stream=new Stream(new byte[size]);
        stream.writeWordBigEndian(opcode+key);
        switch(opcode) {
            case 130:break;
            case BUTTON:
                stream.writeWordBigEndian(id/1000);stream.writeWordBigEndian(id%1000);break;
            case 39:stream.method431(id);break;
            case 73:
            case 139:
            case 155:
                stream.method431(id);break;
            case 17:
                stream.method433(id);break;
            case 21:
            case 128:
                stream.writeWord(id);break;
            case 72:
                stream.method432(id);break;
            case 249:
                stream.method432(id);stream.method431(spell);break;
            case 131:
                stream.method433(id);stream.method432(spell);break;
            case 132:
                stream.method433(x);stream.writeWord(id);stream.method432(y);break;
            case 252:
                stream.method433(id);stream.method431(y);stream.method432(x);break;
            case 70:
                stream.method431(x);stream.writeWord(y);stream.method433(id);break;
            case 234:
                stream.method433(x);stream.method432(id);stream.method433(y);break;
            case 228:
                stream.method432(id);stream.method432(y);stream.writeWord(x);break;
            case 181:stream.method431(y);stream.writeWord(id);stream.method431(x);stream.method432(spell);break;
            case 35:stream.method431(x);stream.method432(spell);stream.method432(y);stream.method431(id);break;
            case 236:
                stream.method431(y);stream.writeWord(id);stream.method431(x);break;
            default:
                throw new IllegalArgumentException("Unsupported world action");
        }
        return stream.buffer;
    }
}
