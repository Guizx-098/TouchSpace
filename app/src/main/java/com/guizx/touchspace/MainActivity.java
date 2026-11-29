package com.guizx.touchspace;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private android.content.SharedPreferences prefs;
    private SeekBar seekX, seekY;
    private TextView valueX, valueY;
    private boolean pendingStart = false;

    private final int bg = Color.rgb(12,12,20);
    private final int card = Color.rgb(27,26,42);
    private final int accent = Color.rgb(157,112,255);
    private final int muted = Color.rgb(170,166,190);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("touchspace", MODE_PRIVATE);
        buildUI();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pendingStart && Settings.canDrawOverlays(this)) {
            pendingStart = false;
            startOverlay();
        }
    }

    private void buildUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22),dp(30),dp(22),dp(24));
        scroll.addView(root);

        TextView title = text("TouchSpace",30,true,Color.WHITE);
        root.addView(title);
        addSpace(root,8);
        root.addView(text("Painel flutuante de controle X/Y",14,false,muted));
        addSpace(root,28);

        valueX = text("",26,true,accent);
        seekX = slider(root,"Horizontal (X)",valueX,"x");
        addSpace(root,20);

        valueY = text("",26,true,accent);
        seekY = slider(root,"Vertical (Y)",valueY,"y");
        addSpace(root,22);

        Button reset = button("RESTAURAR PADRÃO");
        reset.setOnClickListener(v -> {
            seekX.setProgress(0);
            seekY.setProgress(0);
        });
        root.addView(reset,matchHeight(52));
        addSpace(root,14);

        Button activate = button("ATIVAR BOTÃO FLUTUANTE");
        activate.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                pendingStart = true;
                Intent i = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
                );
                startActivity(i);
            } else {
                startOverlay();
            }
        });
        root.addView(activate,matchHeight(56));
        addSpace(root,20);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(16),dp(16),dp(16),dp(16));
        info.setBackground(round(card,16));
        info.addView(text("Como usar",17,true,Color.WHITE));
        addSpace(info,8);
        info.addView(text(
            "Ative a sobreposição, autorize o TouchSpace e volte ao aplicativo. A bolinha ficará sobre outros apps. Toque nela para abrir os controles.",
            13,false,muted
        ));
        addSpace(root,18);
        root.addView(info);

        setContentView(scroll);
    }

    private SeekBar slider(LinearLayout root,String name,TextView value,String key) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16),dp(16),dp(16),dp(12));
        box.setBackground(round(card,16));

        box.addView(text(name,17,true,Color.WHITE));
        addSpace(box,8);
        box.addView(value);

        SeekBar seek = new SeekBar(this);
        seek.setMax(18);
        int saved = prefs.getInt(key,0);
        seek.setProgress(Math.max(0,Math.min(18,saved)));
        seek.setProgressTintList(
            android.content.res.ColorStateList.valueOf(accent));
        seek.setThumbTintList(
            android.content.res.ColorStateList.valueOf(accent));

        value.setText(String.format(java.util.Locale.US,"%.1fx",
            1.0 + seek.getProgress()*0.5));

        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s,int p,boolean user) {
                double n = 1.0 + p*0.5;
                value.setText(String.format(java.util.Locale.US,"%.1fx",n));
                prefs.edit().putInt(key,p).apply();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });

        addSpace(box,5);
        box.addView(seek);
        root.addView(box,matchHeight(-2));
        return seek;
    }

    private void startOverlay() {
        Intent i = new Intent(this,OverlayService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
        Toast.makeText(this,"TouchSpace ativado",Toast.LENGTH_SHORT).show();
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setBackground(round(accent,14));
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

    private LinearLayout.LayoutParams matchHeight(int h) {
        return new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            h == -2 ? -2 : dp(h)
        );
    }

    private void addSpace(LinearLayout l,int h) {
        View v = new View(this);
        l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));
    }

    private int dp(int n) {
        return (int)(n*getResources().getDisplayMetrics().density+0.5f);
    }
}
