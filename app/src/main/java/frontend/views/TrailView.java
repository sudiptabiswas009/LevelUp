package frontend.views;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import backend.entities.LevelReward;
import com.example.levelup.R;
import java.util.List;
import java.util.function.BiConsumer;

/** Scales the trail with the landscape. Every stop is a separate accessible control. */
public final class TrailView extends ViewGroup {
    private static final float[] X={.535f,.33f,.19f,.31f,.51f,.71f,.81f,.69f,.49f,.29f,
            .17f,.285f,.48f,.68f,.81f,.69f,.49f,.295f,.33f,.523f};
    private static final float[] Y={.945f,.924f,.859f,.79f,.807f,.78f,.716f,.651f,.666f,.65f,
            .588f,.527f,.512f,.527f,.465f,.395f,.41f,.383f,.287f,.221f};
    public static final int COUNT=X.length;
    private final float dp=getResources().getDisplayMetrics().density;
    private final Drawable terrain, chest;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path road=new Path(),visited=new Path();
    private final PointF[] points=new PointF[COUNT+1];
    private final DashPathEffect stones;
    private Drawable avatar;
    private int current=-1;
    private float scale;

    public TrailView(Context context,AttributeSet attrs) {
        super(context,attrs);
        setWillNotDraw(false);
        setClipChildren(false);
        terrain=context.getDrawable(R.drawable.highland_pass);
        chest=context.getDrawable(R.drawable.lu_chest);
        stones=new DashPathEffect(new float[]{5*dp,7*dp},1);
        for(int i=0;i<COUNT;i++) {
            points[i]=new PointF();
            addView(new Stop(context));
        }
        points[COUNT]=new PointF();
    }

    public void show(int first,int level,int avatarId,List<LevelReward> rewards,
                     BiConsumer<Integer,LevelReward> onSelect) {
        current=level-first;
        avatar=getContext().getDrawable(avatarId);
        LevelReward[] byIndex=new LevelReward[COUNT];
        for(LevelReward reward:rewards)
            if(reward.level>=first && reward.level<first+COUNT) byIndex[reward.level-first]=reward;
        for(int i=0;i<COUNT;i++) {
            int number=first+i;
            LevelReward reward=byIndex[i];
            Stop stop=(Stop)getChildAt(i);
            stop.bind(number,i==current,i<current,reward);
            stop.setOnClickListener(v -> onSelect.accept(number,reward));
        }
        requestLayout();
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec) {
        int width=MeasureSpec.getSize(widthSpec);
        int height=Math.round(Math.max(778*dp,Math.min(width*2.08f,1150*dp)));
        setMeasuredDimension(width,resolveSize(height,heightSpec));
        scale=Math.min(1.32f*dp,Math.max(.92f*dp,width/360f));
        int size=Math.round(Math.max(48*dp,54*scale));
        int spec=MeasureSpec.makeMeasureSpec(size,MeasureSpec.EXACTLY);
        for(int i=0;i<COUNT;i++) getChildAt(i).measure(spec,spec);
    }

    @Override protected void onLayout(boolean changed,int l,int t,int r,int b) {
        int w=r-l,h=b-t;
        terrain.setBounds(0,0,w,h);
        for(int i=0;i<COUNT;i++) {
            View child=getChildAt(i);
            int size=child.getMeasuredWidth();
            int x=Math.round(X[i]*w),y=Math.round(Y[i]*h);
            points[i].set(x,y);
            child.layout(x-size/2,y-size/2,x-size/2+size,y-size/2+size);
        }
        points[COUNT].set(.534f*w,.156f*h);
        road.rewind();
        visited.rewind();
        road.moveTo(points[0].x,points[0].y);
        // Cubic interpolation keeps the trail tangent continuous through the turns.
        for(int i=0;i<COUNT;i++) {
            PointF a=points[Math.max(0,i-1)],p=points[i],q=points[i+1],d=points[Math.min(COUNT,i+2)];
            road.cubicTo(p.x+(q.x-a.x)/6,p.y+(q.y-a.y)/6,
                    q.x-(d.x-p.x)/6,q.y-(d.y-p.y)/6,q.x,q.y);
            if(i+1==current) visited.set(road);
        }
        if(current>=COUNT) visited.set(road);
    }

    private void line(Canvas c,Path path,int color,float width) {
        ink.setColor(color);
        ink.setStrokeWidth(width*scale);
        c.drawPath(path,ink);
    }

