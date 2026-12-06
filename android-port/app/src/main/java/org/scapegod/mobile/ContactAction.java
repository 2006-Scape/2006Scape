package org.scapegod.mobile;

final class ContactAction {
    final int opcode;
    final long name;
    final String contents;
    ContactAction(int opcode,long name,String contents){
        this.opcode=opcode;this.name=name;this.contents=contents;
    }
    static long encodeName(String name){
        long encoded=0;
        for(char c:name.toLowerCase(java.util.Locale.ROOT).toCharArray()){
            encoded*=37;
            if(c>='a'&&c<='z')encoded+=c-'a'+1;
            if(c>='0'&&c<='9')encoded+=c-'0'+27;
        }
        while(encoded!=0&&encoded%37==0)encoded/=37;
        return encoded;
    }
    static String decodeName(long name){
        StringBuilder result=new StringBuilder();
        while(name>0){
            result.append(" abcdefghijklmnopqrstuvwxyz0123456789".charAt((int)(name%37)));
            name/=37;
        }
        return result.reverse().toString();
    }
    static ContactAction chatModes(int publicMode,int privateMode,int tradeMode){
        return new ContactAction(95,(publicMode<<16)|(privateMode<<8)|tradeMode,"");
    }
    byte[] encode(int key){
        if(opcode==95)return new byte[]{(byte)(95+key),(byte)(name>>>16),(byte)(name>>>8),(byte)name};
        Stream out=new Stream(new byte[100]);
        out.writeWordBigEndian(opcode+key);
        if(opcode==126)out.writeWordBigEndian(0);
        out.writeDWord((int)(name>>>32));
        out.writeDWord((int)name);
        if(opcode==126){
            TextInput.method526(contents,out);
            out.buffer[1]=(byte)(out.currentOffset-2);
        }
        return java.util.Arrays.copyOf(out.buffer,out.currentOffset);
    }
}
