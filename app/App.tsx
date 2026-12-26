import React, { useEffect, useState } from 'react';
import { View, Text, TextInput, Pressable, StyleSheet, StatusBar } from 'react-native';
import { SvgXml } from 'react-native-svg';
import { checkUpdate, downloadAndInstall } from './src/updater';
import { setupChannel, startPolling, cancelAll } from './src/notify';

const W = 360, H = 780;
const C = {
  ink: '#171233', ink2: '#5B5478', meta: '#8E87A8', accent: '#7C5CFF', deep: '#6A47EE',
  darkest: '#4B2FD6', hair: 'rgba(233,225,250,0.90)', card: 'rgba(255,255,255,0.62)',
};
const UTH = 'uthman', AL = (w: number) => 'alex' + w;

const HEARTS=[
  [10.0,40.0,56.7,-14.0,0.11],
  [301.7,31.7,70.0,16.0,0.09],
  [215.0,35.0,20.7,8.0,0.17],
  [83.3,78.3,18.0,-20.0,0.15],
  [253.3,85.0,28.0,-10.0,0.12],
  [20.0,110.0,15.3,24.0,0.18],
  [156.7,132.7,13.3,0.0,0.13],
  [333.3,100.0,36.7,12.0,0.08],
  [293.3,131.7,19.3,18.0,0.15],
  [50.0,140.0,24.0,-8.0,0.10],
  [110.0,325.0,18.7,-16.0,0.13],
  [233.3,320.0,15.3,10.0,0.18],
  [320.0,336.7,30.0,-6.0,0.10],
  [20.0,338.3,17.3,14.0,0.14],
  [83.3,496.7,21.3,-12.0,0.12],
  [186.7,501.7,14.0,20.0,0.18],
  [293.3,490.0,40.0,-18.0,0.08],
  [336.7,520.0,19.3,8.0,0.13],
  [40.0,506.7,14.7,16.0,0.15],
  [140.0,633.3,19.3,-14.0,0.12],
  [240.0,628.3,13.3,22.0,0.18],
  [316.7,643.3,28.7,6.0,0.09],
  [66.7,648.3,15.3,-6.0,0.14],
  [206.7,705.0,14.7,12.0,0.14],
  [100.0,716.7,11.3,-18.0,0.18],
  [290.0,706.7,23.3,-4.0,0.10]
];

