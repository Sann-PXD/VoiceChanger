package com.imut.voice;

import android.content.Context;
import android.media.*;
import android.os.Looper;
import java.lang.reflect.Method;

/** Mikrofon virtual lewat AudioPolicy (API tersembunyi). */
final class MicInjector {
  private final Object policy;
  private final AudioTrack track;

  MicInjector(Context ctx) throws Exception {
    Class<?> ruleC = cls("AudioMixingRule"), ruleB = cls("AudioMixingRule$Builder");
    Class<?> mixC = cls("AudioMix"), mixB = cls("AudioMix$Builder");
    Class<?> polC = cls("AudioPolicy"), polB = cls("AudioPolicy$Builder");

    Object rb = ruleB.getConstructor().newInstance();
    try { ruleB.getMethod("setTargetMixRole", int.class).invoke(rb, 1); }
    catch (NoSuchMethodException ignored) {}
    for (int source : new int[]{0, 1, 5, 6, 7, 10}) {
      AudioAttributes.Builder a = new AudioAttributes.Builder();
      AudioAttributes.Builder.class.getMethod("setCapturePreset", int.class).invoke(a, source);
      ruleB.getMethod("addMixRule", int.class, Object.class).invoke(rb, 2, a.build());
    }
    Object mb = mixB.getConstructor(ruleC).newInstance(ruleB.getMethod("build").invoke(rb));
    mixB.getMethod("setFormat", AudioFormat.class).invoke(mb, format(AudioFormat.CHANNEL_OUT_MONO));
    mixB.getMethod("setRouteFlags", int.class).invoke(mb, 2);
    Object mix = mixB.getMethod("build").invoke(mb);

    Object pb = polB.getConstructor(Context.class).newInstance(ctx);
    polB.getMethod("addMix", mixC).invoke(pb, mix);
    polB.getMethod("setLooper", Looper.class).invoke(pb, Looper.getMainLooper());
    policy = polB.getMethod("build").invoke(pb);

    Method register = AudioManager.class.getDeclaredMethod("registerAudioPolicyStatic", polC);
    register.setAccessible(true);
    int result = (int) register.invoke(null, policy);
    if (result != 0) throw new IllegalStateException("registerAudioPolicy = " + result);
    track = (AudioTrack) polC.getMethod("createAudioTrackSource", mixC).invoke(policy, mix);
    track.play();
  }

  void write(short[] data, int length) { track.write(data, 0, length); }

  void close() {
    track.release();
    try {
      Method un = AudioManager.class.getDeclaredMethod("unregisterAudioPolicyAsyncStatic", policy.getClass());
      un.setAccessible(true);
      un.invoke(null, policy);
    } catch (Exception e) { android.util.Log.e("VoiceChanger", "unregister", e); }
  }

  static AudioFormat format(int channel) {
    return new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .setSampleRate(VoiceService.RATE).setChannelMask(channel).build();
  }

  private static Class<?> cls(String name) throws ClassNotFoundException {
    return Class.forName("android.media.audiopolicy." + name);
  }
}
