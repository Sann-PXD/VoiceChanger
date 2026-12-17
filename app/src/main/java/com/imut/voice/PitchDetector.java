package com.imut.voice;

final class PitchDetector {
  /** Panjang periode (70-400 Hz), 0 kalau bukan suara bernada. */
  static int detect(float[] ring, long end) {
    int mask = ring.length - 1, best = 0;
    float top = 0.5f;
    for (int lag = 120; lag <= 685; lag += 2) {
      float xy = 0, energy = 1;
      for (long j = end - 1024; j < end; j += 2) {
        float a = ring[(int) (j & mask)], b = ring[(int) ((j - lag) & mask)];
        xy += a * b;
        energy += a * a + b * b;
      }
      float score = 2 * xy / energy;
      if (score > top + (best > 0 ? 0.05f : 0)) { top = score; best = lag; }
    }
    return best;
  }
}
