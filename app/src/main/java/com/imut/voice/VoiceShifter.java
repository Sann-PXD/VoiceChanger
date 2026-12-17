package com.imut.voice;

/** PSOLA: jarak potongan mengatur pitch, resampling potongan mengatur formant. */
final class VoiceShifter {
  private static final int MASK = 16383;
  volatile float pitch = 1.7f, formant = 1.18f;
  private final float[] in = new float[MASK + 1], out = new float[MASK + 1], weight = new float[MASK + 1];
  private long total = 0, mark = 0, emit = -2200;
  private double next = 0;
  private float low = 0;

  void process(short[] data, int length) {
    for (int i = 0; i < length; i++) {
      low += 0.02f * (data[i] - low); // kurangi bass "suara dada"
      in[(int) (total++ & MASK)] = data[i] - low;
    }
    int period = PitchDetector.detect(in, total);
    boolean voiced = period > 0;
    if (!voiced) period = 240;
    while (next < total - 1500) addGrain(period, voiced);
    for (int i = 0; i < length; i++) {
      int o = (int) (emit++ & MASK);
      float s = out[o] / Math.max(1f, weight[o]);
      data[i] = (short) Math.max(-32768, Math.min(32767, s));
      out[o] = 0;
      weight[o] = 0;
    }
  }

  private void addGrain(int period, boolean voiced) {
    while (mark + period / 2 < next) {
      long best = mark + period;
      if (voiced)
        for (long j = mark + period * 3 / 4; j <= mark + period * 5 / 4; j++)
          if (in[(int) (j & MASK)] > in[(int) (best & MASK)]) best = j;
      mark = best;
    }
    float f = formant;
    int half = (int) (period / f);
    long center = (long) next;
    for (int k = -half; k <= half; k++) {
      float w = 0.5f + 0.5f * (float) Math.cos(Math.PI * k / half);
      float pos = k * f;
      int base = (int) Math.floor(pos);
      float frac = pos - base;
      float s = in[(int) ((mark + base) & MASK)] * (1 - frac)
          + in[(int) ((mark + base + 1) & MASK)] * frac;
      int o = (int) ((center + k) & MASK);
      out[o] += s * w;
      weight[o] += w;
    }
    next += period / (voiced ? pitch : 1f);
  }
}
