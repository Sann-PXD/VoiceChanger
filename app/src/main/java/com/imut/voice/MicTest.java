package com.imut.voice;

import android.media.*;
import android.widget.*;

/** Rekam 5 detik seperti aplikasi lain, lalu putar ulang. */
final class MicTest {
  static void run(Button button, TextView result) {
    button.setEnabled(false);
    result.setText("Merekam 5 detik, ngomong sekarang...");
    new Thread(() -> {
      AudioRecord rec = null;
      AudioTrack play = null;
      String message;
      try {
        int rate = 48000;
        short[] data = new short[rate * 5];
        rec = new AudioRecord(MediaRecorder.AudioSource.MIC, rate,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, rate);
        rec.startRecording();
        int n = 0, peak = 0;
        while (n < data.length) {
          int r = rec.read(data, n, data.length - n);
          if (r <= 0) break;
          n += r;
        }
        rec.stop();
        for (int i = 0; i < n; i++) peak = Math.max(peak, Math.abs(data[i]));
        int max = peak;
        result.post(() -> result.setText("Memutar... level suara: " + max));
        play = new AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT, rate, AudioTrack.MODE_STREAM);
        play.play();
        play.write(data, 0, n);
        play.stop();
        Thread.sleep(1200);
        message = "Selesai. Level suara: " + max + (max < 200 ? " (hampir hening!)" : "");
      } catch (Exception e) {
        message = "Tes gagal: " + e;
      } finally {
        if (rec != null) rec.release();
        if (play != null) play.release();
      }
      String text = message;
      result.post(() -> { result.setText(text); button.setEnabled(true); });
    }).start();
  }
}
