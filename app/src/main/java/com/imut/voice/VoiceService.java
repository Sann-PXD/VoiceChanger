package com.imut.voice;

import android.content.Context;
import android.media.*;
import android.util.Log;

/** Berjalan sebagai user shell lewat Shizuku. */
public class VoiceService extends IVoice.Stub {
  static final int RATE = 48000;
  private final VoiceShifter shifter = new VoiceShifter();
  private final NoiseGate gate = new NoiseGate();
  private volatile boolean running;
  private volatile float gain = 1.2f;
  private Thread thread;
  private MicInjector injector;
  private AudioRecord mic;

  public void destroy() { stop(); System.exit(0); }
  public boolean isRunning() { return running; }

  public void set(float pitch, float formant, float volume, int threshold) {
    shifter.pitch = pitch;
    shifter.formant = formant;
    gain = volume;
    gate.threshold = threshold;
  }

  public synchronized String start() {
    if (running) return "Aktif";
    try {
      Context ctx = ShellContext.create();
      injector = new MicInjector(ctx);
      int min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
      // UNPROCESSED tidak ikut dibelokkan, jadi tetap mic asli
      mic = new AudioRecord.Builder().setContext(ctx)
          .setAudioSource(MediaRecorder.AudioSource.UNPROCESSED)
          .setAudioFormat(MicInjector.format(AudioFormat.CHANNEL_IN_MONO))
          .setBufferSizeInBytes(min * 2)
          .build();
      mic.startRecording();
      running = true;
      thread = new Thread(this::loop, "voice");
      thread.start();
      return "Aktif. Matikan-nyalakan mic di aplikasi tujuan.";
    } catch (Throwable e) {
      Log.e("VoiceChanger", "start", e);
      stop();
      return "Gagal: " + (e.getCause() != null ? e.getCause() : e);
    }
  }

  private void loop() {
    android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO);
    short[] buf = new short[480];
    while (running) {
      int n = mic.read(buf, 0, buf.length);
      if (n <= 0) break;
      gate.process(buf, n);
      shifter.process(buf, n);
      for (int i = 0; i < n; i++)
        buf[i] = (short) Math.max(-32768, Math.min(32767, buf[i] * gain));
      injector.write(buf, n);
    }
    running = false;
  }

  public synchronized void stop() {
    running = false;
    try { if (thread != null) thread.join(500); }
    catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    thread = null;
    if (mic != null) { mic.release(); mic = null; }
    if (injector != null) { injector.close(); injector = null; }
  }
        }