const PIGEON_LETTER = '<svg viewBox="-16 0 416 400" width="416" height="416" xmlns="http://www.w3.org/2000/svg"><defs>\n<linearGradient id="pg" gradientUnits="userSpaceOnUse" x1="150" y1="100" x2="300" y2="340">\n <stop offset="0" stop-color="#E4DEFC"/><stop offset=".5" stop-color="#C9BCF5"/><stop offset="1" stop-color="#AD99EE"/></linearGradient>\n<linearGradient id="pw" gradientUnits="userSpaceOnUse" x1="190" y1="190" x2="300" y2="290">\n <stop offset="0" stop-color="#BCACF2"/><stop offset="1" stop-color="#A08AEA"/></linearGradient>\n<linearGradient id="lt" gradientUnits="userSpaceOnUse" x1="20" y1="100" x2="110" y2="180">\n <stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#F3EEFF"/></linearGradient>\n</defs>\n \n  <ellipse cx="214" cy="364" rx="120" ry="10" fill="#B9A7F1" opacity=".15"/>\n  <rect x="58" y="344" width="304" height="14" rx="7" fill="#E7DFFA"/>\n  <rect x="58" y="344" width="304" height="14" rx="7" fill="url(#pg)" opacity=".12"/>\n <g><path d="M300 238c44-2 80 16 94 42 5 9-4 15-13 10-30-16-56-22-72-21z" fill="#A893EC"/><path d="M300 266c40 2 72 20 86 44 5 10-6 15-15 9-26-15-50-21-66-22z" fill="#B4A2F0" opacity=".9"/><ellipse cx="222" cy="240" rx="104" ry="84" transform="rotate(-8 222 240)" fill="url(#pg)"/><ellipse cx="200" cy="284" rx="68" ry="44" transform="rotate(-8 200 284)" fill="#FFFFFF" opacity=".28"/><path d="M142 168c14 18 34 26 56 26v-40z" fill="url(#pg)"/><path d="M196 186c34-16 74-8 96 22 8 12 12 26 10 38-2 16-14 28-30 32-30 8-62-6-76-32-10-20-8-44 0-60z" fill="url(#pw)"/><path d="M214 208c22-6 44 2 56 20" stroke="#8E77E4" stroke-width="4" fill="none" opacity=".38" stroke-linecap="round"/><path d="M216 234c22-4 42 4 52 20" stroke="#8E77E4" stroke-width="4" fill="none" opacity=".30" stroke-linecap="round"/><path d="M222 260c20-2 36 4 44 16" stroke="#8E77E4" stroke-width="4" fill="none" opacity=".22" stroke-linecap="round"/></g>\n <circle cx="148" cy="128" r="48" fill="url(#pg)"/>\n <path d="M106 130c-14 1-28 6-36 11 8 6 22 11 36 13z" fill="#7C5CFF"/>\n  <path d="M106 130c-7 1-14 2-20 4" stroke="#FFFFFF" stroke-width="3" opacity=".30" fill="none" stroke-linecap="round"/><circle cx="127" cy="135" r="8" fill="#171233"/><circle cx="124" cy="132" r="2.7" fill="#FFFFFF" opacity=".95"/><path d="M204 314v28" stroke="#7C5CFF" stroke-width="9" stroke-linecap="round"/>\n  <path d="M244 318v24" stroke="#7C5CFF" stroke-width="9" stroke-linecap="round"/>\n  <path d="M204 340l-13 8M204 340l13 8M244 340l-12 7M244 340l12 7" stroke="#7C5CFF" stroke-width="7" stroke-linecap="round"/><g transform="rotate(-13 44 148)">\n   <rect x="-8" y="112" width="86" height="60" rx="8" fill="url(#lt)" stroke="#E9E1FA" stroke-width="2"/>\n   <path d="M0 122h70" stroke="#E9E1FA" stroke-width="3" stroke-linecap="round"/>\n   <path d="M0 136h48" stroke="#EDE7FB" stroke-width="3" stroke-linecap="round"/>\n   <path d="M0 150h58" stroke="#EDE7FB" stroke-width="3" stroke-linecap="round"/>\n   <circle cx="64" cy="160" r="11" fill="#7C5CFF" opacity=".92"/>\n   <circle cx="64" cy="160" r="4.5" fill="#FFFFFF" opacity=".5"/>\n  </g>\n</svg>';
const PIGEON_DOZE = '<svg viewBox="-16 0 416 400" width="416" height="416" xmlns="http://www.w3.org/2000/svg"><defs>\n<linearGradient id="pg" gradientUnits="userSpaceOnUse" x1="150" y1="100" x2="300" y2="340">\n <stop offset="0" stop-color="#E4DEFC"/><stop offset=".5" stop-color="#C9BCF5"/><stop offset="1" stop-color="#AD99EE"/></linearGradient>\n<linearGradient id="pw" gradientUnits="userSpaceOnUse" x1="190" y1="190" x2="300" y2="290">\n <stop offset="0" stop-color="#BCACF2"/><stop offset="1" stop-color="#A08AEA"/></linearGradient>\n<linearGradient id="lt" gradientUnits="userSpaceOnUse" x1="20" y1="100" x2="110" y2="180">\n <stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#F3EEFF"/></linearGradient>\n</defs>\n \n  <ellipse cx="214" cy="364" rx="120" ry="10" fill="#B9A7F1" opacity=".15"/>\n  <rect x="58" y="344" width="304" height="14" rx="7" fill="#E7DFFA"/>\n  <rect x="58" y="344" width="304" height="14" rx="7" fill="url(#pg)" opacity=".12"/>\n <g><path d="M300 238c44-2 80 16 94 42 5 9-4 15-13 10-30-16-56-22-72-21z" fill="#A893EC"/><path d="M300 266c40 2 72 20 86 44 5 10-6 15-15 9-26-15-50-21-66-22z" fill="#B4A2F0" opacity=".9"/><ellipse cx="222" cy="240" rx="104" ry="84" transform="rotate(-8 222 240)" fill="url(#pg)"/><ellipse cx="200" cy="284" rx="68" ry="44" transform="rotate(-8 200 284)" fill="#FFFFFF" opacity=".28"/><path d="M146 178c14 18 34 26 56 26v-40z" fill="url(#pg)"/><path d="M196 186c34-16 74-8 96 22 8 12 12 26 10 38-2 16-14 28-30 32-30 8-62-6-76-32-10-20-8-44 0-60z" fill="url(#pw)"/><path d="M214 208c22-6 44 2 56 20" stroke="#8E77E4" stroke-width="4" fill="none" opacity=".38" stroke-linecap="round"/><path d="M216 234c22-4 42 4 52 20" stroke="#8E77E4" stroke-width="4" fill="none" opacity=".30" stroke-linecap="round"/><path d="M222 260c20-2 36 4 44 16" stroke="#8E77E4" stroke-width="4" fill="none" opacity=".22" stroke-linecap="round"/></g>\n <circle cx="152" cy="138" r="48" fill="url(#pg)"/>\n <path d="M106 140c-14 1-28 6-36 11 8 6 22 11 36 13z" fill="#7C5CFF"/>\n  <path d="M106 140c-7 1-14 2-20 4" stroke="#FFFFFF" stroke-width="3" opacity=".30" fill="none" stroke-linecap="round"/><path d="M126 147c5 6 13 6 18 0" stroke="#171233" stroke-width="5" fill="none" stroke-linecap="round"/><path d="M122 139c3 3 7 3 10 0" stroke="#171233" stroke-width="4" fill="none" stroke-linecap="round" opacity=".55"/><path d="M204 314v28" stroke="#7C5CFF" stroke-width="9" stroke-linecap="round"/>\n  <path d="M244 318v24" stroke="#7C5CFF" stroke-width="9" stroke-linecap="round"/>\n  <path d="M204 340l-13 8M204 340l13 8M244 340l-12 7M244 340l12 7" stroke="#7C5CFF" stroke-width="7" stroke-linecap="round"/>\n</svg>';
const PIGEON_EMPTY = '<svg viewBox="-16 0 416 400" width="416" height="416" xmlns="http://www.w3.org/2000/svg"><defs>\n<linearGradient id="pg" gradientUnits="userSpaceOnUse" x1="150" y1="100" x2="300" y2="340">\n <stop offset="0" stop-color="#E4DEFC"/><stop offset=".5" stop-color="#C9BCF5"/><stop offset="1" stop-color="#AD99EE"/></linearGradient>\n<linearGradient id="pw" gradientUnits="userSpaceOnUse" x1="190" y1="190" x2="300" y2="290">\n <stop offset="0" stop-color="#BCACF2"/><stop offset="1" stop-color="#A08AEA"/></linearGradient>\n<linearGradient id="lt" gradientUnits="userSpaceOnUse" x1="20" y1="100" x2="110" y2="180">\n <stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#F3EEFF"/></linearGradient>\n</defs>\n \n  <ellipse cx="214" cy="364" rx="120" ry="10" fill="#B9A7F1" opacity=".15"/>\n  <rect x="58" y="344" width="304" height="14" rx="7" fill="#E7DFFA"/>\n  <rect x="58" y="344" width="304" height="14" rx="7" fill="url(#pg)" opacity=".12"/>\n <g><path d="M300 238c44-2 80 16 94 42 5 9-4 15-13 10-30-16-56-22-72-21z" fill="#A893EC"/><path d="M300 266c40 2 72 20 86 44 5 10-6 15-15 9-26-15-50-21-66-22z" fill="#B4A2F0" opacity=".9"/><ellipse cx="222" cy="240" rx="104" ry="84" transform="rotate(-8 222 240)" fill="url(#pg)"/><ellipse cx="200" cy="284" rx="68" ry="44" transform="rotate(-8 200 284)" fill="#FFFFFF" opacity=".28"/><path d="M142 168c14 18 34 26 56 26v-40z" fill="url(#pg)"/><path d="M196 186c34-16 74-8 96 22 8 12 12 26 10 38-2 16-14 28-30 32-30 8-62-6-76-32-10-20-8-44 0-60z" fill="url(#pw)"/><path d="M214 208c22-6 44 2 56 20" stroke="#8E77E4" stroke-width="4" fill="none" opacity=".38" stroke-linecap="round"/><path d="M216 234c22-4 42 4 52 20" stroke="#8E77E4" stroke-width="4" fill="none" opacity=".30" stroke-linecap="round"/><path d="M222 260c20-2 36 4 44 16" stroke="#8E77E4" stroke-width="4" fill="none" opacity=".22" stroke-linecap="round"/></g>\n <circle cx="148" cy="128" r="48" fill="url(#pg)"/>\n <path d="M106 130c-14 1-28 6-36 11 8 6 22 11 36 13z" fill="#7C5CFF"/>\n  <path d="M106 130c-7 1-14 2-20 4" stroke="#FFFFFF" stroke-width="3" opacity=".30" fill="none" stroke-linecap="round"/><circle cx="127" cy="135" r="8" fill="#171233"/><circle cx="124" cy="132" r="2.7" fill="#FFFFFF" opacity=".95"/><path d="M204 314v28" stroke="#7C5CFF" stroke-width="9" stroke-linecap="round"/>\n  <path d="M244 318v24" stroke="#7C5CFF" stroke-width="9" stroke-linecap="round"/>\n  <path d="M204 340l-13 8M204 340l13 8M244 340l-12 7M244 340l12 7" stroke="#7C5CFF" stroke-width="7" stroke-linecap="round"/>\n</svg>';

