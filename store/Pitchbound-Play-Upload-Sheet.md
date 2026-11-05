# Pitchbound: Football Career — Google Play upload sheet (everything in one place)

> Folder: `D:\MyProjects\games\pitchbound\PLAY-UPLOAD\` · Prepared Nov 5, 2026 · Version 0.1.1 (versionCode 2)
> Package `online.vibeskill.footballcareer` (set by the owner) · launcher name on the phone: Pitchbound
> Signed bundle: `5-release-aab/pitchbound-0.1.1-2.aab` · phone test copy: `5-release-aab/pitchbound-0.1.1-2-TEST-phone-install.apk` (real ads; sideload, play, uninstall before installing from Play)
> Builds come from GitHub Actions (`ismaaafir/pitchbound` → Actions → "Build Android release" → Run workflow, set version code/name) and land in GitHub Releases.

Copy each block into Play Console in the order of the left menu. Character counts are checked.

---------------------------------------------------------------------
## 1. Create app
| Field | Value |
|---|---|
| App name | Pitchbound: Football Career |
| Default language | English (United States) – en-US |
| App or game | **Game** |
| Free or paid | Free |
| Package name (comes from the AAB) | online.vibeskill.footballcareer |
| Developer account | Vibeskill LLC |

---------------------------------------------------------------------
## 2. Main store listing — see the full text blocks in section 7 (English first)

### Graphics (files in this folder)
| Play field | File | Size |
|---|---|---|
| App icon | 1-graphics/icon-512.png (teen striker mid-kick under floodlights; art made in Leonardo.ai) | 512×512, 32-bit PNG |
| Feature graphic | 1-graphics/feature-graphic-1024x500.png (one per language in `7-translations/<lang>/`) | 1024×500 |
| Phone screenshots | 2-screenshots-phone/01 … 08 (upload in this order) | 1080×1920 (9:16) |
| 7-inch tablet screenshots | 3-screenshots-tablet-7in/01 … 08 | 1080×1920 (9:16) |
| 10-inch tablet screenshots | 4-screenshots-tablet-10in/01 … 08 | 1440×2560 (9:16) |
| Video | none yet (optional) | — |

Studio-style set, 8 per size and language. Slide 01 is key art (logo, teen striker, three selling points); slides 02–08 are real captures from the release candidate, played by the automated emulator test, in a phone frame over a floodlit stadium with a big two-line headline and an amber callout. The ad-reward button shows its normal "watch a video" look (tests run without an ad SDK, so it was repainted to match the app's own ready state). Order tells the story: 1 Your choices. Your career. · 2 See the price before you choose · 3 Take the decisive shot · 4 Win the big games · 5 Earn your dream transfer · 6 Build a legend · 7 Climb four divisions · 8 Train. Upgrade. Rise. Translated slides (pt-BR, es-419, tr-TR) are in `7-translations/<lang>/phone`, `tablet-7in`, `tablet-10in`.

**After launch, store listing experiments:** 1) icon: current vs a closer crop of the face; 2) first screenshot: key art (current) vs key-moment pitch, 50/50.

---------------------------------------------------------------------
## 3. Store settings
| Field | Value |
|---|---|
| App category | **Game → Sports** |
| Tags (up to 5) | Sports · Simulation · Football / Soccer · Career · Single player (whichever of these Play offers) |
| Email | admin@vibeskill.online |
| Website | https://vibeskill.online |
| Phone | leave empty |
| External marketing | On |

The **Website** must be exactly `https://vibeskill.online` so AdMob can verify https://vibeskill.online/app-ads.txt (already live; same publisher ID pub-5310224633216220).

---------------------------------------------------------------------
## 4. App content (Policy → App content)
### Privacy policy
`https://vibeskill.online/apps/pitchbound/privacy` (**live**, published Nov 5, 2026 from the `ismaaafir/vibeskill` repo: `public/apps/pitchbound/privacy.html`)

### App access
All functionality is available without special access (no login).

### Ads
**Yes, my app contains ads.**

