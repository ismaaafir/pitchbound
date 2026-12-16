"""Pitchbound 1.0.0 store listings (relaunch brief, Phase 3). Run to validate limits and write listings.json + LISTINGS.md.
Title <= 30, short <= 80, full <= 4000 characters (Play counts characters, not bytes).
Keyword data (16 Dec 2026): AppsXray "soccer career" = #1 opportunity on the store (demand 58, difficulty 27);
"career sim" 50/29; "football career" 58/43; "career simulator" 45/20; "play soccer" 55/10; "soccer players" 55/6.
AppstoreSpy Classic: localized title phrases (carreira futebol, futbol kariyeri, carrera de fútbol, karier sepak bola,
carrière football, carriera calcio, fußball karriere) have 0-1 apps using them in titles: wide open.
"""
import json, os

L = {}

L['en-GB'] = dict(
title="Football Career: Pitchbound",
short="Football career game: train, take the decisive shot, become a legend. Offline.",
whatsnew="Pitchbound 1.0 is here! Watch every deciding moment play out on an animated pitch: the run-up, the shot, the keeper's dive and the net bursting. New penalty moments, a one-tap start straight to your first match, and the game now speaks French, Italian, German and Vietnamese.",
full="""Build your football career one week at a time. You are the player, not the manager: train, answer the press, and take the shot that decides the match.

⚽ THE DECIDING MOMENT, ANIMATED
When the ball falls to you, the match stops. One-on-one, a strike from the edge of the box, a free kick, a header from a corner, a penalty or a last-ditch tackle. Pick your move, aim it, then watch it play out on the pitch: the run-up, the ball flying along your line, the keeper's dive, the net rippling. Your exact odds are shown before you shoot, and they come from your own skills.

🏃 BE A PRO, WEEK BY WEEK
Six skills to build: pace, shooting, passing, dribbling, defending and physical. Each week choose a training session, rest to recover, or do sponsor work for extra coins. Strikers, wingers, midfielders and defenders all grow differently.

🎙️ EVERY CHOICE HAS A PRICE
Reporters, your agent, the captain, scouts, sponsors and your family all want a word. You see what each answer does to your morale, reputation, fitness and club interest before you choose. No hidden tricks.

📈 PROMOTIONS, TRANSFERS AND YOUR BIG MOVE
Four divisions, 24 clubs, promotion and relegation every season. When the transfer window opens, compare offers by wage, squad role and signing bonus, renew, or step up to a bigger club.

💰 UPGRADE YOUR PLAYER
Spend wages and match bonuses on permanent upgrades, or hire a personal trainer, a physio and an agent.

🏆 BUILD A LEGACY
Player card, career history, league tables and honours. Play from 17 to 34, then retire into your hall of fame and start the next story in career mode.

✨ FEATURES
• Football career game from the bottom division to the top
• Animated key moments with visible odds in every match
• Career mode with events, transfers, wages and renewals
• Four positions: striker, winger, midfielder or defender
• Plays offline: no connection needed to play your football career
• Quick weekly turns that fit a short break
• In English, Portuguese, Spanish, Turkish, Indonesian, French, Italian, German and Vietnamese
• Optional reward videos: double a bonus, retake a missed shot, recover fitness or get an extra transfer offer

If you love football career games and want to be a pro instead of running a club, Pitchbound is made for you. Play offline, anywhere.

All clubs, leagues and players are fictional. Pitchbound is free and supported by ads; ads only appear when you are online.""")

