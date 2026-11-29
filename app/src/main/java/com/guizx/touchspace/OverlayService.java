package com.guizx.touchspace;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.*;
import android.view.WindowManager;
import android.widget.*;

public class OverlayService extends Service {
    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private LinearLayout root, panel;
    private TextView bubble, xValue, yValue;
    private android.content.SharedPreferences prefs;
    private int accent = Color.rgb(157,112,255);
    private int card = Color.rgb(27,26,42);
    private int muted = Color.rgb(190,185,205);

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("touchspace",MODE_PRIVATE);
        startNotice();
        showOverlay();
    }

    @Override
    public int onStartCommand(Intent intent,int flags,int id) {
        return START_STICKY;
    }

    private void startNotice() {
        String channel = "touchspace_overlay";
        if(Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                channel,"TouchSpace",NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }

        Intent open = new Intent(this,MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
            this,0,open,PendingIntent.FLAG_UPDATE_CURRENT |
            (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this,channel)
            : new Notification.Builder(this);

        Notification n = b.setContentTitle("TouchSpace ativo")
            .setContentText("O botão flutuante está disponível.")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pi)
            .setOngoing(true)
            .build();

        if(Build.VERSION.SDK_INT >= 34) {
            startForeground(7,n,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(7,n);
        }
    }

    private void showOverlay() {
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(5),dp(5),dp(5),dp(5));
        root.setBackground(round(Color.TRANSPARENT,18));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14),dp(13),dp(14),dp(12));
        panel.setBackground(round(Color.rgb(20,19,31),18));
        panel.setVisibility(View.GONE);

        TextView heading = text("TouchSpace",18,true,Color.WHITE);
        panel.addView(heading);
        addSpace(panel,8);

        xValue = text("",21,true,accent);
        addSlider("Horizontal (X)",xValue,"x");
        yValue = text("",21,true,accent);
        addSlider("Vertical (Y)",yValue,"y");

        TextView hint = text("Controles salvos automaticamente",11,false,muted);
        panel.addView(hint);
        addSpace(panel,8);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button close = smallButton("Ocultar");
        close.setOnClickListener(v -> panel.setVisibility(View.GONE));
        actions.addView(close,new LinearLayout.LayoutParams(0,dp(42),1));

        Button stop = smallButton("Desativar");
        stop.setOnClickListener(v -> stopSelf());
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0,dp(42),1);
        sp.leftMargin = dp(7);
        actions.addView(stop,sp);

        panel.addView(actions);
        root.addView(panel);

        bubble = text("TS",17,true,Color.WHITE);
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(round(accent,30));
        root.addView(bubble,new LinearLayout.LayoutParams(dp(54),dp(54)));

        bubble.setOnTouchListener(new View.OnTouchListener() {
            float downX,downY,startX,startY;
            boolean moved = false;

            public boolean onTouch(View v,MotionEvent e) {
                switch(e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX=e.getRawX();
                        downY=e.getRawY();
                        startX=params.x;
                        startY=params.y;
                        moved=false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx=e.getRawX()-downX;
                        float dy=e.getRawY()-downY;
                        if(Math.abs(dx)>5 || Math.abs(dy)>5) moved=true;
                        if(moved) {
                            params.x=(int)(startX+dx);
                            params.y=(int)(startY+dy);
                            try { wm.updateViewLayout(root,params); }
                            catch(Exception ignored) {}
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if(!moved) {
                            panel.setVisibility(panel.getVisibility()==View.VISIBLE
                                ? View.GONE : View.VISIBLE);
                        }
                        return true;
                }
                return true;
            }
        });

        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = dp(12);
        params.y = dp(160);

        try { wm.addView(root,params); }
        catch(Exception e) { stopSelf(); }
    }

    private void addSlider(String label,TextView value,String key) {
        panel.addView(text(label,13,true,Color.WHITE));
        addSpace(panel,3);

        SeekBar seek = new SeekBar(this);
        seek.setMax(18);
        int initial = prefs.getInt(key,0);
        seek.setProgress(initial);
        value.setText(String.format(java.util.Locale.US,"%.1fx",
            1.0+initial*0.5));
        seek.setProgressTintList(
            android.content.res.ColorStateList.valueOf(accent));
        seek.setThumbTintList(
            android.content.res.ColorStateList.valueOf(accent));

        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s,int p,boolean user) {
                value.setText(String.format(java.util.Locale.US,"%.1fx",
                    1.0+p*0.5));
                prefs.edit().putInt(key,p).apply();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        panel.addView(value);
        panel.addView(seek);
        addSpace(panel,7);
    }

    private Button smallButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackground(round(accent,12));
        return b;
    }

    private TextView text(String s,int size,boolean bold,int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if(bold) t.setTypeface(null,Typeface.BOLD);
        return t;
    }

    private GradientDrawable round(int color,int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private void addSpace(LinearLayout l,int h) {
        View v = new View(this);
        l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));
    }

    private int dp(int n) {
        return (int)(n*getResources().getDisplayMetrics().density+0.5f);
    }

    @Override
    public void onDestroy() {
        if(wm!=null && root!=null) {
            try { wm.removeView(root); } catch(Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
