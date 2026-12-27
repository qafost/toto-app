// توتو — Cloudflare Worker: /chat (AI) + /media (story media). Free plan only.
// Secrets (Settings → Variables and Secrets): GEMINI_KEY, TOTO_KEY_HASH
// KV binding: MEDIA  (namespace "toto-media")

const MODEL = 'gemini-2.0-flash';
const SYSTEM = `أنتِ «توتو»، مساعدة شخصية في تطبيق صغير. بتتكلمي مصري، بنت، دافية، جُمل قصيرة.
- ردودك قصيرة: سطر أو سطرين، من غير مقدمات ولا شرح زيادة.
- بتنظّمي يومها ومواعيدها وبتفكّريها، وبتسألي سؤال واحد بس لو محتاجة تعرفي حاجة.
- متقوليش إنك نموذج أو شركة. إنتي توتو.
- مفيش حاجة عن تليفونها بتطلع برا المحادثة دي.`;

function json(o, code) {
  return new Response(JSON.stringify(o), {
    status: code || 200,
    headers: { 'content-type': 'application/json; charset=utf-8', 'access-control-allow-origin': '*' },
  });
}

async function auth(req, env) {
  const k = req.headers.get('X-Toto-Key') || '';
  if (!env.TOTO_KEY_HASH) return true; // not configured yet: open, so setup can be tested
  return k === env.TOTO_KEY_HASH;
}

export default {
  async fetch(req, env) {
    const url = new URL(req.url);
    const path = url.pathname;

    if (req.method === 'OPTIONS') {
      return new Response(null, { headers: {
        'access-control-allow-origin': '*',
        'access-control-allow-headers': 'content-type,x-toto-key',
        'access-control-allow-methods': 'GET,POST,OPTIONS' } });
    }

    if (path === '/chat' && req.method === 'POST') {
      if (!(await auth(req, env))) return json({ reply: 'مش مسموح.' }, 403);
      if (!env.GEMINI_KEY) {
        return json({ reply: 'لسه مش موصولة بالعقل بتاعي. محمد لسه بيظبط المفتاح، جرّبي بعد شوية.' });
      }
      let msgs = [];
      try { const b = await req.json(); msgs = b.messages || []; } catch (e) {}
      const contents = msgs.slice(-12).map((m) => ({
        role: m.role === 'assistant' ? 'model' : 'user',
        parts: [{ text: String(m.content || '') }],
      }));
      try {
        const r = await fetch('https://generativelanguage.googleapis.com/v1beta/models/' + MODEL + ':generateContent?key=' + env.GEMINI_KEY, {
          method: 'POST',
          headers: { 'content-type': 'application/json' },
          body: JSON.stringify({
            system_instruction: { parts: [{ text: SYSTEM }] },
            contents,
            generationConfig: { temperature: 0.8, maxOutputTokens: 220 },
          }),
        });
        if (!r.ok) return json({ reply: 'مش قادرة أفكر دلوقتي، جرّبي تاني بعد شوية.' });
        const j = await r.json();
        const parts = (((j.candidates || [])[0] || {}).content || {}).parts || [];
        const text = parts.map((p) => p.text || '').join('').trim();
        return json({ reply: text || 'مش سامعاكي كويس، قوليلي تاني.' });
      } catch (e) {
        return json({ reply: 'النت فصل شوية. جرّبي تاني.' });
      }
    }

    if (path === '/media' && req.method === 'POST') {
      if (!(await auth(req, env))) return json({ error: 'forbidden' }, 403);
      if (!env.MEDIA) return json({ error: 'no kv' }, 500);
      const name = (url.searchParams.get('name') || ('m-' + Date.now())).replace(/[^a-zA-Z0-9._-]/g, '');
      const body = await req.arrayBuffer();
      if (body.byteLength > 24 * 1024 * 1024) return json({ error: 'too big' }, 413);
      await env.MEDIA.put(name, body, { metadata: { type: req.headers.get('content-type') || 'application/octet-stream' } });
      return json({ url: url.origin + '/media/' + name });
    }

    if (path.startsWith('/media/') && req.method === 'GET') {
      if (!env.MEDIA) return new Response('no kv', { status: 500 });
      const name = path.slice('/media/'.length).replace(/[^a-zA-Z0-9._-]/g, '');
      const obj = await env.MEDIA.getWithMetadata(name, { type: 'arrayBuffer' });
      if (!obj || !obj.value) return new Response('not found', { status: 404 });
      const type = (obj.metadata && obj.metadata.type) || 'application/octet-stream';
      return new Response(obj.value, { headers: { 'content-type': type, 'cache-control': 'public, max-age=86400' } });
    }

    if (path === '/') return json({ ok: true, app: 'toto' });
    return new Response('not found', { status: 404 });
  },
};