L['en-US'] = dict(
title="Soccer Career Sim: Pitchbound",
short="Soccer career sim: train, take the decisive shot and become a legend. Offline.",
whatsnew="Pitchbound 1.0 is here! Watch every deciding moment play out on an animated field: the run-up, the shot, the keeper's dive and the net bursting. New penalty moments, a one-tap start straight to your first match, and the game now speaks French, Italian, German and Vietnamese.",
full="""Build your soccer career one week at a time. You are the player, not the manager: train, answer the press, and take the shot that decides the match.

⚽ THE DECIDING MOMENT, ANIMATED
When the ball falls to you, the match stops. One-on-one, a strike from the edge of the box, a free kick, a header from a corner, a penalty or a last-ditch tackle. Pick your move, aim it, then watch it play out on the field: the run-up, the ball flying along your line, the keeper's dive, the net rippling. Your exact odds are shown before you shoot, and they come from your own skills.

🏃 BE A PRO, WEEK BY WEEK
Six skills to build: pace, shooting, passing, dribbling, defending and physical. Each week choose a training session, rest to recover, or do sponsor work for extra coins. Strikers, wingers, midfielders and defenders all grow differently.

🎙️ EVERY CHOICE HAS A PRICE
Reporters, your agent, the captain, scouts, sponsors and your family all want a word. You see what each answer does to your morale, reputation, fitness and club interest before you choose. No hidden tricks.

📈 PROMOTIONS, TRANSFERS AND YOUR BIG MOVE
Four divisions, 24 clubs, promotion and relegation every season. When the transfer window opens, compare offers by wage, squad role and signing bonus, renew, or step up to a bigger club.

💰 UPGRADE YOUR PLAYER
Spend wages and match bonuses on permanent upgrades, or hire a personal trainer, a physio and an agent.

🏆 BUILD A LEGACY
Player card, career history, league tables and honors. Play from 17 to 34, then retire into your hall of fame and start the next story in career mode.

✨ FEATURES
• Soccer career sim from the bottom division to the top
• Animated key moments with visible odds in every match
• Career mode with events, transfers, wages and renewals
• Four positions: striker, winger, midfielder or defender
• Plays offline: no connection needed to play your soccer career
• Quick weekly turns that fit a short break
• In English, Portuguese, Spanish, Turkish, Indonesian, French, Italian, German and Vietnamese
• Optional reward videos: double a bonus, retake a missed shot, recover fitness or get an extra transfer offer

If you love soccer career games and want to be a pro instead of running a club, Pitchbound is made for you. Play offline, anywhere.

All clubs, leagues and players are fictional. Pitchbound is free and supported by ads; ads only appear when you are online.""")

L['pt-BR'] = dict(
title="Carreira Futebol: Pitchbound",
short="Jogo de carreira no futebol: treine, decida o lance e vire lenda. Offline.",
whatsnew="Chegou o Pitchbound 1.0! Veja cada lance decisivo acontecer num campo animado: a corrida, o chute, o mergulho do goleiro e a rede balançando. Novos pênaltis, início com um toque direto para a sua primeira partida e o jogo agora também em francês, italiano, alemão e vietnamita.",
full="""Construa sua carreira no futebol semana a semana. Você é o jogador, não o técnico: treine, responda à imprensa e dê o chute que decide a partida.

⚽ O LANCE DECISIVO, ANIMADO
Quando a bola sobra para você, a partida para. Cara a cara com o goleiro, chute da entrada da área, falta, cabeçada no escanteio, pênalti ou um carrinho salvador. Escolha a jogada, mire e veja tudo acontecer no campo: a corrida, a bola na sua linha, o mergulho do goleiro, a rede balançando. Suas chances aparecem antes do chute e vêm das suas próprias habilidades.

🏃 SEJA UM PROFISSIONAL, SEMANA A SEMANA
Seis habilidades: velocidade, finalização, passe, drible, defesa e físico. Toda semana escolha um treino, descanse para recuperar o físico ou faça um trabalho com patrocinador para ganhar moedas. Atacantes, pontas, meias e zagueiros evoluem de jeitos diferentes.

🎙️ TODA ESCOLHA TEM UM PREÇO
Repórteres, seu empresário, o capitão, olheiros, patrocinadores e sua família querem falar com você. Você vê o que cada resposta muda na moral, reputação, físico e interesse dos clubes antes de escolher. Sem truques escondidos.

📈 ACESSOS, TRANSFERÊNCIAS E A GRANDE CHANCE
Quatro divisões, 24 clubes, acesso e rebaixamento em toda temporada. Na janela de transferências, compare propostas por salário, papel no elenco e luvas, renove ou vá para um clube maior.

💰 EVOLUA SEU JOGADOR
Use salários e bônus de partida em melhorias permanentes, ou contrate personal trainer, fisioterapeuta e empresário.

🏆 CONSTRUA UM LEGADO
Card do jogador, histórico da carreira, tabelas e títulos. Jogue dos 17 aos 34 anos, aposente-se no seu hall da fama e comece a próxima história no modo carreira.

✨ RECURSOS
• Jogo de carreira no futebol da última divisão até o topo
• Lances decisivos animados com chances visíveis em toda partida
• Modo carreira com eventos, transferências, salários e renovações
• Quatro posições: atacante, ponta, meia ou zagueiro
• Joga offline: sem internet para jogar sua carreira no futebol
• Turnos semanais rápidos para qualquer pausa
• Em português, inglês, espanhol, turco, indonésio, francês, italiano, alemão e vietnamita
• Vídeos opcionais com recompensa: dobre um bônus, repita um chute perdido, recupere o físico ou ganhe mais uma proposta

Se você gosta de jogos de carreira no futebol e quer ser um craque profissional em vez de dirigir um clube, Pitchbound é para você. Jogue offline, em qualquer lugar.

Todos os clubes, ligas e jogadores são fictícios. Pitchbound é gratuito e tem anúncios; os anúncios só aparecem quando você está online.""")