### Content rating (IARC questionnaire)
- Email: admin@vibeskill.online · Category: **Game**
- Violence (incl. cartoon/fantasy): **No** (football tackles only) · Blood, sexual content, profanity, drugs, alcohol, tobacco, gambling, horror/fear: **No** to all
- Simulated gambling: **No** (no betting, no paid random items; odds shown are your shot chances)
- Users can interact or exchange content: **No** · Shares user location: **No** · Digital purchases: **No** · Unrestricted internet/web browser: **No**
- Expected result: Everyone / PEGI 3 / USK 0 (the rating is about content; the target audience above is still 13+)

### Target audience and content
- Target age groups: **13–15: yes** · **16–17: yes** · **18+: yes** (5 & under, 6–8, 9–12: **no**) → the app is **not** in the Families program (owner decision, Nov 5, 2026: 13+ only).
- "Could your store listing unintentionally appeal to children?" → **No**: a football career simulator about contracts, transfers and wages, written for teens and adults; no child-oriented characters. (Google may still review this because of the cartoon art; if it asks, answer that the content is aimed at 13+.)
- What the build does for a 13+ audience: no age screen; ads are not child-directed, max ad content rating **T**, personalised only with consent (UMP form in the EEA/UK/CH); only Google Mobile Ads; no chat, accounts, purchases, user content or precise location; no links leave the app.
- Interstitials never at launch or exit, never during a match or decision, never in the first 2 minutes of the first session, at most one every 3 game weeks and 90 s apart; reward videos are always optional and the game never needs them.

### Data safety
Does your app collect or share any of the required user data types? **Yes**
Is all collected data encrypted in transit? **Yes**
Do you provide a way for users to request that their data is deleted? **No** (no accounts; local data is removed on uninstall; ad data is handled by Google)

