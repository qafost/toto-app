package com.toto.core;

public final class Cfg {
  // Channel: ntfy (free, no account). The topic is derived from the pairing code, never shipped.
  public static final String RELAY = "https://ntfy.sh";
  // Our own Cloudflare Worker: /chat (AI), /media (upload+serve). Key lives in the Worker, never in the APK.
  public static final String WORKER = "https://toto-api.qavento-ltd.workers.dev";
  public static final String APP_VERSION = "1.9j";
  public static final int APP_VERSION_CODE = 19;
  public static final String UPDATE_JSON = "https://github.com/qafost/toto-app/releases/download/updates/version.json";
  public static final String UPDATE_JSON_FALLBACK = "https://drive.google.com/uc?export=download&id=1tp-CzWnz7u8RhGVC-GcYi4_rAMdug7Xs";
  public static final String HIM = "محمد";
  public static final String HER = "توتو";
  private Cfg() {}
}