    @Override protected void onDraw(Canvas c) {
        terrain.draw(c);
        ink.reset();
        ink.setAntiAlias(true);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeJoin(Paint.Join.ROUND);
        ink.setStrokeCap(Paint.Cap.ROUND);
        c.save();
        c.translate(0,2.5f*scale);
        line(c,road,0x66392514,15);
        c.restore();
        line(c,road,0xFF88522C,14);
        line(c,road,0xFFFFE8A5,12);
        line(c,road,0xFFCD883E,8);
        if(current>0) line(c,visited,0xFF147E74,9);
        ink.setStrokeCap(Paint.Cap.BUTT);
        ink.setPathEffect(stones);
        line(c,road,0xFFFFEEC5,5);
        if(current>0) line(c,visited,0xFF9EFFF0,5);
        ink.setPathEffect(null);
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if(current<0 || current>=COUNT || avatar==null) return;
        // Draw outside the stop bounds without stealing taps from the level.
        canvas.save();
        canvas.translate(points[current].x,points[current].y-45*scale);
        canvas.scale(scale,scale);
        ink.setStyle(Paint.Style.FILL);
        ink.setColor(0xFF31223A);
        canvas.drawCircle(0,0,16.5f,ink);
        ink.setColor(0xFFFFD364);
        canvas.drawCircle(0,0,15,ink);
        ink.setColor(0xFF182B44);
        canvas.drawCircle(0,0,13,ink);
        avatar.setBounds(-11,-11,11,11);
        avatar.draw(canvas);
        canvas.restore();
    }

    private static final int[][] PALETTE={
        {0xFF50D9FF,0xFF1475CE,0xFF16468A},
        {0xFF66EAB0,0xFF119F82,0xFF085344},
        {0xFFA994FF,0xFF6651CC,0xFF382A85},
        {0xFFFFD05A,0xFFF18A1F,0xFFAA4C14},
        {0xFF6DFFFF,0xFF04A7BA,0xFF105B71}
    };

    private final class Stop extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Typeface face=Typeface.create("sans-serif-black",Typeface.NORMAL);
        private final Path star=new Path();
        private boolean here,past;
        private String label;
        private int[] palette;
        private Shader enamel;
        private LevelReward gift;

        Stop(Context context) {
            super(context);
            setFocusable(true);
            for(int i=0;i<10;i++) {
                double a=i*Math.PI/5-Math.PI/2;
                float r=i%2==0 ? 7:3.6f;
                float x=r*(float)Math.cos(a),y=r*(float)Math.sin(a);
                if(i==0) star.moveTo(x,y);else star.lineTo(x,y);
            }
            star.close();
        }

        @Override public CharSequence getAccessibilityClassName() {return Button.class.getName();}

        void bind(int number,boolean here,boolean past,LevelReward reward) {
            label=Integer.toString(number);
            this.here=here;
            this.past=past;
            gift=reward;
            palette=PALETTE[here ? 3 : past ? 1 : number%5==0 ? 4 : (number-1)%3];
            enamel=new LinearGradient(0,-17,0,16,palette[0],palette[1],Shader.TileMode.CLAMP);
            String state=here ? "current" : past ? "completed" : "locked";
            setContentDescription("Level "+number+", "+state+(gift==null ? "" :
                    ", "+gift.title+(gift.claimed ? ", claimed" : past || here ? ", ready to claim" : "")));
            invalidate();
        }

        private void oval(Canvas c,int color,float x,float y,float rx,float ry) {
            p.setColor(color);
            c.drawOval(x-rx,y-ry,x+rx,y+ry,p);
        }

        @Override protected void onDraw(Canvas c) {
            if(label==null) return;
            c.save();
            c.translate(getWidth()/2f,getHeight()/2f);
            float factor=scale*(isPressed() ? .91f : 1);
            c.scale(factor,factor);
            p.setStyle(Paint.Style.FILL);
            oval(c,0x55312616,0,7,24,18);
            if(here || isFocused()) {
                oval(c,0xFFFFFCDB,0,1,28,25);
                oval(c,0xFFFFB824,0,1,26,23);
            }
            oval(c,0xFF423449,0,3,22.8f,19.3f);
            oval(c,palette[2],0,3,21.7f,18.5f);
            oval(c,0xFFFFF7DE,0,-1,22,18.7f);
            p.setShader(enamel);
            oval(c,Color.WHITE,0,-1,20.2f,17);
            p.setShader(null);
            oval(c,0x55FFFFFF,-2,-11,13,4.6f);
            oval(c,0xCCFFFFFF,-12,-10,3,1.6f);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(face);
            p.setTextSize(19);
            float width=p.measureText(label);
            if(width>34) p.setTextSize(19*34/width);
            float base=-1-(p.ascent()+p.descent())/2;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(2.4f);
            p.setColor(palette[2]);
            c.drawText(label,0,base+.6f,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            c.drawText(label,0,base,p);
            if(past) {
                c.save();
                c.translate(-15,14);
                oval(c,0xFF294039,0,0,8,8);
                p.setColor(0xFFFFD65A);
                c.drawPath(star,p);
                c.restore();
            }
            if(gift!=null) {
                oval(c,0xFF312445,17,-14,10,10);
                if(gift.claimed) {
                    p.setTextSize(14);
                    p.setColor(0xFF91FFCE);
                    p.setTypeface(Typeface.DEFAULT_BOLD);
                    c.drawText("✓",17,-9,p);
                } else {
                    chest.setBounds(9,-22,25,-6);
                    chest.draw(c);
                }
            }
            c.restore();
        }

        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }
    }
}
