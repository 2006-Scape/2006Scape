package org.scapegod.mobile;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
public class MainActivity extends Activity {
 private final int[] rgb=new int[765*503];
 private GameSurface view; private TitleAssets assets;
 private String status="Loading original game cache...";
 public void onCreate(Bundle b){super.onCreate(b);view=new GameSurface(this);setContentView(view);render();
 new Thread(()->{try{CacheProbe.inspect(this);TitleAssets a=TitleAssets.load(this);runOnUiThread(()->{assets=a;status="Original artwork loaded - login not connected";render();});}catch(Exception e){runOnUiThread(()->{status="Asset error: "+e.toString();render();});}}).start();}
 private void render(){
 Bitmap b=Bitmap.createBitmap(765,503,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(Color.BLACK);Paint p=new Paint(3);
 if(assets!=null){Bitmap bg=assets.background;int w=bg.getWidth(),h=bg.getHeight();float scale=503f/h;float dw=w*scale;
 c.drawBitmap(bg,null,new RectF(0,0,dw,503),p);c.save();c.translate(765,0);c.scale(-1,1);c.drawBitmap(bg,null,new RectF(0,0,dw,503),p);c.restore();
 c.drawBitmap(assets.box,(765-assets.box.getWidth())/2f,180,p);
 c.drawBitmap(assets.button,(765-assets.button.getWidth())/2f,290,p);
 p.setColor(0xffffd700);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(24);c.drawText("Welcome to Scapegod",382,225,p);p.setTextSize(15);c.drawText("Login preview",382,315,p);
 }
 p.setTextAlign(Paint.Align.CENTER);p.setColor(0xffe8cf91);p.setTextSize(15);c.drawText(status,382,480,p);
 b.getPixels(rgb,0,765,0,0,765,503);view.submitFrame(rgb);b.recycle();
 }
}
