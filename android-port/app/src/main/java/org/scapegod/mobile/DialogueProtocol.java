package org.scapegod.mobile;

final class DialogueProtocol {
    static int[] textFields(int id) {
        switch(id) {
            case 356:return fields(357,1);
            case 359:return fields(360,2);
            case 363:return fields(364,3);
            case 368:return fields(369,4);
            case 374:return fields(375,5);
            case 968:return fields(970,2);
            case 973:return fields(975,3);
            case 979:return fields(981,4);
            case 986:return fields(988,5);
            case 2459:return fields(2461,2);
            case 2469:return fields(2471,3);
            case 2480:return fields(2482,4);
            case 2492:return fields(2494,5);
            case 4882:return fields(4884,2);
            case 4887:return fields(4889,3);
            case 4893:return fields(4895,4);
            case 4900:return fields(4902,5);
            case 6179:return fields(6180,5);
            default:return new int[0];
        }
    }

    private static int[] fields(int first,int count) {
        int[] fields=new int[count];
        for(int i=0;i<count;i++)fields[i]=first+i;
        return fields;
    }

    static boolean isDialogue(int id) {return textFields(id).length>0;}
    static boolean blocksWorld(int id) {return id!=-1&&id!=6179;}
    static boolean hasOptions(int id) {return id==2459||id==2469||id==2480||id==2492;}
    static boolean option(int id,int component) {
        if(!hasOptions(id))return false;
        for(int candidate:textFields(id))if(candidate==component)return true;
        return false;
    }
}
