# توتو — الـWorker (مجاني)

`worker.js` فيه تلات حاجات:
- `POST /chat` — بيكلم Gemini بالمفتاح اللي جوه الـWorker (مش جوه الـAPK).
- `POST /media?name=...` — بيرفع صورة/فيديو الستوري ويحفظه في KV.
- `GET /media/<name>` — بيرجّع الملف.

## خطوات النشر (من الداشبورد، مرة واحدة)
1. Cloudflare → Workers & Pages → Create → Worker → اسمّه `toto-api` → Deploy.
2. Edit code → امسح اللي موجود → الصق `worker.js` كله → Deploy.
3. Settings → Variables and Secrets → أضف **Secret** اسمه `GEMINI_KEY` = مفتاح Google AI Studio.
4. Storage & Databases → KV → Create namespace `toto-media` → ارجع للـWorker → Settings → Bindings → أضف KV binding: Variable name `MEDIA` → namespace `toto-media`.
5. (اختياري) Secret اسمه `TOTO_KEY_HASH` = hash الكود (SHA-256 hex). لو موجود، أي طلب من غير الهيدر بيترفض.

الرابط النهائي: `https://toto-api.<account>.workers.dev` — وهو نفسه اللي في `Cfg.WORKER` في الكود.