function Heart({ x, y, s, rot, op }: any) {
  return (
    <View style={{ position: 'absolute', left: x - s / 2, top: y - s / 2, width: s, height: s,
      transform: [{ rotate: rot + 'deg' }], opacity: op }}>
      <SvgXml width={s} height={s} xml={'<svg viewBox="0 0 100 100"><path d="M50 98 C6 63 0 27 23 11 C39 -1 50 10 50 22 C50 10 61 -1 77 11 C100 27 94 63 50 98Z" fill="none" stroke="#7C5CFF" stroke-width="6"/></svg>'} />
    </View>
  );
}

function Paper({ s }: any) {
  return (
    <View style={{ position: 'absolute', left: 0, top: 0, right: 0, bottom: 0 }}>
      <View style={[StyleSheet.absoluteFill, { backgroundColor: '#FCFAFF' }]} />
      <SvgXml width="100%" height="100%" xml={'<svg viewBox="0 0 360 780" preserveAspectRatio="none"><defs>' +
        '<linearGradient id="p" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FCFAFF"/><stop offset="0.52" stop-color="#FBF8FF"/><stop offset="1" stop-color="#F8F4FF"/></linearGradient>' +
        '<radialGradient id="g1" cx="0.94" cy="-0.08" r="0.66"><stop offset="0" stop-color="#7C5CFF" stop-opacity="0.16"/><stop offset="1" stop-color="#7C5CFF" stop-opacity="0"/></radialGradient>' +
        '<radialGradient id="g2" cx="-0.04" cy="0.22" r="0.7"><stop offset="0" stop-color="#A98BFF" stop-opacity="0.13"/><stop offset="1" stop-color="#A98BFF" stop-opacity="0"/></radialGradient>' +
        '<radialGradient id="g3" cx="0.5" cy="1.08" r="0.72"><stop offset="0" stop-color="#7C5CFF" stop-opacity="0.09"/><stop offset="1" stop-color="#7C5CFF" stop-opacity="0"/></radialGradient>' +
        '</defs><rect width="360" height="780" fill="url(#p)"/><rect width="360" height="780" fill="url(#g1)"/><rect width="360" height="780" fill="url(#g2)"/><rect width="360" height="780" fill="url(#g3)"/></svg>'} />
      {HEARTS.map((h: any, i: number) => <Heart key={i} x={h[0]} y={h[1]} s={h[2]} rot={h[3]} op={h[4]} />)}
    </View>
  );
}

