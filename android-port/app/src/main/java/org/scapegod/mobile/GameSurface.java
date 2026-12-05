package org.scapegod.mobile;
import android.content.Context;
import android.graphics.*;
import android.view.*;
public final class GameSurface extends View {
 public interface Input { void pointer(int action,int x,int y,int button); void zoom(float factor); default void rotate(int direction) {} }
 private final Bitmap frame=Bitmap.createBitmap(765,503,Bitmap.Config.ARGB_8888);
 private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG); private final RectF dst=new RectF();
 private final int[] pixels=new int[765*503]; private Input input;
 private boolean fullscreenWorld; public void setFullscreenWorld(boolean value){fullscreenWorld=value;invalidate();} private boolean multiTouch; private float startX,startY; private final ScaleGestureDetector scale; private final GestureDetector gestures;
 public GameSurface(Context c){super(c);setFocusableInTouchMode(true);
 scale=new ScaleGestureDetector(c,new ScaleGestureDetector.SimpleOnScaleGestureListener(){public boolean onScale(ScaleGestureDetector d){if(input!=null)input.zoom(d.getScaleFactor());return true;}});
 gestures=new GestureDetector(c,new GestureDetector.SimpleOnGestureListener(){public boolean onDown(MotionEvent e){startX=e.getX();startY=e.getY();return true;} public boolean onFling(MotionEvent a,MotionEvent b,float vx,float vy){if(!multiTouch&&input!=null&&a!=null&&dst.contains(startX,startY)&&(startX-dst.left)/dst.width()<0.69f&&(startY-dst.top)/dst.height()<0.72f&&Math.abs(b.getX()-startX)>getWidth()*0.08f&&Math.abs(vx)>Math.abs(vy)*1.5f){input.rotate(vx>0?1:-1);return true;}return false;}public boolean onSingleTapUp(MotionEvent e){send(e,1);return true;}public void onLongPress(MotionEvent e){send(e,2);}});
 }
 public void setInput(Input i){input=i;}
 public void submitFrame(int[] rgb){if(rgb.length!=pixels.length)throw new IllegalArgumentException("765x503 frame required");synchronized(frame){for(int i=0;i<rgb.length;i++)pixels[i]=rgb[i]|0xff000000;frame.setPixels(pixels,0,765,0,0,765,503);}postInvalidateOnAnimation();}
 protected void onDraw(Canvas c){super.onDraw(c);float s=Math.min(getWidth()/765f,getHeight()/503f);float x=(getWidth()-765*s)/2,y=(getHeight()-503*s)/2;if(fullscreenWorld)dst.set(0,0,getWidth(),getHeight());else dst.set(x,y,x+765*s,y+503*s);c.drawColor(Color.BLACK);synchronized(frame){c.drawBitmap(frame,null,dst,paint);}}
 private void send(MotionEvent e,int button){if(input==null||!dst.contains(e.getX(),e.getY()))return;int x=(int)((e.getX()-dst.left)*765/dst.width()),y=(int)((e.getY()-dst.top)*503/dst.height());input.pointer(MotionEvent.ACTION_DOWN,x,y,button);input.pointer(MotionEvent.ACTION_UP,x,y,button);}
 public boolean onTouchEvent(MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN)multiTouch=false;if(e.getPointerCount()>1&&!multiTouch){multiTouch=true;MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);gestures.onTouchEvent(cancel);cancel.recycle();}scale.onTouchEvent(e);if(!multiTouch)gestures.onTouchEvent(e);return true;}
}
