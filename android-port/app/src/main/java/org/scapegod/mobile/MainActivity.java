package org.scapegod.mobile;
import android.app.Activity;import android.os.Bundle;import android.graphics.*;import android.widget.Toast;
public class MainActivity extends Activity {
 public void onCreate(Bundle b){super.onCreate(b);GameSurface view=new GameSurface(this);setContentView(view);Bitmap demo=Bitmap.createBitmap(765,503,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(demo);c.drawColor(0xff242019);Paint p=new Paint(3);p.setColor(0xffe8cf91);p.setTextSize(28);c.drawText("Scapegod Android - rendering bridge test",30,90,p);p.setTextSize(18);c.drawText("Engine not connected. Tap or long press to test input.",30,130,p);int[] rgb=new int[765*503];demo.getPixels(rgb,0,765,0,0,765,503);view.submitFrame(rgb);demo.recycle();view.setInput(new GameSurface.Input(){public void pointer(int a,int x,int y,int button){if(a==1)Toast.makeText(MainActivity.this,"Input "+x+", "+y+" button "+button,Toast.LENGTH_SHORT).show();}public void zoom(float f){}});}
}
