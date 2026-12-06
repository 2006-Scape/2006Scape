package org.scapegod.mobile;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
final class OriginalScrollbar {
    private Bitmap up,down;
    private StreamLoader loaded;
    private final Paint paint=new Paint();
    void draw(Canvas c,StreamLoader media,int x,int y,int height,int maximum,int position){
        if(height<=32||maximum<=height)return;
        if(media!=loaded){loaded=media;up=OriginalInterface.decodeSprite(media,"scrollbar,0");down=OriginalInterface.decodeSprite(media,"scrollbar,1");}
        if(up!=null)c.drawBitmap(up,x,y,null);
        if(down!=null)c.drawBitmap(down,x,y+height-16,null);
        rect(c,x,y+16,16,height-32,0xff23201b);
        int thumb=Math.min(height-32,Math.max(8,(height-32)*height/maximum));
        int track=height-32-thumb;
        int offset=Math.max(0,Math.min(track,track*position/(maximum-height)));
        int top=y+16+offset;
        rect(c,x,top,16,thumb,0xff4d4233);
        rect(c,x,top,2,thumb,0xff766654);
        rect(c,x,top,16,2,0xff766654);
        rect(c,x+15,top,1,thumb,0xff332d25);
        rect(c,x+14,top+1,1,thumb-1,0xff332d25);
        rect(c,x,top+thumb-1,16,1,0xff332d25);
        rect(c,x+1,top+thumb-2,15,1,0xff332d25);
    }
    private void rect(Canvas c,int x,int y,int w,int h,int color){paint.setColor(color);c.drawRect(x,y,x+w,y+h,paint);}
}
