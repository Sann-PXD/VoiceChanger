package com.imut.voice;

import android.content.Context;
import android.content.SharedPreferences;

final class Settings {
  private static final int[] DEFAULTS = {40, 18, 120, 150};
  private final SharedPreferences prefs;

  Settings(Context c) { prefs = c.getSharedPreferences("voice", Context.MODE_PRIVATE); }
  int get(int i) { return prefs.getInt("bar" + i, DEFAULTS[i]); }
  void put(int i, int value) { prefs.edit().putInt("bar" + i, value).apply(); }
}
