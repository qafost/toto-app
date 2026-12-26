import notifee, { AndroidImportance, AndroidStyle } from '@notifee/react-native';
import { NTFY, TOPIC, APP_NAME } from './config';

const seen = new Set<string>();

export async function setupChannel() {
  await notifee.requestPermission();
  await notifee.createChannel({ id: 'pigeon', name: 'الحمامة', importance: AndroidImportance.HIGH });
}

/** one notification per message id; the id IS the message id, so a repeat never re-alerts. */
export async function notifyMessage(id: string, title: string, body: string) {
  if (seen.has(id)) return;
  seen.add(id);
  await notifee.displayNotification({
    id,
    title: title || APP_NAME,
    body,
    android: {
      channelId: 'pigeon',
      smallIcon: 'ic_notif_pigeon',
      color: '#7C5CFF',
      pressAction: { id: 'default', launchActivity: 'default' },
      onlyAlertOnce: true,
      showTimestamp: true,
      timestamp: Date.now(),
      style: { type: AndroidStyle.BIGTEXT, text: body },
    },
  });
}

export async function cancelAll() {
  await notifee.cancelAllNotifications();
}

let timer: any = null;
/** free path: the existing ntfy topic, rendered locally so we control the look. */
export function startPolling(onNew: (id: string, text: string) => void) {
  if (timer) return;
  const url = `${NTFY}/${TOPIC}/json?poll=1&since=30s`;
  const tick = async () => {
    try {
      const r = await fetch(url);
      if (!r.ok) return;
      const t = await r.text();
      t.split('\n').filter(Boolean).forEach((line) => {
        try {
          const ev = JSON.parse(line);
          if (ev.event !== 'message') return;
          const id = String(ev.id || '');
          if (!id || seen.has(id)) return;
          const text = String(ev.message || '');
          const msg = (() => { try { const p = JSON.parse(text); return p.text || p.caption || ''; } catch { return text; } })();
          notifyMessage(id, APP_NAME, msg || 'الحمامة وصلت');
          onNew(id, msg);
        } catch {}
      });
    } catch {}
  };
  tick();
  timer = setInterval(tick, 60000);
}

export function stopPolling() {
  if (timer) { clearInterval(timer); timer = null; }
}
