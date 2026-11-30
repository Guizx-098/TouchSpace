package com.guizx.touchspace;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.RemoteException;
import android.content.pm.PackageManager;
import rikka.shizuku.Shizuku;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.*;
import com.guizx.touchspace.engine.SensitivityEngine;

public class MainActivity extends Activity {
    private android.content.SharedPreferences prefs;
    private SeekBar seekX, seekY;
    private TextView shizukuStatus;
    private static final int SHIZUKU_REQUEST_CODE = 1001;

    private final Shizuku.OnBinderReceivedListener binderReceivedListener =
        this::onShizukuBinderReceived;
    private final Shizuku.OnBinderDeadListener binderDeadListener =
        this::refreshShizukuStatus;
    private final Shizuku.OnRequestPermissionResultListener permissionListener =
        (requestCode, grantResult) -> {
            if (requestCode == SHIZUKU_REQUEST_CODE) {
                refreshShizukuStatus();
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    startProbeService();
                }
                Toast.makeText(this,
                    grantResult == PackageManager.PERMISSION_GRANTED
                        ? "Autorização Shizuku concedida"
                        : "Autorização Shizuku negada",
                    Toast.LENGTH_LONG).show();
            }
        };
    private TextView permissionStatus;
    private boolean pendingStart = false;
    private boolean settingsOpened = false;
    private String lastProbeResult = "Nenhum teste executado ainda.";
    private static volatile ITouchProbe probeService;
    private boolean serviceBound = false;
    private boolean serviceBinding = false;
    private boolean pendingProbe = false;
    private Shizuku.UserServiceArgs userServiceArgs;

    private final ServiceConnection probeConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            probeService = ITouchProbe.Stub.asInterface(binder);
            TouchBridge.attach(probeService);
            serviceBound = true;
            serviceBinding = false;
            publishSensitivity();
            runOnUiThread(() -> {
                Toast.makeText(
                    MainActivity.this,
                    "Serviço Shizuku conectado!",
                    Toast.LENGTH_SHORT
                ).show();

                if (pendingProbe) {
                    pendingProbe = false;
                    runTouchProbe();
                }
            });
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            TouchBridge.detach(probeService);
            probeService = null;
            serviceBound = false;
            serviceBinding = false;
        }
    };

    private final int bg = Color.rgb(12,12,20);
    private final int card = Color.rgb(27,26,42);
    private final int accent = Color.rgb(157,112,255);
    private final int muted = Color.rgb(170,166,190);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("touchspace", MODE_PRIVATE);
        SensitivityEngine.INSTANCE.setScaleX(1.0f + prefs.getInt("x",0)*0.5f);
        SensitivityEngine.INSTANCE.setScaleY(1.0f + prefs.getInt("y",0)*0.5f);
        buildUI();

        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener);
        Shizuku.addBinderDeadListener(binderDeadListener);
        Shizuku.addRequestPermissionResultListener(permissionListener);
        refreshShizukuStatus();

        // Sem essa autorização, o TouchSpace não libera seu painel.
        if (!Settings.canDrawOverlays(this)) {
            pendingStart = true;
            getWindow().getDecorView().postDelayed(
                this::openOverlaySettings, 350
            );
        } else {
            startOverlay();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshShizukuStatus();

        boolean allowed = Settings.canDrawOverlays(this);
        updatePermissionStatus(allowed);

        if (pendingStart && allowed) {
            pendingStart = false;
            settingsOpened = false;
            startOverlay();
        } else if (settingsOpened && !allowed) {
            settingsOpened = false;
            showPermissionRequired();
        }
    }

    @Override
    protected void onDestroy() {
        if (serviceBound && userServiceArgs != null) {
            try {
                Shizuku.unbindUserService(userServiceArgs, probeConnection, true);
            } catch (Exception ignored) {}
            serviceBound = false;
            TouchBridge.detach(probeService);
            probeService = null;
        }
        Shizuku.removeBinderReceivedListener(binderReceivedListener);
        Shizuku.removeBinderDeadListener(binderDeadListener);
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        super.onDestroy();
    }

    private void onShizukuBinderReceived() {
        refreshShizukuStatus();
        runOnUiThread(() -> {
            try {
                if (Shizuku.checkSelfPermission()
                        == PackageManager.PERMISSION_GRANTED) {
                    startProbeService();
                }
            } catch (Exception ignored) {}
        });
    }

    private void startProbeService() {
        if (!Shizuku.pingBinder()) return;

        if (Shizuku.checkSelfPermission()
                != PackageManager.PERMISSION_GRANTED) return;

        if (serviceBound || serviceBinding) return;

        try {
            serviceBinding = true;
            userServiceArgs = new Shizuku.UserServiceArgs(
                new ComponentName(
                    getPackageName(),
                    ProbeUserService.class.getName()
                )
            )
            .daemon(false)
            .processNameSuffix("touchspace")
            .debuggable(true)
            .version(2);

            Shizuku.bindUserService(userServiceArgs, probeConnection);

            Toast.makeText(
                this,
                "Iniciando serviço de teste...",
                Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {
            serviceBinding = false;
            Toast.makeText(
                this,
                "Erro ao iniciar serviço: " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }

    public static void publishSensitivity() {
        TouchBridge.publish();
    }

    private void runTouchProbe() {
        if (probeService == null) {
            if (!Shizuku.pingBinder()) {
                Toast.makeText(this,
                    "Shizuku não está conectado.",
                    Toast.LENGTH_LONG).show();
                return;
            }

            try {
                if (Shizuku.checkSelfPermission()
                        != PackageManager.PERMISSION_GRANTED) {
                    Shizuku.requestPermission(SHIZUKU_REQUEST_CODE);
                    Toast.makeText(this,
                        "Autorize o TouchSpace no Shizuku.",
                        Toast.LENGTH_LONG).show();
                    return;
                }
            } catch (Exception e) {
                Toast.makeText(this,
                    "Não foi possível verificar o Shizuku.",
                    Toast.LENGTH_LONG).show();
                return;
            }

            pendingProbe = true;
            startProbeService();
            Toast.makeText(this,
                "Conectando serviço. O teste começará automaticamente.",
                Toast.LENGTH_LONG).show();
            return;
        }

        new Thread(() -> {
            try {
                String result = probeService.runProbe("/dev/input/event6", SensitivityEngine.INSTANCE.getScaleX(), SensitivityEngine.INSTANCE.getScaleY());
                lastProbeResult = result;
                runOnUiThread(() -> new AlertDialog.Builder(this)
                    .setTitle("Resultado do teste")
                    .setMessage(result)
                    .setPositiveButton("COPIAR", (dialog, which) ->
                        copyResult(result))
                    .setNegativeButton("FECHAR", null)
                    .show());
            } catch (RemoteException e) {
                runOnUiThread(() -> Toast.makeText(
                    this,
                    "Falha na comunicação com Shizuku.",
                    Toast.LENGTH_LONG
                ).show());
            }
        }).start();
    }

    private void copyResult(String result) {
        android.content.ClipboardManager clipboard =
            (android.content.ClipboardManager)
            getSystemService(CLIPBOARD_SERVICE);

        clipboard.setPrimaryClip(
            android.content.ClipData.newPlainText("TouchSpace", result)
        );

        Toast.makeText(
            this, "Resultado copiado!", Toast.LENGTH_SHORT
        ).show();
    }

    private void refreshShizukuStatus() {
        if (shizukuStatus == null) return;

        runOnUiThread(() -> {
            try {
                if (!Shizuku.pingBinder()) {
                    shizukuStatus.setText("SHIZUKU: NÃO CONECTADO");
                    shizukuStatus.setTextColor(Color.rgb(255,170,100));
                } else if (Shizuku.checkSelfPermission()
                        == PackageManager.PERMISSION_GRANTED) {
                    shizukuStatus.setText("SHIZUKU: CONECTADO E AUTORIZADO");
                    shizukuStatus.setTextColor(Color.rgb(100,220,150));
                } else {
                    shizukuStatus.setText("SHIZUKU: CONECTADO, SEM AUTORIZAÇÃO");
                    shizukuStatus.setTextColor(Color.rgb(255,190,100));
                }
            } catch (Exception e) {
                shizukuStatus.setText("SHIZUKU: ERRO NA CONEXÃO");
                shizukuStatus.setTextColor(Color.RED);
            }
        });
    }

    private void connectShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                new AlertDialog.Builder(this)
                    .setTitle("Shizuku não iniciado")
                    .setMessage("Abra o Shizuku, inicie o serviço e volte ao TouchSpace.")
                    .setPositiveButton("OK", null)
                    .show();
                refreshShizukuStatus();
                return;
            }

            if (Shizuku.checkSelfPermission()
                    == PackageManager.PERMISSION_GRANTED) {
                refreshShizukuStatus();
                startProbeService();
                Toast.makeText(this, "Shizuku já está autorizado",
                    Toast.LENGTH_SHORT).show();
                return;
            }

            Shizuku.requestPermission(SHIZUKU_REQUEST_CODE);

        } catch (Exception e) {
            Toast.makeText(this, "Falha ao solicitar autorização Shizuku",
                Toast.LENGTH_LONG).show();
            refreshShizukuStatus();
        }
    }

    private void openOverlaySettings() {
        if (Settings.canDrawOverlays(this)) {
            pendingStart = false;
            startOverlay();
            return;
        }

        pendingStart = true;
        settingsOpened = true;

        try {
            // Android 11+: abre a lista de acesso especial.
            startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION
            ));
        } catch (ActivityNotFoundException e) {
            try {
                Intent fallback = new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())
                );
                startActivity(fallback);
            } catch (Exception error) {
                settingsOpened = false;
                showPermissionRequired();
            }
        }
    }

    private void showPermissionRequired() {
        new AlertDialog.Builder(this)
            .setTitle("Permissão obrigatória")
            .setMessage(
                "Ative a opção de permitir que o TouchSpace apareça " +
                "sobre outros aplicativos. Essa autorização é necessária " +
                "para usar o botão flutuante."
            )
            .setCancelable(false)
            .setPositiveButton("ABRIR CONFIGURAÇÕES",
                (dialog, which) -> openOverlaySettings())
            .setNegativeButton("SAIR",
                (dialog, which) -> finish())
            .show();
    }

    private void updatePermissionStatus(boolean allowed) {
        if (permissionStatus != null) {
            permissionStatus.setText(allowed
                ? "SOBREPOSIÇÃO: AUTORIZADA"
                : "SOBREPOSIÇÃO: PERMISSÃO OBRIGATÓRIA");
            permissionStatus.setTextColor(allowed
                ? Color.rgb(100,220,150)
                : Color.rgb(255,170,100));
        }
    }

    private void buildUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22),dp(30),dp(22),dp(24));
        scroll.addView(root);

        root.addView(text("TouchSpace",30,true,Color.WHITE));
        addSpace(root,8);
        root.addView(text(
            "Painel flutuante de controle X/Y",14,false,muted
        ));
        addSpace(root,14);

        permissionStatus = text("",13,true,Color.WHITE);
        root.addView(permissionStatus);
        shizukuStatus = text("SHIZUKU: VERIFICANDO...",13,true,Color.WHITE);
        root.addView(shizukuStatus);
        addSpace(root,10);
        Button shizukuButton = button("CONECTAR SHIZUKU");
        shizukuButton.setOnClickListener(v -> connectShizuku());
        root.addView(shizukuButton,matchHeight(52));
        addSpace(root,8);

        Button probeButton = button("TESTAR ACESSO AO TOUCH");
        probeButton.setOnClickListener(v -> runTouchProbe());
        root.addView(probeButton,matchHeight(52));
        addSpace(root,8);

        Button copyButton = button("COPIAR ÚLTIMO RESULTADO");
        copyButton.setOnClickListener(v -> copyResult(lastProbeResult));
        root.addView(copyButton,matchHeight(48));
        addSpace(root,24);
        updatePermissionStatus(Settings.canDrawOverlays(this));
        addSpace(root,24);

        TextView valueX = text("",26,true,accent);
        seekX = slider(root,"Horizontal (X)",valueX,"x");
        addSpace(root,20);

        TextView valueY = text("",26,true,accent);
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
                openOverlaySettings();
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
            "A bolinha TS aparece sobre outros aplicativos. " +
            "Arraste para mover e toque para abrir o painel. " +
            "Os valores X/Y são salvos automaticamente.",
            13,false,muted
        ));
        root.addView(info);

        setContentView(scroll);
    }

    private SeekBar slider(
        LinearLayout root, String name, TextView value, String key
    ) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16),dp(16),dp(16),dp(12));
        box.setBackground(round(card,16));

        box.addView(text(name,17,true,Color.WHITE));
        addSpace(box,8);
        box.addView(value);

        SeekBar seek = new SeekBar(this);
        seek.setMax(18);
        seek.setProgress(Math.max(0,Math.min(18,prefs.getInt(key,0))));
        seek.setProgressTintList(
            android.content.res.ColorStateList.valueOf(accent));
        seek.setThumbTintList(
            android.content.res.ColorStateList.valueOf(accent));

        updateValue(value,seek.getProgress());

        seek.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(
                    SeekBar s,int p,boolean user
                ) {
                    updateValue(value,p);
                    prefs.edit().putInt(key,p).apply();
                    float scale = 1.0f + p * 0.5f;
                    if ("x".equals(key)) SensitivityEngine.INSTANCE.setScaleX(scale);
                    else if ("y".equals(key)) SensitivityEngine.INSTANCE.setScaleY(scale);
                    publishSensitivity();
                }
                public void onStartTrackingTouch(SeekBar s) {}
                public void onStopTrackingTouch(SeekBar s) {}
            }
        );

        addSpace(box,5);
        box.addView(seek);
        root.addView(box,matchHeight(-2));
        return seek;
    }

    private void updateValue(TextView view,int progress) {
        view.setText(String.format(
            java.util.Locale.US,"%.1fx",1.0+progress*0.5
        ));
    }

    private void startOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            pendingStart = true;
            openOverlaySettings();
            return;
        }

        try {
            Intent intent = new Intent(this,OverlayService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
            Toast.makeText(
                this,"TouchSpace ativado",Toast.LENGTH_SHORT
            ).show();
        } catch (Exception e) {
            Toast.makeText(
                this,"Erro ao iniciar o botão flutuante.",
                Toast.LENGTH_LONG
            ).show();
        }
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setBackground(round(accent,14));
        return b;
    }

    private TextView text(
        String s,int size,boolean bold,int color
    ) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(null,Typeface.BOLD);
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
        return (int)(
            n*getResources().getDisplayMetrics().density+0.5f
        );
    }
}