L['tr-TR'] = dict(
title="Futbol Kariyeri: Pitchbound",
short="Futbol kariyer oyunu: antrenman yap, kritik şutu at, efsane ol. İnternetsiz.",
whatsnew="Pitchbound 1.0 geldi! Her kritik anı animasyonlu sahada izle: koşu, şut, kalecinin uçuşu ve filelerin havalanışı. Yeni penaltı anları, tek dokunuşla doğrudan ilk maçına başlangıç ve oyun artık Fransızca, İtalyanca, Almanca ve Vietnamca da.",
full="""Futbol kariyerini hafta hafta kur. Teknik direktör değil, oyuncusun: antrenman yap, basına cevap ver ve maçı belirleyen şutu sen at.

⚽ KRİTİK AN, ANİMASYONLU
Top sana geldiğinde maç durur. Kaleciyle karşı karşıya, ceza sahası dışından şut, serbest vuruş, kornerden kafa, penaltı ya da son anda müdahale. Hamleni seç, nişan al ve sahada izle: koşu, çizgin boyunca uçan top, kalecinin uçuşu, sallanan fileler. Şansın şuttan önce gösterilir ve tamamen kendi yeteneklerinden gelir.

🏃 HAFTA HAFTA PROFESYONEL OL
Geliştirecek altı yetenek: hız, şut, pas, top sürme, savunma ve fizik. Her hafta bir antrenman seç, dinlenip kondisyon topla ya da ekstra jeton için sponsor işi yap. Forvetler, kanatlar, orta sahalar ve defanslar farklı gelişir.

🎙️ HER SEÇİMİN BİR BEDELİ VAR
Muhabirler, menajerin, kaptan, gözlemciler, sponsorlar ve ailen seninle konuşmak istiyor. Her cevabın moraline, itibarına, kondisyonuna ve kulüp ilgisine etkisini seçmeden önce görürsün. Gizli sürpriz yok.

📈 TERFİLER, TRANSFERLER VE BÜYÜK ADIM
Dört lig, 24 kulüp, her sezon terfi ve küme düşme. Transfer dönemi açılınca teklifleri maaş, kadro rolü ve imza parasına göre karşılaştır, sözleşme yenile ya da daha büyük bir kulübe geç.

💰 OYUNCUNU GELİŞTİR
Maaşlarını ve maç primlerini kalıcı geliştirmelere harca ya da kişisel antrenör, fizyoterapist ve menajer tut.

🏆 BİR MİRAS BIRAK
Oyuncu kartı, kariyer geçmişi, puan tabloları ve kupalar. 17'den 34 yaşına kadar oyna, onur listene emekli ol ve kariyer modunda yeni bir hikâyeye başla.

✨ ÖZELLİKLER
• En alt ligden zirveye futbol kariyer oyunu
• Her maçta görünür şansla animasyonlu kritik anlar
• Olaylar, transferler, maaşlar ve sözleşmelerle kariyer modu
• Dört mevki: forvet, kanat, orta saha ya da defans
• İnternetsiz oynanır: futbol kariyerin için bağlantı gerekmez
• Kısa molalara uyan hızlı haftalık turlar
• Türkçe, İngilizce, Portekizce, İspanyolca, Endonezce, Fransızca, İtalyanca, Almanca ve Vietnamca
• İsteğe bağlı ödüllü videolar: primi ikiye katla, kaçan şutu tekrarla, kondisyon topla ya da ek transfer teklifi al

Futbol kariyer oyunlarını seviyorsan ve kulüp yönetmek yerine profesyonel bir futbolcu olmak istiyorsan, Pitchbound tam sana göre. İnternetsiz, her yerde oyna.

Tüm kulüpler, ligler ve oyuncular kurgusaldır. Pitchbound ücretsizdir ve reklamlarla desteklenir; reklamlar yalnızca çevrimiçiyken görünür.""")

