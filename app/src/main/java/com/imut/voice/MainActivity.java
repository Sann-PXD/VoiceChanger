package com.imut.voice;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.View;
import android.widget.*;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
  private IVoice service;
  private Settings settings;
  private TextView status, info;
  private SeekBar[] bars;
  private boolean wantStart;
  private Shizuku.UserServiceArgs args;

  private final ServiceConnection conn = new ServiceConnection() {
    public void onServiceConnected(ComponentName n, IBinder b) {
      service = IVoice.Stub.asInterface(b);
      try {
        push();
        if (wantStart) start();
        else if (service.isRunning()) status.setText("Aktif");
      } catch (RemoteException e) { status.setText(e.toString()); }
    }
    public void onServiceDisconnected(ComponentName n) {
      service = null;
      status.setText("Service terputus");
    }
  };

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    setContentView(R.layout.main);
    settings = new Settings(this);
    args = new Shizuku.UserServiceArgs(new ComponentName(this, VoiceService.class))
        .daemon(true).processNameSuffix("voice").version(4);
    status = findViewById(R.id.status);
    status.setTextIsSelectable(true);
    info = findViewById(R.id.info);
    bars = new SeekBar[]{findViewById(R.id.pitch), findViewById(R.id.formant),
        findViewById(R.id.gain), findViewById(R.id.gate)};
    for (int i = 0; i < bars.length; i++) {
      bars[i].setProgress(settings.get(i));
      bars[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
        public void onProgressChanged(SeekBar s, int p, boolean user) { if (user) changed(); }
        public void onStartTrackingTouch(SeekBar s) {}
        public void onStopTrackingTouch(SeekBar s) {}
      });
    }
    setupPresets();
    findViewById(R.id.test).setOnClickListener(v ->
        MicTest.run((Button) v, findViewById(R.id.result)));
    findViewById(R.id.on).setOnClickListener(v -> { wantStart = true; connect(); });
    findViewById(R.id.off).setOnClickListener(v -> {
      wantStart = false;
      try {
        if (service != null) { service.stop(); status.setText("Mati"); }
      } catch (RemoteException e) { status.setText(e.toString()); }
    });
    changed();
    requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 1);
  }

  @Override protected void onResume() {
    super.onResume();
    if (service == null && Shizuku.pingBinder()
        && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
      Shizuku.bindUserService(args, conn);
    }
  }

  private void setupPresets() {
    Spinner spinner = findViewById(R.id.preset);
    spinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Preset.names()));
    spinner.setSelection(0, false);
    spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
      public void onItemSelected(AdapterView<?> a, View v, int position, long id) {
        if (position == 0) return;
        Preset p = Preset.ALL[position];
        bars[0].setProgress(p.pitch);
        bars[1].setProgress(p.formant);
        changed();
      }
      public void onNothingSelected(AdapterView<?> a) {}
    });
  }

  private float pitch() { return 1.3f + bars[0].getProgress() / 100f; }
  private float formant() { return 1f + bars[1].getProgress() / 100f; }

  private void changed() {
    for (int i = 0; i < bars.length; i++) settings.put(i, bars[i].getProgress());
    info.setText(String.format("Pitch %.2fx, formant %.2fx", pitch(), formant()));
    try { push(); } catch (RemoteException e) { status.setText(e.toString()); }
  }

  private void push() throws RemoteException {
    if (service != null)
      service.set(pitch(), formant(), bars[2].getProgress() / 100f, bars[3].getProgress());
  }

  private void connect() {
    if (!Shizuku.pingBinder()) { status.setText("Shizuku belum jalan"); return; }
    if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
      Shizuku.requestPermission(2);
      status.setText("Izinkan Shizuku, lalu tekan Nyalakan lagi");
      return;
    }
    if (service != null) { start(); return; }
    status.setText("Menghubungkan ke service Shizuku...");
    try { Shizuku.bindUserService(args, conn); }
    catch (Exception e) { status.setText("Gagal menghubungkan: " + e); }
  }

  private void start() {
    try { status.setText(service.start()); }
    catch (RemoteException e) { status.setText(e.toString()); }
  }
}
