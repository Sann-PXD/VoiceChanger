package com.imut.voice;
interface IVoice {
  void destroy() = 16777114;
  String start() = 1;
  void stop() = 2;
  void set(float pitch, float formant, float gain, int gate) = 3;
  boolean isRunning() = 4;
}