es_full = """Construye tu carrera de fútbol semana a semana. Eres el jugador, no el entrenador: entrena, responde a la prensa y lanza el tiro que decide el partido.

⚽ LA JUGADA DECISIVA, ANIMADA
Cuando el balón te cae a ti, el partido se detiene. Mano a mano con el portero, disparo desde la frontal, tiro libre, cabezazo en un córner, penalti o una entrada salvadora. Elige tu jugada, apunta y mírala en el campo: la carrera, el balón siguiendo tu línea, la estirada del portero, la red temblando. Tus probabilidades se muestran antes del tiro y salen de tus propias habilidades.

🏃 SÉ UN PROFESIONAL, SEMANA A SEMANA
Seis habilidades: velocidad, disparo, pase, regate, defensa y físico. Cada semana elige un entrenamiento, descansa para recuperarte o haz trabajos para patrocinadores y gana monedas extra. Delanteros, extremos, centrocampistas y defensas crecen de forma distinta.

🎙️ CADA DECISIÓN TIENE UN PRECIO
Periodistas, tu agente, el capitán, ojeadores, patrocinadores y tu familia quieren hablar contigo. Ves lo que cambia cada respuesta en tu moral, reputación, forma física e interés de los clubes antes de elegir. Sin trucos ocultos.

📈 ASCENSOS, FICHAJES Y TU GRAN SALTO
Cuatro divisiones, 24 clubes, ascensos y descensos cada temporada. Cuando abre el mercado, compara ofertas por salario, rol en la plantilla y prima de fichaje, renueva o da el salto a un club más grande.

💰 MEJORA A TU JUGADOR
Gasta sueldos y primas en mejoras permanentes, o contrata a un entrenador personal, un fisio y un agente.

🏆 CONSTRUYE UN LEGADO
Ficha del jugador, historial, clasificaciones y títulos. Juega de los 17 a los 34 años, retírate en tu salón de la fama y empieza la próxima historia en el modo carrera.

✨ CARACTERÍSTICAS
• Juego de carrera de fútbol desde la última división hasta la cima
• Jugadas decisivas animadas con probabilidades visibles en cada partido
• Modo carrera con eventos, fichajes, sueldos y renovaciones
• Cuatro posiciones: delantero, extremo, centrocampista o defensa
• Se juega offline: no necesitas conexión para tu carrera de fútbol
• Turnos semanales rápidos para cualquier descanso
• En español, inglés, portugués, turco, indonesio, francés, italiano, alemán y vietnamita
• Vídeos opcionales con recompensa: duplica una prima, repite un tiro fallado, recupera la forma o consigue otra oferta de fichaje

Si te gustan los juegos de carrera de fútbol y quieres ser un profesional en lugar de dirigir un club, Pitchbound es para ti. Juega offline, donde quieras.

Todos los clubes, ligas y jugadores son ficticios. Pitchbound es gratis y tiene anuncios; los anuncios solo aparecen cuando estás conectado."""
es_new = "¡Llegó Pitchbound 1.0! Mira cada jugada decisiva en un campo animado: la carrera, el tiro, la estirada del portero y la red reventando. Nuevos penaltis, empieza con un toque directo a tu primer partido y el juego ahora también en francés, italiano, alemán y vietnamita."
L['es-419'] = dict(title="Carrera de Fútbol: Pitchbound", short="Juego de carrera de fútbol: entrena, define la jugada y sé leyenda. Offline.", whatsnew=es_new, full=es_full)
L['es-ES'] = dict(L['es-419'])

L['id'] = dict(
title="Karier Sepak Bola: Pitchbound",
short="Game karier sepak bola: latihan, ambil tembakan penentu, jadi legenda. Offline.",
whatsnew="Pitchbound 1.0 hadir! Saksikan setiap momen penentu di lapangan beranimasi: ancang-ancang, tendangan, kiper melompat, dan jala bergetar. Momen penalti baru, mulai dengan satu ketukan langsung ke laga pertamamu, dan kini tersedia dalam bahasa Prancis, Italia, Jerman, dan Vietnam.",
full="""Bangun karier sepak bolamu minggu demi minggu. Kamu adalah pemainnya, bukan pelatih: berlatih, jawab wartawan, dan ambil tendangan yang menentukan laga.

⚽ MOMEN PENENTU, BERANIMASI
Saat bola jatuh ke kakimu, laga berhenti. Satu lawan satu dengan kiper, tembakan dari luar kotak, tendangan bebas, sundulan dari sepak pojok, penalti, atau tekel penyelamat. Pilih aksimu, bidik, lalu saksikan di lapangan: ancang-ancang, bola melaju di garismu, kiper melompat, jala bergetar. Peluangmu ditampilkan sebelum menendang dan berasal dari skill-mu sendiri.

🏃 JADI PEMAIN PRO, MINGGU DEMI MINGGU
Enam skill: kecepatan, tembakan, umpan, dribel, bertahan, dan fisik. Tiap minggu pilih sesi latihan, istirahat untuk memulihkan kebugaran, atau kerja sponsor demi koin tambahan. Penyerang, sayap, gelandang, dan bek berkembang dengan cara berbeda.

🎙️ SETIAP PILIHAN ADA HARGANYA
Wartawan, agenmu, kapten, pemandu bakat, sponsor, dan keluargamu ingin bicara. Kamu melihat efek setiap jawaban pada moral, reputasi, kebugaran, dan minat klub sebelum memilih. Tanpa jebakan.

📈 PROMOSI, TRANSFER, DAN LANGKAH BESAR
Empat divisi, 24 klub, promosi dan degradasi tiap musim. Saat bursa transfer dibuka, bandingkan tawaran dari gaji, peran di tim, dan bonus tanda tangan, perpanjang kontrak, atau naik ke klub yang lebih besar.

💰 TINGKATKAN PEMAINMU
Gunakan gaji dan bonus laga untuk peningkatan permanen, atau rekrut pelatih pribadi, fisioterapis, dan agen.

🏆 BANGUN WARISAN
Kartu pemain, riwayat karier, klasemen, dan gelar. Bermain dari usia 17 sampai 34, pensiun ke hall of fame, lalu mulai kisah baru di mode karier.

✨ FITUR
• Game karier sepak bola dari divisi terbawah sampai puncak
• Momen penentu beranimasi dengan peluang terlihat di setiap laga
• Mode karier dengan peristiwa, transfer, gaji, dan perpanjangan kontrak
• Empat posisi: penyerang, sayap, gelandang, atau bek
• Main offline: tanpa koneksi untuk memainkan karier sepak bolamu
• Giliran mingguan cepat yang pas untuk istirahat singkat
• Dalam bahasa Indonesia, Inggris, Portugis, Spanyol, Turki, Prancis, Italia, Jerman, dan Vietnam
• Video hadiah opsional: gandakan bonus, ulangi tembakan yang gagal, pulihkan kebugaran, atau dapatkan tawaran transfer tambahan

Kalau kamu suka game karier sepak bola dan ingin jadi pemain pro alih-alih mengelola klub, Pitchbound dibuat untukmu. Main offline, di mana saja.

Semua klub, liga, dan pemain adalah fiktif. Pitchbound gratis dan didukung iklan; iklan hanya muncul saat kamu online.""")

