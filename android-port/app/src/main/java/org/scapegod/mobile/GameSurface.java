package org.scapegod.mobile;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

public final class GameSurface extends View {
    public interface Input {
        void pointer(int action, int x, int y, int button);
        void zoom(float factor);
        default void drag(float dx,float dy) {}
        default Bitmap worldDragIcon(int x,int y){return null;}
        default void worldDrop(int x,int y){}
        default Bitmap sidebarDragIcon(int x,int y){return null;}
        default void sidebarDrop(int x,int y,int toX,int toY) {}
        default boolean scrollSidebar(float x,float y,float dy){return false;}
        void rotate(int direction);
        void viewportChanged();
    }

    static final int WORLD_WIDTH = 535;
    static final int WORLD_HEIGHT = 365;
    private static final Rect SIDEBAR = new Rect(545, 0, 765, 365);
    private static final Rect CLOSED_FOOTER = new Rect(0, 455, 765, 503);
    private static final Rect FOOTER = new Rect(0, 365, 765, 503);
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF screen = new RectF();
    private final RectF viewport = new RectF();
    private final RectF worldBitmap = new RectF();
    private final RectF sidebar = new RectF();
    private final RectF footer = new RectF();
    private final ScaleGestureDetector scale;
    private final GestureDetector gestures;
    private Bitmap frame, scene;
    private Input input;
    private boolean fullscreenWorld, overhead, multiTouch, chatCollapsed;
    private float startX, startY;
    private boolean sidebarDragged,worldDragged;
    private Bitmap dragIcon;
    private float dragX,dragY;