function Btn({ label, onPress, style }: any) {
  return (
    <Pressable onPress={onPress} style={[{ position: 'absolute', left: 17.3, width: 325.3, height: 37.3,
      borderRadius: 10, alignItems: 'center', justifyContent: 'center', backgroundColor: C.darkest }, style]}>
      <Text style={{ color: '#fff', fontFamily: AL(700), fontSize: 12 }}>{label}</Text>
    </Pressable>
  );
}

function Pigeon({ xml, width, top }: any) {
  return (
    <View style={{ position: 'absolute', top, left: (W - width) / 2, width, height: width * (400 / 416) }}>
      <SvgXml width="100%" height="100%" xml={xml} />
    </View>
  );
}

export default function App() {
  const [screen, setScreen] = useState<'wait' | 'letter' | 'reply' | 'compose'>('wait');
  const [draft, setDraft] = useState('');
  const [update, setUpdate] = useState<string | null>(null);

  useEffect(() => {
    let alive = true;
    cancelAll();
    setupChannel().catch(() => {});
    startPolling(() => {});
    checkUpdate().then((r) => { if (alive && r.newer && r.url) setUpdate(r.url); }).catch(() => {});
    return () => { alive = false; };
  }, []);

  const body = (
    <View style={{ flex: 1 }}>
      {screen === 'wait' && (
        <>
          <Text style={s.eyebrow}>السبت ٢٦ ديسمبر</Text>
          <Text style={s.title}>الحمامة وصلت</Text>
          <Text style={s.sub}>في ورقة في بوقها.</Text>
          <Pigeon xml={PIGEON_LETTER} width={273} top={330} />
          <Pressable onPress={() => setScreen('letter')} style={s.pill}>
            <Text style={{ color: '#5A3CD7', fontFamily: AL(600), fontSize: 9.3 }}>دوسي عليها</Text>
          </Pressable>
        </>
      )}
      {screen === 'letter' && (
        <>
          <Text style={s.meta}>من محمد · وصلت ١٢:٤٠م</Text>
          <View style={s.letter}>
            <Text style={s.quote}>«صباح الخير يا توتو. النهاردة وأنا راجع فكرت فيكي، فسجلتلك حاجة صغيرة على السريع.»</Text>
            <View style={s.vrow}>
              <View style={s.vplay}><Text style={{ color: '#fff', fontSize: 14 }}>▶</Text></View>
              <View style={{ flex: 1, height: 32, marginLeft: 12, marginRight: 12, flexDirection: 'row', alignItems: 'center' }}>
                {Array.from({ length: 34 }).map((_, i) => (
                  <View key={i} style={{ width: 2.4, marginRight: 2.2, borderRadius: 2, height: 8 + ((i * 37) % 22), backgroundColor: i < 12 ? '#6A47EE' : '#CFC4F5' }} />
                ))}
              </View>
              <Text style={{ color: C.meta, fontFamily: AL(600), fontSize: 9.3 }}>0:24</Text>
            </View>
          </View>
          <Pigeon xml={PIGEON_DOZE} width={200} top={400} />
          <Btn label="ردّي عليه" onPress={() => setScreen('reply')} style={{ top: 728 }} />
        </>
      )}
      {screen === 'reply' && (
        <>
          <Text style={s.eyebrow}>ردّك</Text>
          <Text style={[s.title, { fontSize: 33.3 }]}>اكتبيله</Text>
          <View style={s.write}>
            <TextInput value={draft} onChangeText={setDraft} multiline placeholder="هيوصلك مع الحمامة على طول…"
              placeholderTextColor="#8B81B4" style={s.input} textAlign="right" />
          </View>
          <View style={s.chips}>
            <View style={s.chip}><Text style={s.chipT}>صورة</Text></View>
            <View style={s.chip}><Text style={s.chipT}>أو سجّلي صوتك</Text></View>
          </View>
          <Text style={[s.meta, { left: 0, width: W, textAlign: 'center', top: 594.2 }]}>الحمامة مستنية ردك</Text>
          <Pigeon xml={PIGEON_EMPTY} width={200} top={330} />
          <Btn label="ابعتيها مع الحمامة" onPress={() => setScreen('wait')} style={{ top: 728 }} />
        </>
      )}
      {screen === 'compose' && (
        <>
          <Text style={s.eyebrow}>من محمد</Text>
          <Text style={s.title}>اكتب حاجة</Text>
          <View style={s.write}>
            <TextInput value={draft} onChangeText={setDraft} multiline placeholder="اكتب اللي في دماغك…"
              placeholderTextColor="#8B81B4" style={s.input} textAlign="right" />
          </View>
          <View style={s.chips}>
            <View style={s.chip}><Text style={s.chipT}>سجّل صوت</Text></View>
            <View style={s.chip}><Text style={s.chipT}>صورة</Text></View>
            <View style={[s.chip, { width: 107.6 }]}><Text style={s.chipT}>وقّتها بعدين</Text></View>
          </View>
          <Pigeon xml={PIGEON_LETTER} width={200} top={400} />
          <Btn label="ابعت الحمامة" onPress={() => { setDraft(''); setScreen('wait'); }} style={{ top: 728 }} />
        </>
      )}
    </View>
  );

  return (
    <View style={{ flex: 1, backgroundColor: '#FCFAFF' }}>
      <StatusBar barStyle="dark-content" backgroundColor="transparent" translucent />
      <View style={{ width: W, height: H }}>
        <Paper />
        {body}
        {update ? (
          <Pressable onPress={() => downloadAndInstall(update)} style={s.updatePill}>
            <Text style={{ color: '#5A3CD7', fontFamily: AL(600), fontSize: 9.7 }}>في نسخة جديدة · تحديث</Text>
          </Pressable>
        ) : null}
      </View>
    </View>
  );
}