L['fr-FR'] = dict(
title="Carrière Football: Pitchbound",
short="Jeu de carrière de football : entraîne-toi, tire au bon moment, deviens légende.",
whatsnew="Pitchbound 1.0 est là ! Regarde chaque action décisive se jouer sur un terrain animé : la course d'élan, la frappe, le plongeon du gardien et les filets qui tremblent. Nouveaux penalties, démarrage en un geste directement au premier match, et le jeu parle désormais français, italien, allemand et vietnamien.",
full="""Construis ta carrière de football semaine après semaine. Tu es le joueur, pas l'entraîneur : entraîne-toi, réponds à la presse et prends la frappe qui décide du match.

⚽ L'ACTION DÉCISIVE, ANIMÉE
Quand le ballon arrive sur toi, le match s'arrête. Face au gardien, frappe à l'entrée de la surface, coup franc, tête sur corner, penalty ou tacle de la dernière chance. Choisis ton geste, vise, puis regarde-le sur le terrain : la course d'élan, le ballon sur ta trajectoire, le plongeon du gardien, les filets qui tremblent. Tes chances s'affichent avant la frappe et viennent de tes propres qualités.

🏃 DEVIENS PRO, SEMAINE APRÈS SEMAINE
Six qualités à développer : vitesse, frappe, passe, dribble, défense et physique. Chaque semaine, choisis un entraînement, repose-toi ou travaille pour un sponsor pour gagner des pièces. Attaquants, ailiers, milieux et défenseurs progressent différemment.

🎙️ CHAQUE CHOIX A UN PRIX
Journalistes, ton agent, le capitaine, les recruteurs, les sponsors et ta famille veulent te parler. Tu vois l'effet de chaque réponse sur ton moral, ta réputation, ta forme et l'intérêt des clubs avant de choisir. Aucun piège caché.

📈 MONTÉES, TRANSFERTS ET LE GRAND SAUT
Quatre divisions, 24 clubs, montées et relégations chaque saison. Au mercato, compare les offres par salaire, rôle dans l'effectif et prime à la signature, prolonge, ou rejoins un plus grand club.

💰 AMÉLIORE TON JOUEUR
Dépense salaires et primes en améliorations permanentes, ou engage un préparateur personnel, un kiné et un agent.

🏆 LAISSE UN HÉRITAGE
Carte du joueur, historique de carrière, classements et palmarès. Joue de 17 à 34 ans, entre dans ton panthéon et commence une nouvelle histoire en mode carrière.

✨ FONCTIONNALITÉS
• Jeu de carrière de football, de la dernière division au sommet
• Actions décisives animées avec chances affichées à chaque match
• Mode carrière avec événements, transferts, salaires et prolongations
• Quatre postes : attaquant, ailier, milieu ou défenseur
• Jouable hors ligne : pas besoin de connexion pour ta carrière de football
• Des tours hebdomadaires rapides pour une petite pause
• En français, anglais, portugais, espagnol, turc, indonésien, italien, allemand et vietnamien
• Vidéos récompensées facultatives : double une prime, retente une frappe manquée, récupère ta forme ou obtiens une offre de transfert en plus

Si tu aimes les jeux de carrière de football et veux devenir pro plutôt que diriger un club, Pitchbound est fait pour toi. Joue hors ligne, partout.

Tous les clubs, championnats et joueurs sont fictifs. Pitchbound est gratuit et financé par la publicité ; les publicités n'apparaissent que lorsque tu es en ligne.""")

