package com.imut.voice;

final class NoiseGate {
  volatile int threshold = 150;
  private float level = 0;

  void process(short[] data, int length) {
    long sum = 0;
    for (int i = 0; i < length; i++) sum += data[i] * data[i];
    boolean open = Math.sqrt((double) sum / length) >= threshold;
    for (int i = 0; i < length; i++) {
      // buka cepat, tutup pelan supaya ujung kata tidak terpotong
      level += open ? (1 - level) * 0.02f : -level * 0.0005f;
      data[i] = (short) (data[i] * level);
    }
  }
}