    public GameSurface(Context context) {
        super(context);
        setFocusableInTouchMode(true);
        scale = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector detector) {
                if (input != null) input.zoom(detector.getScaleFactor());
                return true;
            }
        });
        gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent event) {
                startX = event.getX();
                startY = event.getY();
                return true;
            }

            @Override public boolean onScroll(MotionEvent first,MotionEvent last,float dx,float dy) {
                if(!multiTouch&&fullscreenWorld&&input!=null&&sidebar.contains(startX,startY)){
                    float x=SIDEBAR.left+(startX-sidebar.left)*SIDEBAR.width()/sidebar.width();
                    float y=SIDEBAR.top+(startY-sidebar.top)*SIDEBAR.height()/sidebar.height();
                    if(!sidebarDragged)dragIcon=input.sidebarDragIcon((int)x,(int)y);
                    sidebarDragged=true;
                    dragX=last.getX();dragY=last.getY();invalidate();
                    return input.scrollSidebar(x,y,dy*SIDEBAR.height()/sidebar.height());
                }
                if(!multiTouch&&fullscreenWorld&&input!=null&&footer.contains(startX,startY)){
                    float x=(startX-footer.left)*FOOTER.width()/footer.width();
                    float y=footerSource().top+(startY-footer.top)*footerSource().height()/footer.height();
                    return input.scrollSidebar(x,y,dy*footerSource().height()/footer.height());
                }
                if(!multiTouch&&fullscreenWorld&&input!=null&&viewport.contains(startX,startY)){
                    if(!worldDragged){dragIcon=input.worldDragIcon((int)((startX-viewport.left)*WORLD_WIDTH/viewport.width()),(int)((startY-viewport.top)*WORLD_HEIGHT/viewport.height()));worldDragged=true;}
                    if(dragIcon!=null){dragX=last.getX();dragY=last.getY();invalidate();return true;}
                    input.drag(dx/viewport.width(),dy/viewport.height());
                    return true;
                }
                return false;
            }

            @Override public boolean onSingleTapUp(MotionEvent event) {
                send(event, 1);
                return true;
            }

            @Override public void onLongPress(MotionEvent event) {
                send(event, 2);
            }
        });
    }

    public void setInput(Input input) {
        this.input = input;
    }

    void submitFrame(Bitmap frame, boolean world, Bitmap scene, boolean overhead) {
        this.frame = frame;
        this.fullscreenWorld = world;
        this.scene = scene;
        this.overhead = overhead;
        invalidate();
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        layout(width,height);
    }

    void collapseChat(boolean collapsed) {
        if(chatCollapsed==collapsed)return;
        chatCollapsed=collapsed;
        layout(getWidth(),getHeight());
        invalidate();
    }

    private Rect footerSource(){return chatCollapsed?CLOSED_FOOTER:FOOTER;}

    private void layout(int width,int height) {
        if (width == 0 || height == 0) return;
        float loginScale = Math.min(width / 765f, height / 503f);
        float loginX = (width - 765 * loginScale) / 2;
        float loginY = (height - 503 * loginScale) / 2;
        screen.set(loginX, loginY, width - loginX, height - loginY);

        float hudScale = Math.min(width / 765f, height / 503f);
        float footerWidth = FOOTER.width() * hudScale;
        float footerHeight = footerSource().height() * hudScale;
        float footerX = (width - footerWidth) / 2;
        footer.set(footerX, height - footerHeight, footerX + footerWidth, height);
        float sideWidth = SIDEBAR.width() * hudScale;
        sidebar.set(width - sideWidth, 0, width, SIDEBAR.height() * hudScale);
        viewport.set(0, 0, sidebar.left, footer.top);
        if (input != null) input.viewportChanged();
    }

    private float renderScale=1;

    void setRenderScale(float scale){
        renderScale=scale;
        if(input!=null)input.viewportChanged();
    }

    int sceneWidth() {
        // Keep CPU rasterization at a bounded resolution while following the device aspect ratio.
        float factor = Math.min(1f, Math.min(960f / viewport.width(), 350f / viewport.height()));
        return Math.max(1, Math.round(viewport.width() * factor * renderScale));
    }

    int sceneHeight() {
        float factor = Math.min(1f, Math.min(960f / viewport.width(), 350f / viewport.height()));
        return Math.max(1, Math.round(viewport.height() * factor * renderScale));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(fullscreenWorld ? 0xff242019 : Color.BLACK);
        if (frame == null) return;
        if (!fullscreenWorld) {
            canvas.drawBitmap(frame, null, screen, paint);
            return;
        }
        worldBitmap.setEmpty();
        if (scene != null) {
            float factor = Math.min(viewport.width() / scene.getWidth(), viewport.height() / scene.getHeight());
            float halfWidth = scene.getWidth() * factor / 2;
            float halfHeight = scene.getHeight() * factor / 2;
            worldBitmap.set(viewport.centerX() - halfWidth, viewport.centerY() - halfHeight,
                    viewport.centerX() + halfWidth, viewport.centerY() + halfHeight);
            canvas.drawBitmap(scene, null, worldBitmap, paint);
            if (overhead) {
                paint.setColor(Color.YELLOW);
                canvas.drawCircle(worldBitmap.centerX(), worldBitmap.centerY(), 4, paint);
            }
        }
        canvas.drawBitmap(frame, SIDEBAR, sidebar, paint);
        canvas.drawBitmap(frame, footerSource(), footer, paint);
        canvas.save();
        float overlayScale = sidebar.width() / SIDEBAR.width();
        canvas.translate(viewport.centerX() - WORLD_WIDTH * overlayScale / 2,
                viewport.centerY() - WORLD_HEIGHT * overlayScale / 2);
        canvas.scale(overlayScale, overlayScale);
        canvas.clipRect(0, 0, WORLD_WIDTH, WORLD_HEIGHT);
        canvas.drawBitmap(frame, 0, 0, paint);
        canvas.restore();
        if(dragIcon!=null){float size=32*overlayScale;paint.setAlpha(128);canvas.drawBitmap(dragIcon,null,new RectF(dragX-size/2,dragY-size/2,dragX+size/2,dragY+size/2),paint);paint.setAlpha(255);}
    }

    private void send(MotionEvent event, int button) {
        if (input == null) return;
        float px = event.getX(), py = event.getY();
        int x, y;
        if (!fullscreenWorld) {
            if (!screen.contains(px, py)) return;
            x = (int) ((px - screen.left) * 765 / screen.width());
            y = (int) ((py - screen.top) * 503 / screen.height());
        } else if (sidebar.contains(px, py)) {
            x = SIDEBAR.left + (int) ((px - sidebar.left) * SIDEBAR.width() / sidebar.width());
            y = (int) ((py - sidebar.top) * SIDEBAR.height() / sidebar.height());
        } else if (footer.contains(px, py)) {
            x = (int) ((px - footer.left) * FOOTER.width() / footer.width());
            y = footerSource().top + (int) ((py - footer.top) * footerSource().height() / footer.height());
        } else if (viewport.contains(px, py)) {
            if (!worldBitmap.contains(px, py)) {
                x = -1;
                y = -1;
            } else {
                x = (int) ((px - worldBitmap.left) * WORLD_WIDTH / worldBitmap.width());
                y = (int) ((py - worldBitmap.top) * WORLD_HEIGHT / worldBitmap.height());
            }
        } else {
            return;
        }
        input.pointer(MotionEvent.ACTION_DOWN, x, y, button);
        input.pointer(MotionEvent.ACTION_UP, x, y, button);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {multiTouch = false;sidebarDragged=false;worldDragged=false;}
        if (event.getPointerCount() > 1 && !multiTouch) {
            multiTouch = true;
            MotionEvent cancel = MotionEvent.obtain(event);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            gestures.onTouchEvent(cancel);
            cancel.recycle();
        }
        scale.onTouchEvent(event);
        if (!multiTouch) gestures.onTouchEvent(event);
        if(event.getActionMasked()==MotionEvent.ACTION_UP&&!multiTouch&&worldDragged&&dragIcon!=null&&input!=null&&viewport.contains(event.getX(),event.getY()))input.worldDrop((int)((event.getX()-viewport.left)*WORLD_WIDTH/viewport.width()),(int)((event.getY()-viewport.top)*WORLD_HEIGHT/viewport.height()));
        if(event.getActionMasked()==MotionEvent.ACTION_UP&&!multiTouch&&sidebarDragged&&input!=null&&sidebar.contains(startX,startY)&&sidebar.contains(event.getX(),event.getY())){
            input.sidebarDrop(SIDEBAR.left+(int)((startX-sidebar.left)*SIDEBAR.width()/sidebar.width()),(int)((startY-sidebar.top)*SIDEBAR.height()/sidebar.height()),SIDEBAR.left+(int)((event.getX()-sidebar.left)*SIDEBAR.width()/sidebar.width()),(int)((event.getY()-sidebar.top)*SIDEBAR.height()/sidebar.height()));
        }
        if(event.getActionMasked()==MotionEvent.ACTION_UP||event.getActionMasked()==MotionEvent.ACTION_CANCEL||multiTouch){dragIcon=null;invalidate();}
        return true;
    }
}