L['it-IT'] = dict(
title="Carriera Calcio: Pitchbound",
short="Gioco di carriera calcio: allenati, decidi l'azione, diventa leggenda. Offline.",
whatsnew="Arriva Pitchbound 1.0! Guarda ogni azione decisiva su un campo animato: la rincorsa, il tiro, il tuffo del portiere e la rete che si gonfia. Nuovi rigori, inizio con un tocco direttamente alla prima partita, e il gioco ora parla francese, italiano, tedesco e vietnamita.",
full="""Costruisci la tua carriera nel calcio settimana dopo settimana. Sei il giocatore, non l'allenatore: allenati, rispondi alla stampa e calcia il tiro che decide la partita.

⚽ L'AZIONE DECISIVA, ANIMATA
Quando il pallone arriva a te, la partita si ferma. Uno contro uno col portiere, tiro dal limite, punizione, colpo di testa su calcio d'angolo, rigore o un intervento all'ultimo. Scegli la giocata, prendi la mira e guardala in campo: la rincorsa, il pallone sulla tua traiettoria, il tuffo del portiere, la rete che si gonfia. Le tue probabilità compaiono prima del tiro e dipendono dalle tue abilità.

🏃 DIVENTA PRO, SETTIMANA DOPO SETTIMANA
Sei abilità da far crescere: velocità, tiro, passaggio, dribbling, difesa e fisico. Ogni settimana scegli un allenamento, riposa per recuperare la forma o lavora per uno sponsor e guadagna monete. Attaccanti, ali, centrocampisti e difensori crescono in modo diverso.

🎙️ OGNI SCELTA HA UN PREZZO
Giornalisti, il tuo procuratore, il capitano, gli osservatori, gli sponsor e la tua famiglia vogliono parlarti. Vedi cosa cambia ogni risposta su morale, reputazione, forma e interesse dei club prima di scegliere. Nessun trucco nascosto.

📈 PROMOZIONI, TRASFERIMENTI E IL GRANDE SALTO
Quattro divisioni, 24 club, promozioni e retrocessioni ogni stagione. Quando apre il mercato, confronta le offerte per stipendio, ruolo in rosa e premio alla firma, rinnova o passa a un club più grande.

💰 MIGLIORA IL TUO GIOCATORE
Spendi stipendi e premi in miglioramenti permanenti, o ingaggia un preparatore personale, un fisioterapista e un procuratore.

🏆 COSTRUISCI UNA LEGGENDA
Scheda giocatore, storico della carriera, classifiche e trofei. Gioca dai 17 ai 34 anni, ritirati nel tuo albo d'oro e inizia una nuova storia in modalità carriera.

✨ CARATTERISTICHE
• Gioco di carriera nel calcio dall'ultima divisione alla vetta
• Azioni decisive animate con probabilità visibili in ogni partita
• Modalità carriera con eventi, trasferimenti, stipendi e rinnovi
• Quattro ruoli: attaccante, ala, centrocampista o difensore
• Si gioca offline: nessuna connessione per la tua carriera nel calcio
• Turni settimanali veloci per ogni pausa
• In italiano, inglese, portoghese, spagnolo, turco, indonesiano, francese, tedesco e vietnamita
• Video premio facoltativi: raddoppia un premio, ripeti un tiro sbagliato, recupera la forma o ottieni un'altra offerta

Se ami i giochi di carriera nel calcio e vuoi diventare un professionista invece di gestire un club, Pitchbound fa per te. Gioca offline, ovunque.

Tutti i club, i campionati e i giocatori sono di fantasia. Pitchbound è gratuito e supportato da pubblicità; gli annunci compaiono solo quando sei online.""")

