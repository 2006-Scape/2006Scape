package org.scapegod.mobile;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.MotionEvent;
public class MainActivity extends Activity {
 private final int[] rgb=new int[765*503];
 private GameSurface view;
 private int x=382,y=320,button=0;
 public void onCreate(Bundle b){super.onCreate(b);view=new GameSurface(this);setContentView(view);
 view.setInput(new GameSurface.Input(){public void pointer(int a,int px,int py,int btn){if(a==MotionEvent.ACTION_DOWN){x=px;y=py;button=btn;render();}}public void zoom(float f){}});
 render();}
 private void render(){
 DrawingArea.initDrawingArea(503,765,rgb);
 DrawingArea.fillArea(503,0,0x242019,765,0);
 DrawingArea.fillArea(180,180,0x403629,685,40);
 DrawingArea.fillPixels(180,180,0xc3a56a,40,685);
 DrawingArea.fillArea(0x997744,210,625,100,128,70);
 DrawingArea.fillArea(12,y-6,0xffd060,12,x-6);
 Bitmap b=Bitmap.createBitmap(765,503,Bitmap.Config.ARGB_8888);
 for(int i=0;i<rgb.length;i++)rgb[i]|=0xff000000;
 b.setPixels(rgb,0,765,0,0,765,503);
 Canvas c=new Canvas(b);Paint p=new Paint(3);p.setColor(0xffe8cf91);p.setTextSize(26);c.drawText("Scapegod - original DrawingArea test",30,65,p);p.setTextSize(18);c.drawText("Original pixel primitives active; game engine not connected.",30,105,p);c.drawText("Tap to move marker. Button: "+button+" at "+x+", "+y,30,410,p);
 b.getPixels(rgb,0,765,0,0,765,503);view.submitFrame(rgb);b.recycle();
 }
}
