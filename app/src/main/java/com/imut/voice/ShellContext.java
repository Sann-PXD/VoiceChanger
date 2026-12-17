package com.imut.voice;

import android.content.*;
import android.os.Looper;

final class ShellContext {
  static Context create() throws Exception {
    if (Looper.getMainLooper() == null) Looper.prepareMainLooper();
    Class<?> at = Class.forName("android.app.ActivityThread");
    Object thread = at.getMethod("currentActivityThread").invoke(null);
    if (thread == null) thread = at.getMethod("systemMain").invoke(null);
    Context base = (Context) at.getMethod("getSystemContext").invoke(thread);
    return new ContextWrapper(base) {
      @Override public String getPackageName() { return "com.android.shell"; }
      public String getOpPackageName() { return "com.android.shell"; }
      @Override public Context getApplicationContext() { return this; }
      @Override public AttributionSource getAttributionSource() {
        return new AttributionSource.Builder(2000).setPackageName("com.android.shell").build();
      }
    };
  }
}