L['de-DE'] = dict(
title="Fußball Karriere: Pitchbound",
short="Fußball-Karrierespiel: trainiere, nimm den entscheidenden Schuss, werde Legende.",
whatsnew="Pitchbound 1.0 ist da! Sieh jede entscheidende Szene auf einem animierten Platz: Anlauf, Schuss, Hechtsprung des Torwarts und das zappelnde Netz. Neue Elfmeter, Start mit einem Tipp direkt ins erste Spiel, und das Spiel gibt es jetzt auch auf Französisch, Italienisch, Deutsch und Vietnamesisch.",
full="""Baue deine Fußballkarriere Woche für Woche auf. Du bist der Spieler, nicht der Trainer: trainiere, antworte der Presse und nimm den Schuss, der das Spiel entscheidet.

⚽ DIE ENTSCHEIDENDE SZENE, ANIMIERT
Wenn der Ball zu dir kommt, hält das Spiel an. Allein vor dem Torwart, Schuss von der Strafraumgrenze, Freistoß, Kopfball nach einer Ecke, Elfmeter oder eine Rettungsgrätsche. Wähle deine Aktion, ziele und sieh sie auf dem Platz: Anlauf, der Ball auf deiner Linie, der Hechtsprung des Torwarts, das zappelnde Netz. Deine Chancen siehst du vor dem Schuss, und sie kommen aus deinen eigenen Werten.

🏃 WERDE PROFI, WOCHE FÜR WOCHE
Sechs Werte: Tempo, Abschluss, Passspiel, Dribbling, Verteidigung und Physis. Wähle jede Woche ein Training, erhole dich oder arbeite für einen Sponsor und verdiene Münzen. Stürmer, Flügelspieler, Mittelfeldspieler und Verteidiger entwickeln sich unterschiedlich.

🎙️ JEDE ENTSCHEIDUNG HAT IHREN PREIS
Reporter, dein Berater, der Kapitän, Scouts, Sponsoren und deine Familie wollen mit dir reden. Du siehst vorher, was jede Antwort mit Moral, Ruf, Fitness und Vereinsinteresse macht. Keine versteckten Tricks.

📈 AUFSTIEGE, TRANSFERS UND DEIN GROSSER WECHSEL
Vier Ligen, 24 Vereine, Auf- und Abstieg in jeder Saison. Im Transferfenster vergleichst du Angebote nach Gehalt, Kaderrolle und Handgeld, verlängerst oder wechselst zu einem größeren Verein.

💰 VERBESSERE DEINEN SPIELER
Investiere Gehalt und Prämien in dauerhafte Upgrades oder stelle einen Personal Trainer, einen Physio und einen Berater ein.

🏆 SCHREIB GESCHICHTE
Spielerkarte, Karriereverlauf, Tabellen und Titel. Spiele von 17 bis 34, geh in deine Ruhmeshalle ein und starte im Karrieremodus die nächste Geschichte.

✨ FEATURES
• Fußball-Karrierespiel von der untersten Liga bis an die Spitze
• Animierte Schlüsselszenen mit sichtbaren Chancen in jedem Spiel
• Karrieremodus mit Ereignissen, Transfers, Gehältern und Verlängerungen
• Vier Positionen: Stürmer, Flügel, Mittelfeld oder Abwehr
• Offline spielbar: keine Verbindung nötig für deine Fußballkarriere
• Schnelle Wochenrunden für jede kurze Pause
• Auf Deutsch, Englisch, Portugiesisch, Spanisch, Türkisch, Indonesisch, Französisch, Italienisch und Vietnamesisch
• Optionale Belohnungsvideos: Prämie verdoppeln, verpassten Schuss wiederholen, Fitness auffüllen oder ein weiteres Transferangebot erhalten

Wenn du Fußball-Karrierespiele liebst und lieber Profi wirst, als einen Verein zu managen, ist Pitchbound für dich gemacht. Spiele offline, überall.

Alle Vereine, Ligen und Spieler sind frei erfunden. Pitchbound ist kostenlos und werbefinanziert; Werbung erscheint nur, wenn du online bist.""")

