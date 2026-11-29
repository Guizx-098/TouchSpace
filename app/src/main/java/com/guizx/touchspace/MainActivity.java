package com.guizx.touchspace;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

public class MainActivity extends Activity {

    private TextView valueX;
    private TextView valueY;
    private SeekBar seekX;
    private SeekBar seekY;

    private int colorBackground = Color.rgb(12, 12, 20);
    private int colorCard = Color.rgb(27, 26, 42);
    private int colorAccent = Color.rgb(157, 112, 255);
    private int colorText = Color.WHITE;
    private int colorMuted = Color.rgb(170, 166, 190);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildInterface();
    }

    private void buildInterface() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(colorBackground);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(30), dp(22), dp(24));

        scroll.addView(root);

        TextView title = text("TouchSpace", 30, true, colorText);
        root.addView(title);

        TextView subtitle = text(
                "Controle independente de sensibilidade X e Y",
                14, false, colorMuted
        );
        addSpace(root, 8);
        root.addView(subtitle);

        addSpace(root, 30);

        valueX = text("1.0x", 27, true, colorAccent);
        seekX = createSlider(root, "Horizontal (X)", valueX);

        addSpace(root, 22);

        valueY = text("1.0x", 27, true, colorAccent);
        seekY = createSlider(root, "Vertical (Y)", valueY);

        addSpace(root, 28);

        Button reset = new Button(this);
        reset.setText("RESTAURAR PADRÃO");
        reset.setTextColor(Color.WHITE);
        reset.setAllCaps(false);
        reset.setBackground(roundBackground(colorAccent, 16));
        reset.setOnClickListener(v -> {
            seekX.setProgress(0);
            seekY.setProgress(0);
        });

        root.addView(reset, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54)
        ));

        addSpace(root, 26);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(17), dp(17), dp(17), dp(17));
        info.setBackground(roundBackground(colorCard, 16));

        TextView infoTitle = text("Status do sistema", 17, true, colorText);
        info.addView(infoTitle);

        addSpace(info, 9);

        TextView status = text(
                "Interface inicial funcionando. A alteração real dos eventos de toque ainda não está implementada.",
                13, false, colorMuted
        );
        info.addView(status);

        addSpace(root, 20);
        root.addView(info);

        setContentView(scroll);
    }

    private SeekBar createSlider(
            LinearLayout root,
            String label,
            TextView value
    ) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(17), dp(17), dp(17));
        card.setBackground(roundBackground(colorCard, 16));

        TextView heading = text(label, 17, true, colorText);
        card.addView(heading);

        addSpace(card, 10);
        card.addView(value);

        SeekBar seek = new SeekBar(this);
        seek.setMax(18);
        seek.setProgress(0);
        seek.setProgressTintList(
                android.content.res.ColorStateList.valueOf(colorAccent)
        );
        seek.setThumbTintList(
                android.content.res.ColorStateList.valueOf(colorAccent)
        );

        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(
                    SeekBar bar, int progress, boolean fromUser
            ) {
                double multiplier = 1.0 + (progress * 0.5);
                value.setText(String.format(
                        Locale.US, "%.1fx", multiplier
                ));
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {}

            @Override
            public void onStopTrackingTouch(SeekBar bar) {}
        });

        addSpace(card, 8);
        card.addView(seek);

        TextView range = text("1.0x                         10.0x", 12, false, colorMuted);
        card.addView(range);

        root.addView(card, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        return seek;
    }

    private TextView text(
            String content, int size, boolean bold, int color
    ) {
        TextView view = new TextView(this);
        view.setText(content);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private GradientDrawable roundBackground(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private void addSpace(LinearLayout parent, int height) {
        View space = new View(this);
        parent.addView(space, new LinearLayout.LayoutParams(
                1, dp(height)
        ));
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }
}
