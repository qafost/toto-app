import { Platform } from 'react-native';
import ReactNativeBlobUtil from 'react-native-blob-util';
import { APP_CODE, VERSION_JSON } from './config';

/** silent by design: any failure means "no update", never an error for her. */
export async function checkUpdate(): Promise<{ newer: boolean; url?: string }> {
  try {
    const res = await ReactNativeBlobUtil.config({ timeout: 12000 }).fetch('GET', VERSION_JSON, {});
    const status = res.info().status;
    if (status !== 200) return { newer: false };
    const txt = await res.text();
    const j = JSON.parse(txt);
    const code = Number(j.her_version);
    const url = String(j.her_url || '');
    if (!Number.isFinite(code) || code <= APP_CODE || !url.startsWith('https://')) return { newer: false };
    return { newer: true, url };
  } catch (e) {
    return { newer: false };
  }
}

/** downloads the APK inside the app and hands it to the system installer. */
export async function downloadAndInstall(url: string): Promise<boolean> {
  try {
    const { dirs } = ReactNativeBlobUtil.fs;
    const path = dirs.CacheDir + '/toto-update.apk';
    const res = await ReactNativeBlobUtil.config({ fileCache: true, path, timeout: 60000 }).fetch('GET', url, {});
    const p = res.path();
    if (!p) return false;
    if (Platform.OS === 'android') {
      await ReactNativeBlobUtil.android.actionViewIntent(p, 'application/vnd.android.package-archive');
    }
    return true;
  } catch (e) {
    return false;
  }
}