L['vi'] = dict(
title="Sự Nghiệp Bóng Đá: Pitchbound",
short="Game sự nghiệp bóng đá: tập luyện, sút quyết định, thành huyền thoại. Offline.",
whatsnew="Pitchbound 1.0 đã ra mắt! Xem từng khoảnh khắc quyết định diễn ra trên sân hoạt hình: lấy đà, cú sút, thủ môn bay người và lưới rung. Thêm tình huống phạt đền, bắt đầu chỉ với một chạm vào thẳng trận đầu tiên, và game nay có tiếng Pháp, Ý, Đức và Việt.",
full="""Xây dựng sự nghiệp bóng đá của bạn từng tuần một. Bạn là cầu thủ, không phải huấn luyện viên: tập luyện, trả lời báo chí và thực hiện cú sút quyết định trận đấu.

⚽ KHOẢNH KHẮC QUYẾT ĐỊNH, SỐNG ĐỘNG
Khi bóng đến chân bạn, trận đấu dừng lại. Đối mặt thủ môn, sút xa ngoài vòng cấm, đá phạt, đánh đầu từ phạt góc, phạt đền hay pha tắc bóng cứu thua. Chọn cách xử lý, ngắm bắn và xem nó diễn ra trên sân: lấy đà, bóng bay theo đường bạn chọn, thủ môn bay người, lưới rung lên. Cơ hội của bạn hiện trước khi sút và đến từ chính kỹ năng của bạn.

🏃 TRỞ THÀNH CẦU THỦ CHUYÊN NGHIỆP
Sáu kỹ năng: tốc độ, dứt điểm, chuyền bóng, rê bóng, phòng ngự và thể chất. Mỗi tuần chọn một buổi tập, nghỉ ngơi để hồi thể lực hoặc làm việc cho nhà tài trợ để có thêm xu. Tiền đạo, tiền vệ cánh, tiền vệ và hậu vệ phát triển khác nhau.

🎙️ MỌI LỰA CHỌN ĐỀU CÓ GIÁ
Phóng viên, người đại diện, đội trưởng, tuyển trạch viên, nhà tài trợ và gia đình đều muốn nói chuyện với bạn. Bạn thấy trước mỗi câu trả lời ảnh hưởng thế nào đến tinh thần, danh tiếng, thể lực và sự quan tâm của các CLB. Không có bẫy.

📈 LÊN HẠNG, CHUYỂN NHƯỢNG VÀ BƯỚC NHẢY LỚN
Bốn hạng đấu, 24 câu lạc bộ, lên hạng và xuống hạng mỗi mùa. Khi kỳ chuyển nhượng mở, so sánh lời mời theo lương, vai trò trong đội và thưởng ký hợp đồng, gia hạn hoặc chuyển đến CLB lớn hơn.

💰 NÂNG CẤP CẦU THỦ
Dùng lương và tiền thưởng để nâng cấp vĩnh viễn, hoặc thuê huấn luyện viên cá nhân, chuyên viên vật lý trị liệu và người đại diện.

🏆 XÂY DỰNG DI SẢN
Thẻ cầu thủ, lịch sử sự nghiệp, bảng xếp hạng và danh hiệu. Chơi từ 17 đến 34 tuổi, giải nghệ vào đại sảnh danh vọng và bắt đầu câu chuyện mới ở chế độ sự nghiệp.

✨ TÍNH NĂNG
• Game sự nghiệp bóng đá từ hạng thấp nhất lên đỉnh cao
• Khoảnh khắc quyết định sống động với cơ hội hiển thị ở mọi trận
• Chế độ sự nghiệp với sự kiện, chuyển nhượng, lương và gia hạn
• Bốn vị trí: tiền đạo, tiền vệ cánh, tiền vệ hoặc hậu vệ
• Chơi offline: không cần mạng để chơi sự nghiệp bóng đá
• Lượt chơi hàng tuần nhanh gọn cho những phút nghỉ ngắn
• Có tiếng Việt, Anh, Bồ Đào Nha, Tây Ban Nha, Thổ Nhĩ Kỳ, Indonesia, Pháp, Ý và Đức
• Video thưởng tùy chọn: nhân đôi tiền thưởng, sút lại cú hỏng, hồi thể lực hoặc nhận thêm lời mời chuyển nhượng

Nếu bạn yêu thích game sự nghiệp bóng đá và muốn trở thành cầu thủ chuyên nghiệp thay vì quản lý CLB, Pitchbound dành cho bạn. Chơi offline, mọi lúc mọi nơi.

Tất cả câu lạc bộ, giải đấu và cầu thủ đều là hư cấu. Pitchbound miễn phí và có quảng cáo; quảng cáo chỉ xuất hiện khi bạn trực tuyến.""")

if __name__ == '__main__':
    here = os.path.dirname(os.path.abspath(__file__))
    ok = True
    md = ["# Pitchbound 1.0.0 store listings (generated by listings.py)\n", "Do not change title or short description for 30 days after release (owner rule). Test screenshots only.\n"]
    for loc, d in L.items():
        t, s, f, w = len(d['title']), len(d['short']), len(d['full']), len(d['whatsnew'])
        flag = (t > 30) or (s > 80) or (f > 4000) or (w > 500)
        ok &= not flag
        print(f"{loc:6} title {t:2}/30  short {s:2}/80  full {f:4}/4000  new {w:3}/500 {'!!' if flag else ''}")
        md += [f"\n## {loc}\n", f"**Title** ({t}/30)\n```\n{d['title']}\n```", f"**Short description** ({s}/80)\n```\n{d['short']}\n```",
               f"**What's new 1.0.0** ({w}/500)\n```\n{d['whatsnew']}\n```", f"**Full description** ({f}/4000)\n```\n{d['full']}\n```"]
    json.dump(L, open(os.path.join(here, 'listings.json'), 'w'), ensure_ascii=False, indent=1)
    open(os.path.join(here, 'LISTINGS.md'), 'w').write('\n'.join(md) + '\n')
    print('OK' if ok else 'LIMIT EXCEEDED')