const s = StyleSheet.create({
  eyebrow: { position: 'absolute', left: 17.3, width: 325.3, top: 31.3, textAlign: 'right', color: C.meta, fontFamily: AL(500), fontSize: 11 },
  title: { position: 'absolute', left: 17.3, width: 325.3, top: 45, textAlign: 'right', color: '#151031', fontFamily: UTH, fontSize: 37.3 },
  sub: { position: 'absolute', left: 17.3, width: 325.3, top: 102.8, textAlign: 'right', color: '#5A5377', fontFamily: AL(400), fontSize: 11 },
  meta: { position: 'absolute', left: 17.3, width: 325.3, top: 31.3, textAlign: 'right', color: C.meta, fontFamily: AL(500), fontSize: 11 },
  pill: { position: 'absolute', left: 144.6, top: 743.7, width: 70.8, height: 19, borderRadius: 5.3, backgroundColor: 'rgba(244,239,255,0.95)', alignItems: 'center', justifyContent: 'center' },
  letter: { position: 'absolute', left: 15.8, top: 54.8, width: 328.3, height: 198.1, borderRadius: 13.3, backgroundColor: '#FFFFFF' },
  quote: { position: 'absolute', left: 18.7, top: 22.6, width: 290, color: '#21193B', fontFamily: AL(400), fontSize: 16, lineHeight: 26, textAlign: 'right' },
  vrow: { position: 'absolute', left: 20.3, top: 120.3, width: 289.5, height: 59.9, borderRadius: 11.3, backgroundColor: 'rgba(246,242,255,0.90)', flexDirection: 'row', alignItems: 'center', paddingLeft: 10, paddingRight: 10 },
  vplay: { width: 39.3, height: 39.3, borderRadius: 19.65, backgroundColor: C.accent, alignItems: 'center', justifyContent: 'center' },
  write: { position: 'absolute', left: 17.3, top: 100.3, width: 325.3, height: 133.3, borderRadius: 13.3, backgroundColor: 'rgba(255,255,255,0.80)' },
  input: { flex: 1, margin: 15, color: C.ink, fontFamily: AL(400), fontSize: 13.3 },
  chips: { position: 'absolute', left: 17.3, top: 241.7, width: 325.3, height: 24, flexDirection: 'row-reverse', justifyContent: 'flex-start' },
  chip: { height: 24, borderRadius: 7.3, backgroundColor: 'rgba(244,239,255,0.95)', paddingHorizontal: 14, alignItems: 'center', justifyContent: 'center', marginLeft: 6 },
  chipT: { color: '#5A3CD7', fontFamily: AL(600), fontSize: 9.7 },
  updatePill: { position: 'absolute', left: 100, width: 160, top: 712, height: 20, borderRadius: 5.3, backgroundColor: 'rgba(244,239,255,0.95)', alignItems: 'center', justifyContent: 'center' },
});