Data types (all collected by the Google Mobile Ads SDK; the game's own code keeps the career on the device):
| Data type | Collected | Shared | Processed ephemerally | Required/optional | Purposes |
|---|---|---|---|---|---|
| Location → Approximate location (from IP) | Yes | Yes | No | Required | Advertising or marketing; Fraud prevention, security & compliance |
| App activity → App interactions | Yes | Yes | No | Required | Advertising or marketing; Analytics |
| App info and performance → Crash logs, Diagnostics | Yes | Yes | No | Required | Analytics; Fraud prevention, security & compliance |
| Device or other IDs | Yes | Yes | No | Required | Advertising or marketing; Analytics; Fraud prevention, security & compliance |
Not collected: personal info, financial info, health, messages, photos/videos, audio, files, calendar, contacts, web browsing, precise location.

### Advertising ID
Does your app use advertising ID? **Yes** → purposes: **Advertising or marketing**, **Analytics**, **Fraud prevention, security and compliance**. 

### Other declarations
Government app: No · Financial features: None · Health: No · News app: No · Foreground services: none · Accessibility service: not used · Exact alarms: not used.

---------------------------------------------------------------------
## 5. AdMob (done Nov 5, 2026)
- AdMob app **"Pitchbound: Football Career"** (Android), app ID `ca-app-pub-5310224633216220~4889793113`, already in the release build.
- Units: Rewarded `ca-app-pub-5310224633216220/3277328544` ("Pitchbound - Rewarded (bonus, retake, fitness, offer)", reward 1 × Reward; the game decides the actual reward) · Interstitial `ca-app-pub-5310224633216220/7324384767` ("Pitchbound - Interstitial (between weeks)").
- Debug builds and the emulator tests use Google's test ads only.
- Audience 13+: requests are not child-directed, max rating T. Leave the app-level AdMob "child-directed" setting **off**.
- Still to do in AdMob: **Privacy & messaging** → create the GDPR (EEA/UK/CH) and US states messages for Pitchbound with the privacy URL above, and publish them (the UMP form is wired in). After the app is live: AdMob → Apps → Pitchbound → **link to the Play listing**, then app-ads.txt → "Check for updates". Blocking controls: block Dating, Gambling, Alcohol, Politics, Religion if not already blocked account-wide.

---------------------------------------------------------------------
## 6. Release
- Play App Signing: **Use Google-generated key** (recommended). The AAB is signed with the new Pitchbound upload key (`D:\MyProjects\games\pitchbound-signing`, back that folder up).
- App bundle: `5-release-aab/pitchbound-0.1.1-2.aab`
- Release name: `0.1.1 (2)`
- Release notes:
```
<en-US>
Welcome to Pitchbound! Start at 17 in the fourth division, train every week, take the decisive shot, win promotions and earn your dream transfer.
</en-US>
```
- Countries: all available countries.

---------------------------------------------------------------------
## 7. Store listing text (English + translations: Main store listing → Manage translations → Add your own)
Upload the matching feature graphic and screenshots from `7-translations/<lang>/` for each language. Keyword research behind these texts: `docs/04-store-listing.md` in the repo.

## English (United States) – en-US

**App name** (27/30)
```
Pitchbound: Football Career
```

**Short description** (77/80)
```
Soccer player career simulator: train, take the big shot, earn your transfer.
```

**Full description** (2609/4000)
```
Pitchbound is a football career simulator where you are the player, not the manager. You're 17, three clubs from the fourth division want you, and every week you decide how to train, how to answer, and which shot to take.

⚽ PLAY THE MOMENT THAT DECIDES THE MATCH
When the ball falls to you, the match stops. One-on-one with the keeper, a strike from the edge of the box, a free kick, a header from a corner, or a last-ditch tackle. Pick your move and see your exact odds first: they come from your own skills, so the better you train, the more you score.

🏃 TRAIN LIKE A PRO
Six skills to build: pace, shooting, passing, dribbling, defending and physical. Each week choose a training session, rest to recover fitness, or do sponsor work for extra coins. Strikers, wingers, midfielders and defenders all grow differently.

🎙️ EVERY CHOICE HAS A PRICE
Reporters, your agent, the captain, scouts, sponsors and your family all want a word. You see what each answer does to your morale, reputation, fitness and club interest before you choose. No hidden tricks.

📈 PROMOTIONS, TRANSFERS AND YOUR BIG MOVE
Four divisions, 24 clubs, promotion and relegation every season. When the summer transfer window opens, compare offers by wage, squad role and signing bonus, sign a renewal, or move up to a bigger club. The season-end screen tells you exactly what the next division is looking for.

💰 UPGRADE YOUR PLAYER
Spend your wages and match bonuses on permanent skill upgrades, or hire a personal trainer, a physio and an agent to speed up your career.

🏆 BUILD A LEGACY
Player card, full career history, league tables and honours: league champions, player of the season, record goal-scoring seasons. Play 18 seasons, from age 17 to 34, then retire into your hall of fame and start the next football story.

✨ FEATURES
• Football career mode from the bottom division to the top
• Decisive key moments with visible odds in every match
• 18 career events with consequences shown before you decide
• Transfer window with offers, wages, squad roles and renewals
• Four positions: striker, winger, midfielder or defender
• Upgrades, staff, player card, career stats and hall of fame
• Quick weekly turns that fit a short break
• Optional reward videos: double your match bonus, retake a missed shot, recover fitness or get an extra transfer offer

If you enjoy soccer career games, football life simulators or playing as one footballer instead of running a club, Pitchbound is built for you.

All clubs and players are fictional. Pitchbound is free to play and supported by ads. An internet connection is required to play.
```

**Screenshot headlines** (baked into the images, in upload order)

- 01 Key art: **YOUR CHOICES. YOUR CAREER.**
- 02 Career event with previewed effects: **SEE THE PRICE BEFORE YOU CHOOSE**
- 03 Key moment pitch with odds: **TAKE THE DECISIVE SHOT**
- 04 Match result scoreboard: **WIN THE BIG GAMES**
- 05 Season end + transfer offers: **EARN YOUR DREAM TRANSFER**
- 06 Player card / career history: **BUILD A LEGEND**
- 07 League table: **CLIMB FOUR DIVISIONS**
- 08 Upgrades: **TRAIN. UPGRADE. RISE.**


---

## Portuguese (Brazil) – pt-BR

**App name** (30/30)
```
Pitchbound Carreira no Futebol
```

**Short description** (80/80)
```
Simulador de carreira no futebol: treine, decida o lance e ganhe a transferência
```

**Full description** (2284/4000)
```
Pitchbound é um simulador de carreira de futebol em que você é o jogador, não o técnico. Você tem 17 anos, três clubes da quarta divisão querem você, e toda semana você decide como treinar, o que responder e qual chute dar.

⚽ JOGUE O LANCE QUE DECIDE A PARTIDA
Quando a bola sobra para você, a partida para. Cara a cara com o goleiro, chute da entrada da área, falta, cabeçada no escanteio ou um carrinho salvador. Escolha a jogada e veja suas chances antes: elas vêm das suas próprias habilidades, então quanto mais você treina, mais gols marca.

🏃 TREINE COMO UM PROFISSIONAL
Seis habilidades: velocidade, finalização, passe, drible, defesa e físico. Toda semana escolha um treino, descanse para recuperar o físico ou faça um trabalho com patrocinador para ganhar moedas. Atacantes, pontas, meias e zagueiros evoluem de jeitos diferentes.

🎙️ TODA ESCOLHA TEM UM PREÇO
Repórteres, seu empresário, o capitão, olheiros, patrocinadores e sua família querem falar com você. Você vê o que cada resposta muda na moral, reputação, físico e interesse dos clubes antes de escolher.

📈 ACESSOS, TRANSFERÊNCIAS E A GRANDE CHANCE
Quatro divisões, 24 clubes, acesso e rebaixamento em toda temporada. Na janela de transferências, compare propostas por salário, papel no elenco e luvas, renove o contrato ou vá para um clube maior.

💰 EVOLUA SEU JOGADOR
Use salários e bônus de partida em melhorias permanentes, ou contrate personal trainer, fisioterapeuta e empresário.

🏆 CONSTRUA SEU LEGADO
Cartão do jogador, histórico completo, tabelas e títulos: campeão da liga, craque da temporada, temporadas artilheiras. Jogue 18 temporadas, dos 17 aos 34 anos, e entre para o seu hall da fama.

✨ RECURSOS
• Modo carreira de futebol da última divisão até o topo
• Lances decisivos com chances visíveis em toda partida
• 18 eventos de carreira com consequências mostradas antes
• Janela de transferências com propostas, salários e renovações
• Quatro posições: atacante, ponta, meia ou zagueiro
• Melhorias, equipe, cartão do jogador e hall da fama
• Vídeos opcionais com recompensa: dobre o bônus, cobre de novo o chute perdido, recupere o físico ou ganhe uma proposta extra

Todos os clubes e jogadores são fictícios. Pitchbound é grátis e tem anúncios. É necessária conexão com a internet para jogar.
```

**Screenshot headlines** (baked into the images, in upload order)

- 01 Key art: **SUAS ESCOLHAS. SUA CARREIRA.**
- 02 Career event with previewed effects: **VEJA O PREÇO ANTES DE ESCOLHER**
- 03 Key moment pitch with odds: **DECIDA O LANCE**
- 04 Match result scoreboard: **VENÇA OS JOGOS GRANDES**
- 05 Season end + transfer offers: **CONQUISTE A GRANDE TRANSFERÊNCIA**
- 06 Player card / career history: **VIRE UMA LENDA**
- 07 League table: **SUBA QUATRO DIVISÕES**
- 08 Upgrades: **TREINE. EVOLUA. BRILHE.**


---

## Spanish (Latin America) – es-419

**App name** (29/30)
```
Pitchbound: Carrera de Fútbol
```

**Short description** (79/80)
```
Simulador de carrera de futbolista: entrena, define la jugada y gana tu fichaje
```

**Full description** (2364/4000)
```
Pitchbound es un simulador de carrera de fútbol en el que eres el jugador, no el entrenador. Tienes 17 años, tres clubes de cuarta división te quieren, y cada semana decides cómo entrenar, qué responder y qué tiro hacer.

⚽ JUEGA LA JUGADA QUE DECIDE EL PARTIDO
Cuando el balón te llega, el partido se detiene. Mano a mano con el portero, disparo desde fuera del área, tiro libre, cabezazo en un córner o una barrida salvadora. Elige tu jugada y ve tus probabilidades antes: dependen de tus propias habilidades, así que cuanto más entrenas, más goles marcas.

🏃 ENTRENA COMO PROFESIONAL
Seis habilidades: velocidad, tiro, pase, regate, defensa y físico. Cada semana elige un entrenamiento, descansa para recuperar el físico o trabaja con patrocinadores para ganar monedas. Delanteros, extremos, mediocampistas y defensas evolucionan de forma distinta.

🎙️ CADA DECISIÓN TIENE UN PRECIO
Periodistas, tu representante, el capitán, ojeadores, patrocinadores y tu familia quieren hablar contigo. Ves lo que cada respuesta cambia en tu moral, reputación, físico e interés de los clubes antes de elegir.

📈 ASCENSOS, FICHAJES Y TU GRAN SALTO
Cuatro divisiones, 24 clubes, ascensos y descensos cada temporada. En el mercado de fichajes compara ofertas por salario, rol en la plantilla y prima de fichaje, renueva o da el salto a un club más grande.

💰 MEJORA A TU JUGADOR
Invierte salarios y primas en mejoras permanentes, o contrata un entrenador personal, un fisioterapeuta y un representante.

🏆 CONSTRUYE TU LEGADO
Carta de jugador, historial completo, tablas y títulos: campeón de liga, jugador de la temporada, temporadas goleadoras. Juega 18 temporadas, de los 17 a los 34 años, y entra en tu salón de la fama.

✨ CARACTERÍSTICAS
• Modo carrera de fútbol desde la última división hasta la cima
• Jugadas decisivas con probabilidades visibles en cada partido
• 18 eventos de carrera con consecuencias que ves antes de decidir
• Mercado de fichajes con ofertas, salarios y renovaciones
• Cuatro posiciones: delantero, extremo, mediocampista o defensa
• Mejoras, cuerpo técnico, carta de jugador y salón de la fama
• Videos opcionales con recompensa: duplica tu prima, repite un tiro fallado, recupera el físico o consigue una oferta extra

Todos los clubes y jugadores son ficticios. Pitchbound es gratis y tiene anuncios. Se necesita conexión a internet para jugar.
```

**Screenshot headlines** (baked into the images, in upload order)

- 01 Key art: **TUS DECISIONES. TU CARRERA.**
- 02 Career event with previewed effects: **MIRA EL PRECIO ANTES DE ELEGIR**
- 03 Key moment pitch with odds: **DEFINE LA JUGADA**
- 04 Match result scoreboard: **GANA LOS PARTIDOS GRANDES**
- 05 Season end + transfer offers: **LOGRA TU GRAN FICHAJE**
- 06 Player card / career history: **CONVIÉRTETE EN LEYENDA**
- 07 League table: **SUBE CUATRO DIVISIONES**
- 08 Upgrades: **ENTRENA. MEJORA. BRILLA.**


---

## Turkish – tr-TR

**App name** (27/30)
```
Pitchbound: Futbol Kariyeri
```

**Short description** (80/80)
```
Futbolcu kariyer simülasyonu: antrenman yap, kritik golü at, büyük transferi kap
```

**Full description** (2143/4000)
```
Pitchbound, menajer değil oyuncu olduğun bir futbol kariyeri simülasyonu. 17 yaşındasın, dördüncü ligden üç kulüp seni istiyor ve her hafta nasıl antrenman yapacağına, ne cevap vereceğine ve hangi şutu çekeceğine sen karar veriyorsun.

⚽ MAÇI BELİRLEYEN ANI SEN OYNA
Top sana geldiğinde maç durur. Kaleciyle karşı karşıya, ceza sahası dışından şut, serbest vuruş, kornerden kafa ya da son anda kayarak müdahale. Hamleni seç ve önce şansını gör: şansın kendi yeteneklerinden gelir, ne kadar çalışırsan o kadar gol atarsın.

🏃 PROFESYONEL GİBİ ANTRENMAN
Altı yetenek: hız, şut, pas, top sürme, savunma ve fizik. Her hafta bir antrenman seç, kondisyonunu toplamak için dinlen ya da ekstra para için sponsor işi yap. Forvetler, kanatlar, orta sahalar ve defans oyuncuları farklı gelişir.

🎙️ HER KARARIN BİR BEDELİ VAR
Gazeteciler, menajerin, kaptan, gözlemciler, sponsorlar ve ailen seninle konuşmak istiyor. Seçmeden önce her cevabın moraline, itibarına, kondisyonuna ve kulüplerin ilgisine etkisini görürsün.

📈 TERFİLER, TRANSFERLER VE BÜYÜK ÇIKIŞ
Dört lig, 24 kulüp, her sezon küme düşme ve yükselme. Yaz transfer döneminde teklifleri maaşa, kadrodaki role ve imza parasına göre karşılaştır, sözleşme uzat ya da daha büyük bir kulübe geç.

💰 OYUNCUNU GELİŞTİR
Maaşını ve maç primlerini kalıcı yetenek geliştirmelerine harca ya da kişisel antrenör, fizyoterapist ve menajer tut.

🏆 EFSANENİ YAZ
Oyuncu kartı, tam kariyer geçmişi, puan tabloları ve ödüller: lig şampiyonluğu, sezonun oyuncusu, gol krallığı sezonları. 17'den 34 yaşına 18 sezon oyna, şöhretler salonuna gir.

✨ ÖZELLİKLER
• En alt ligden zirveye futbol kariyer modu
• Her maçta şansı görünen kritik anlar
• Kararından önce sonuçlarını gördüğün 18 kariyer olayı
• Teklifler, maaşlar ve sözleşme uzatmalarıyla transfer dönemi
• Dört mevki: forvet, kanat, orta saha veya defans
• Geliştirmeler, ekip, oyuncu kartı ve şöhretler salonu
• İsteğe bağlı ödüllü videolar: primi ikiye katla, kaçan şutu tekrar çek, kondisyonu doldur ya da ekstra transfer teklifi al

Tüm kulüpler ve oyuncular kurgusaldır. Pitchbound ücretsizdir ve reklam içerir. Oynamak için internet bağlantısı gerekir.
```

**Screenshot headlines** (baked into the images, in upload order)

- 01 Key art: **SENİN SEÇİMİN. SENİN KARİYERİN.**
- 02 Career event with previewed effects: **BEDELİNİ GÖR SEÇMEDEN ÖNCE**
- 03 Key moment pitch with odds: **KARARI SEN VER**
- 04 Match result scoreboard: **BÜYÜK MAÇLARI KAZAN**
- 05 Season end + transfer offers: **HAYALİNDEKİ TRANSFER**
- 06 Player card / career history: **KENDİ EFSANENİ YAZ**
- 07 League table: **DÖRT LİGİ TIRMAN**
- 08 Upgrades: **ANTRENMAN. GELİŞİM. ZAFER.**


---

## Keywords targeted (en-US)
football career (title) · soccer player career simulator (short) · football career simulator (description hook) · football career mode · soccer career games · football life simulator · footballer · transfer window · promotion and relegation · free kick · player card.

## After launch
1. Play Console → Store listing experiments: test the short description "Soccer player career simulator: …" against "Start at 17 in the fourth division. Train, score, get transferred." for at least 7 days.
2. Check Play Console → Search terms after 14 days. Add phrases that bring installs to the description and drop phrases that don't.
3. Reply to every 1–3★ review within 48 h (Play indexes replies).
4. Before the next World Cup season (search interest peaks Feb and Jun–Jul), refresh the feature graphic and the first screenshot.
