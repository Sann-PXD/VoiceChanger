package com.imut.voice;

final class Preset {
  final String name;
  final int pitch, formant;

  private Preset(String name, int pitch, int formant) {
    this.name = name; this.pitch = pitch; this.formant = formant;
  }

  static final Preset[] ALL = {
      new Preset("Pilih preset...", 0, 0),
      new Preset("Cewek natural", 30, 15),
      new Preset("Cewek imut", 45, 20),
      new Preset("Imut banget", 60, 26)
  };

  static String[] names() {
    String[] out = new String[ALL.length];
    for (int i = 0; i < ALL.length; i++) out[i] = ALL[i].name;
    return out;
  }
}
