"""Football Career: Pitchbound (new app, online.vibeskill.football.career) 1.0.0 store listings.
Titles and short descriptions keep the relaunch brief's table (keyword data 16 Dec 2026), plus vi and ru.
Rules: title <= 30, short <= 80, full <= 4000 characters. The full description says the whole career is free.
Never: "official", "original", "real", "king", competitor names, real clubs/leagues/competitions/players.
Run to validate and write listings.json + LISTINGS.md.
"""
import json, os, re

L = {}

L['en-GB'] = dict(title="Football Career: Pitchbound",
short="Football career sim: start at 17, play the key moments, become a legend. Offline",
whatsnew="First release of Football Career: Pitchbound. 12 match moments you play yourself, 12 countries, cups, your national team, contracts, awards and a career that is free from start to finish.",
full="""Start at 17 with a small club and play your whole football career. You take the key moments of every match yourself: aim, power, curl. Earn transfers to bigger clubs, a national team call-up, awards and a trophy cabinet. Buy homes, cars and businesses with your wages. Free, offline, no energy, no wait timers, nothing to buy. Contains ads. All clubs and players are invented.

⚽ YOU TAKE THE SHOT
Matches stop at the moments that matter: 3 in a quick match, 5 in a full one. Drag to aim, hold for power and flick sideways to bend it. Your chance updates as you aim, and the odds you see are the true odds.
12 moment types: one-on-ones, edge-of-the-box strikes, long shots, curled free kicks over the wall, penalties, headers from crosses, volleys, rebounds, 2-on-1s where you shoot or pass, through balls, beating your man and last-ditch tackles. Assists count. Every goal comes back in slow motion, and you can share it as a vertical clip.

🌍 12 COUNTRIES, 288 CLUBS
Start in England, Spain, Italy, Germany, France, Brazil, Argentina, Turkey, Mexico, the United States, Indonesia or Vietnam. Three divisions each, with promotion and relegation. Every club is invented, and you can rename any of them.

🏆 CUPS AND YOUR COUNTRY
Cup nights in your country's Founders Cup and the Golden Club Cup, with penalty shoot-outs. Get called up by your national team for the summer tournaments: groups, knockouts and penalties.

📝 CONTRACTS AND TRANSFERS
Offers with length, wage, role, goal bonus and transfer fee. Ask for more (the club may walk away), renew, go on loan or move abroad. Climb from the bench to starter to captain and watch your market value grow.

🥇 AWARDS AND RECORDS
Player of the Month, top scorer, best young player, team of the season and the Golden Pitch gala for the best player in the world. Trophy cabinet, season history, win-draw-loss record, top-scorer tables and career records.

🔥 EVERY DAY A REASON
A daily shot with a streak to keep, three season objectives from your coach, 22 achievements and an all-time ranking of invented legends to climb. Off the pitch, buy a flat, a villa by the sea or a sports car, and invest in a café or your own football school.

📱 LIFE OFF THE PITCH
Your phone buzzes with your agent, coach, captain, fans, sponsors and family. Your answers move your morale, your reputation and three relationships: coach trust gets you picked, squad bond makes your passes land, and the fans lift you at home. Sign sponsors, buy boots that boost your skills and train in short drills: shoot past a keeper, thread passes to a runner, time your sprints.

🎮 YOUR CAREER, YOUR WAY
Pick a playstyle: finisher, playmaker, speedster, powerhouse or balanced. Choose Easy, Normal or Hard before any match. Tap "Why these odds?" to see exactly what sets each chance. Keep three careers in three save slots. When you retire, your legacy gives the next player a head start.

✨ MADE FOR YOUR PHONE
• Plays offline, no connection needed
• Big text and quick turns for a short break
• Runs smoothly on older phones
• 10 languages: English, Portuguese, Spanish, Turkish, Indonesian, French, Italian, German, Vietnamese and Russian
• Optional videos: retake a missed shot, double a bonus, refill fitness or get one more transfer offer

All clubs, leagues, cups, awards and players are invented. The full career is free and supported by ads, which only appear when you are online.""")

en_us = L['en-GB']['full'].replace("football school", "soccer school").replace("football career", "soccer career").replace("Football career", "Soccer career").replace("off the pitch", "off the field").replace("Off the pitch", "Off the field").replace("OFF THE PITCH", "OFF THE FIELD")
L['en-US'] = dict(title="Soccer Career: Pitchbound",
short="Soccer career sim: start at 17, play the key moments, become a legend. Offline",
whatsnew="First release of Pitchbound. 12 match moments you play yourself, 12 countries, cups, your national team, contracts, awards and a soccer career that is free from start to finish.",
full=en_us)

L['pt-BR'] = dict(title="Carreira Futebol: Pitchbound",
short="Jogo de carreira no futebol: treine, decida o lance e vire lenda. Offline.",
whatsnew="Primeira versão de Football Career: Pitchbound. 12 tipos de lance que você joga, 12 países, copas, seleção, contratos, prêmios e uma carreira grátis do início ao fim.",
full="""Viva uma carreira inteira no futebol, de novato de 17 anos a lenda. A carreira toda é grátis: todas as temporadas, todos os países, todas as copas.

⚽ VOCÊ DECIDE O LANCE
Os jogos param nos momentos que importam: 3 num jogo rápido, 5 num jogo completo. Arraste para mirar, segure para dar força e deslize para o lado para dar curva. A chance muda enquanto você mira, e a porcentagem mostrada é a chance verdadeira.
12 tipos de lance: cara a cara, chute da entrada da área, chute de longe, falta com curva por cima da barreira, pênalti, cabeceio após cruzamento, voleio, rebote, 2 contra 1 em que você chuta ou passa, enfiada de bola, drible no zagueiro e carrinho salvador. Assistências contam. Todo gol volta em câmera lenta e você pode compartilhar o vídeo vertical.

🌍 12 PAÍSES, 288 CLUBES
Comece no Brasil, Argentina, México, Estados Unidos, Inglaterra, Espanha, Itália, Alemanha, França, Turquia, Indonésia ou Vietnã. Três divisões em cada um, com acesso e rebaixamento. Todos os clubes são inventados, e você pode renomear qualquer um.

🏆 COPAS E SELEÇÃO
Noites de copa na Copa dos Fundadores do seu país e na Copa Dourada de Clubes, com disputa de pênaltis. Seja convocado pela seleção para os torneios de verão: grupos, mata-mata e pênaltis.

📝 CONTRATOS E TRANSFERÊNCIAS
Propostas com duração, salário, papel no elenco, bônus por gol e valor de transferência. Peça mais (o clube pode desistir), renove, vá emprestado ou jogue no exterior. Saia do banco, vire titular e capitão e veja seu valor de mercado subir.

🥇 PRÊMIOS E RECORDES
Jogador do mês, artilheiro, melhor jogador jovem, seleção da temporada e a gala Golden Pitch do melhor jogador do mundo. Sala de troféus, histórico, vitórias-empates-derrotas, artilharia e recordes da carreira.

🔥 UM MOTIVO TODO DIA
Um chute diário com sequência para manter, três metas da temporada do treinador, 22 conquistas e um ranking de lendas inventadas para escalar. Fora de campo, compre um apartamento, uma mansão à beira-mar ou um carro esportivo, e invista num café ou na sua própria escolinha.

📱 VIDA FORA DE CAMPO
Seu celular recebe mensagens do empresário, treinador, torcida, patrocinadores e família, e suas respostas mexem no moral e na reputação. Assine patrocínios, compre chuteiras que melhoram suas habilidades, treine seis habilidades com um teste de tempo e, ao se aposentar, entre no hall da fama e recomece como garoto da base.

✨ FEITO PARA O SEU CELULAR
• Funciona offline, sem internet
• Letras grandes e rodadas rápidas
• Roda bem em celulares mais simples
• 10 idiomas: português, inglês, espanhol, turco, indonésio, francês, italiano, alemão, vietnamita e russo
• Vídeos opcionais: repetir um chute perdido, dobrar um bônus, recuperar o físico ou ganhar mais uma proposta

Todos os clubes, ligas, copas, prêmios e jogadores são inventados. A carreira completa é grátis e tem anúncios, que só aparecem quando você está online.""")

L['tr-TR'] = dict(title="Futbol Kariyeri: Pitchbound",
short="Futbol kariyer oyunu: antrenman yap, kritik şutu at, efsane ol. İnternetsiz.",
whatsnew="Football Career: Pitchbound'un ilk sürümü. Kendin oynadığın 12 maç anı, 12 ülke, kupalar, milli takım, sözleşmeler, ödüller ve baştan sona ücretsiz bir kariyer.",
full="""17 yaşında bir çaylaktan efsaneye, koca bir futbol kariyeri yaşa. Kariyerin tamamı ücretsiz: her sezon, her ülke, her kupa.

⚽ ŞUTU SEN ATIYORSUN
Maçlar önemli anlarda durur: hızlı maçta 3, tam maçta 5 an. Nişan almak için sürükle, güç için basılı tut, falso için yana kaydır. Nişan aldıkça şansın değişir ve gördüğün oran gerçek orandır.
12 an türü: karşı karşıya, ceza sahası önünden şut, uzaktan şut, barajın üstünden falsolu frikik, penaltı, ortadan kafa, vole, dönen top, şut ya da pas seçtiğin ikiye bir, ara pası, adam eksiltme ve son anda kayarak müdahale. Asistler de sayılır. Her gol ağır çekimde tekrar gelir ve dikey klip olarak paylaşabilirsin.

🌍 12 ÜLKE, 288 KULÜP
Türkiye, İngiltere, İspanya, İtalya, Almanya, Fransa, Brezilya, Arjantin, Meksika, ABD, Endonezya ya da Vietnam'da başla. Her ülkede küme düşme ve yükselmeli üç lig. Tüm kulüpler hayal ürünü ve istediğinin adını değiştirebilirsin.

🏆 KUPALAR VE MİLLİ TAKIM
Ülkenin Kurucular Kupası'nda ve Altın Kulüpler Kupası'nda penaltılı kupa geceleri. Yaz turnuvaları için milli takıma çağrıl: gruplar, eleme turları ve penaltılar.

📝 SÖZLEŞMELER VE TRANSFERLER
Süre, maaş, rol, gol primi ve bonservis içeren teklifler. Daha fazlasını iste (kulüp masadan kalkabilir), sözleşme uzat, kiralık git ya da yurt dışına transfer ol. Yedekten ilk 11'e, oradan kaptanlığa yüksel ve piyasa değerinin arttığını gör.

🥇 ÖDÜLLER VE REKORLAR
Ayın oyuncusu, gol kralı, en iyi genç oyuncu, sezonun takımı ve dünyanın en iyisi için Golden Pitch galası. Kupa dolabı, sezon geçmişi, galibiyet-beraberlik-mağlubiyet, gol krallığı tablosu ve kariyer rekorları.

🔥 HER GÜN BİR SEBEP
Serisini koruyacağın günlük şut, hocandan üç sezon hedefi, 22 başarım ve tırmanacağın hayali efsanelerle tüm zamanlar sıralaması. Saha dışında daire, deniz kenarında villa ya da spor araba al; bir kafeye ya da kendi futbol okuluna yatırım yap.

📱 SAHA DIŞINDA HAYAT
Menajerin, hocan, taraftarlar, sponsorlar ve ailen telefonunu çaldırır; cevapların moralini ve itibarını değiştirir. Sponsorlarla anlaş, yeteneklerini artıran kramponlar al, altı yeteneği zamanlama antrenmanıyla geliştir, emekli olunca şeref listesine gir ve akademiden yeni bir genç olarak yeniden başla.

✨ TELEFONUN İÇİN
• İnternetsiz oynanır
• Büyük yazılar ve kısa molalara uygun hızlı turlar
• Eski telefonlarda da akıcı
• 10 dil: Türkçe, İngilizce, Portekizce, İspanyolca, Endonezce, Fransızca, İtalyanca, Almanca, Vietnamca ve Rusça
• İsteğe bağlı videolar: kaçan şutu tekrar at, primi ikiye katla, kondisyonunu doldur ya da bir transfer teklifi daha al

Tüm kulüpler, ligler, kupalar, ödüller ve oyuncular hayal ürünüdür. Kariyerin tamamı ücretsizdir ve reklamlarla desteklenir; reklamlar sadece internete bağlıyken görünür.""")

es_full = """Vive una carrera de fútbol entera, de novato de 17 años a leyenda. Toda la carrera es gratis: cada temporada, cada país, cada copa.

⚽ TÚ DECIDES LA JUGADA
Los partidos se detienen en los momentos clave: 3 en un partido rápido y 5 en uno completo. Arrastra para apuntar, mantén pulsado para la potencia y desliza hacia un lado para darle efecto. La probabilidad cambia mientras apuntas y la que ves es la verdadera.
12 tipos de jugada: mano a mano, disparo desde la frontal, tiro lejano, falta con rosca por encima de la barrera, penalti, cabezazo tras centro, volea, rechace, 2 contra 1 en el que tiras o pasas, pase al hueco, regate al defensa y entrada salvadora. Las asistencias cuentan. Cada gol vuelve a cámara lenta y puedes compartirlo como vídeo vertical.

🌍 12 PAÍSES, 288 CLUBES
Empieza en México, Argentina, España, Brasil, Estados Unidos, Inglaterra, Italia, Alemania, Francia, Turquía, Indonesia o Vietnam. Tres divisiones en cada uno, con ascensos y descensos. Todos los clubes son inventados y puedes cambiar el nombre de cualquiera.

🏆 COPAS Y TU SELECCIÓN
Noches de copa en la Copa de los Fundadores de tu país y en la Copa Dorada de Clubes, con tandas de penaltis. Recibe la convocatoria de tu selección para los torneos de verano: grupos, eliminatorias y penaltis.

📝 CONTRATOS Y FICHAJES
Ofertas con duración, sueldo, rol, prima por gol y traspaso. Pide más (el club puede retirarse), renueva, sal cedido o juega en el extranjero. Pasa del banquillo a titular y a capitán y mira cómo sube tu valor de mercado.

🥇 PREMIOS Y RÉCORDS
Jugador del mes, máximo goleador, mejor jugador joven, equipo de la temporada y la gala Golden Pitch al mejor jugador del mundo. Vitrina de trofeos, historial, victorias-empates-derrotas, tabla de goleadores y récords de tu carrera.

🔥 UN MOTIVO CADA DÍA
Un tiro diario con una racha que mantener, tres objetivos de temporada de tu entrenador, 22 logros y una clasificación histórica de leyendas inventadas que escalar. Fuera del campo, compra un piso, una villa junto al mar o un deportivo, e invierte en un café o en tu propia escuela de fútbol.

📱 LA VIDA FUERA DEL CAMPO
Tu móvil suena con mensajes de tu agente, tu entrenador, la afición, los patrocinadores y tu familia, y tus respuestas cambian tu moral y tu reputación. Firma patrocinios, compra botas que mejoran tus habilidades, entrena seis habilidades con un ejercicio de ritmo y, al retirarte, entra en el salón de la fama y vuelve a empezar como chico de la cantera.

✨ HECHO PARA TU MÓVIL
• Se juega sin conexión
• Letra grande y turnos rápidos para cualquier pausa
• Funciona bien en móviles sencillos
• 10 idiomas: español, inglés, portugués, turco, indonesio, francés, italiano, alemán, vietnamita y ruso
• Vídeos opcionales: repetir un disparo fallado, duplicar una prima, recuperar el físico o recibir otra oferta de fichaje

Todos los clubes, ligas, copas, premios y jugadores son inventados. La carrera completa es gratis y se financia con anuncios, que solo aparecen cuando estás conectado."""
L['es-419'] = dict(title="Carrera de Fútbol: Pitchbound", short="Juego de carrera de fútbol: entrena, define la jugada y sé leyenda. Offline.",
whatsnew="Primera versión de Football Career: Pitchbound. 12 tipos de jugada que juegas tú, 12 países, copas, tu selección, contratos, premios y una carrera gratis de principio a fin.", full=es_full)
L['es-ES'] = dict(L['es-419'])

L['id'] = dict(title="Karier Sepak Bola: Pitchbound",
short="Game karier sepak bola: latihan, ambil tembakan penentu, jadi legenda. Offline.",
whatsnew="Rilis pertama Football Career: Pitchbound. 12 jenis momen yang kamu mainkan sendiri, 12 negara, piala, tim nasional, kontrak, penghargaan, dan karier gratis dari awal sampai akhir.",
full="""Jalani karier sepak bola utuh, dari pemain muda 17 tahun sampai legenda. Seluruh karier gratis: setiap musim, setiap negara, setiap piala.

⚽ KAMU YANG MENENDANG
Laga berhenti di momen penting: 3 di laga cepat, 5 di laga penuh. Geser untuk membidik, tahan untuk tenaga, dan usap ke samping untuk memberi lengkungan. Peluangmu berubah saat membidik, dan angka yang kamu lihat adalah peluang yang sebenarnya.
12 jenis momen: satu lawan satu, tembakan dari depan kotak penalti, tembakan jarak jauh, tendangan bebas melengkung di atas pagar, penalti, sundulan dari umpan silang, voli, bola muntah, 2 lawan 1 saat kamu menembak atau mengumpan, umpan terobosan, melewati bek, dan tekel penyelamat. Assist ikut dihitung. Setiap gol diputar ulang dengan gerak lambat dan bisa kamu bagikan sebagai klip vertikal.

🌍 12 NEGARA, 288 KLUB
Mulai di Indonesia, Vietnam, Inggris, Spanyol, Italia, Jerman, Prancis, Brasil, Argentina, Turki, Meksiko, atau Amerika Serikat. Tiga divisi di tiap negara, lengkap dengan promosi dan degradasi. Semua klub fiktif, dan kamu bisa mengganti nama klub mana pun.

🏆 PIALA DAN TIM NASIONAL
Malam piala di Piala Pendiri negaramu dan Piala Emas Klub, lengkap dengan adu penalti. Dipanggil tim nasional untuk turnamen musim panas: fase grup, gugur, dan penalti.

📝 KONTRAK DAN TRANSFER
Tawaran dengan durasi, gaji, peran, bonus gol, dan biaya transfer. Minta lebih (klub bisa mundur), perpanjang kontrak, dipinjamkan, atau pindah ke luar negeri. Naik dari bangku cadangan ke starter lalu kapten, dan lihat nilai pasarmu naik.

🥇 PENGHARGAAN DAN REKOR
Pemain terbaik bulan ini, top skor, pemain muda terbaik, tim terbaik musim ini, dan gala Golden Pitch untuk pemain terbaik dunia. Lemari trofi, riwayat musim, rekor menang-seri-kalah, tabel top skor, dan rekor karier.

🔥 ALASAN SETIAP HARI
Tembakan harian dengan rentetan yang harus dijaga, tiga target musim dari pelatih, 22 pencapaian, dan peringkat sepanjang masa berisi legenda fiktif untuk didaki. Di luar lapangan, beli apartemen, vila tepi laut, atau mobil sport, dan berinvestasi di kafe atau sekolah sepak bolamu sendiri.

📱 KEHIDUPAN DI LUAR LAPANGAN
Ponselmu dipenuhi pesan dari agen, pelatih, fans, sponsor, dan keluarga, dan jawabanmu mengubah moral serta reputasi. Teken sponsor, beli sepatu yang menambah skill, latih enam skill dengan latihan timing, lalu pensiun ke hall of fame dan mulai lagi sebagai anak akademi.

✨ DIBUAT UNTUK PONSELMU
• Bisa dimainkan offline
• Teks besar dan giliran cepat untuk waktu senggang
• Lancar di ponsel lama
• 10 bahasa: Indonesia, Inggris, Portugis, Spanyol, Turki, Prancis, Italia, Jerman, Vietnam, dan Rusia
• Video opsional: ulangi tembakan yang gagal, gandakan bonus, pulihkan kebugaran, atau dapatkan satu tawaran transfer lagi

Semua klub, liga, piala, penghargaan, dan pemain adalah fiktif. Seluruh karier gratis dan didukung iklan, yang hanya muncul saat kamu online.""")

L['fr-FR'] = dict(title="Carrière Football: Pitchbound",
short="Carrière foot : entraîne-toi, frappe au bon moment, deviens légende. Hors ligne.",
whatsnew="Première version de Football Career: Pitchbound. 12 types d'actions que tu joues toi-même, 12 pays, des coupes, ta sélection, des contrats, des récompenses et une carrière gratuite du début à la fin.",
full="""Vis une carrière de footballeur complète, de jeune espoir de 17 ans à légende. Toute la carrière est gratuite : chaque saison, chaque pays, chaque coupe.

⚽ C'EST TOI QUI TIRES
Les matchs s'arrêtent sur les actions qui comptent : 3 dans un match rapide, 5 dans un match complet. Glisse pour viser, maintiens pour la puissance et donne un coup sur le côté pour l'enrouler. Ta chance évolue pendant que tu vises, et le pourcentage affiché est la vraie probabilité.
12 types d'actions : face-à-face, frappe à l'entrée de la surface, frappe de loin, coup franc enroulé au-dessus du mur, penalty, tête sur centre, volée, ballon repoussé, deux contre un où tu frappes ou tu passes, passe en profondeur, dribble du défenseur et tacle de la dernière chance. Les passes décisives comptent. Chaque but revient au ralenti et tu peux le partager en clip vertical.

🌍 12 PAYS, 288 CLUBS
Commence en France, en Angleterre, en Espagne, en Italie, en Allemagne, au Brésil, en Argentine, en Turquie, au Mexique, aux États-Unis, en Indonésie ou au Viêt Nam. Trois divisions par pays, avec montées et descentes. Tous les clubs sont inventés et tu peux renommer celui que tu veux.

🏆 COUPES ET SÉLECTION
Soirées de coupe dans la Coupe des fondateurs de ton pays et la Coupe d'or des clubs, avec tirs au but. Sois appelé en sélection pour les tournois d'été : poules, élimination directe et tirs au but.

📝 CONTRATS ET TRANSFERTS
Des offres avec durée, salaire, rôle, prime de but et indemnité de transfert. Demande plus (le club peut se retirer), prolonge, pars en prêt ou à l'étranger. Passe du banc à titulaire puis capitaine et regarde ta valeur marchande grimper.

🥇 RÉCOMPENSES ET RECORDS
Joueur du mois, meilleur buteur, meilleur jeune joueur, équipe de la saison et le gala Golden Pitch du meilleur joueur du monde. Armoire à trophées, historique, bilan victoires-nuls-défaites, classement des buteurs et records de carrière.

🔥 UNE RAISON CHAQUE JOUR
Un tir du jour avec une série à tenir, trois objectifs de saison fixés par ton entraîneur, 22 succès et un classement historique de légendes inventées à gravir. Hors du terrain, achète un appartement, une villa en bord de mer ou une voiture de sport, et investis dans un café ou ta propre école de football.

📱 LA VIE HORS DU TERRAIN
Ton téléphone vibre avec ton agent, ton entraîneur, les supporters, les sponsors et ta famille, et tes réponses changent ton moral et ta réputation. Signe des sponsors, achète des crampons qui boostent tes compétences, travaille six compétences avec un exercice de timing, puis entre au panthéon et recommence comme gamin du centre de formation.

✨ PENSÉ POUR TON TÉLÉPHONE
• Se joue hors ligne
• Gros caractères et tours rapides pour une petite pause
• Fluide sur les téléphones plus anciens
• 10 langues : français, anglais, portugais, espagnol, turc, indonésien, italien, allemand, vietnamien et russe
• Vidéos facultatives : retenter un tir manqué, doubler une prime, retrouver la forme ou obtenir une offre de transfert de plus

Tous les clubs, ligues, coupes, récompenses et joueurs sont inventés. La carrière complète est gratuite et financée par la publicité, qui n'apparaît que lorsque tu es en ligne.""")

L['it-IT'] = dict(title="Carriera Calcio: Pitchbound",
short="Gioco di carriera calcio: allenati, decidi l'azione, diventa leggenda. Offline.",
whatsnew="Prima versione di Football Career: Pitchbound. 12 tipi di momenti da giocare in prima persona, 12 paesi, coppe, la tua nazionale, contratti, premi e una carriera gratuita dall'inizio alla fine.",
full="""Vivi un'intera carriera da calciatore, da ragazzo di 17 anni a leggenda. Tutta la carriera è gratis: ogni stagione, ogni paese, ogni coppa.

⚽ IL TIRO È TUO
Le partite si fermano nei momenti che contano: 3 in una partita veloce, 5 in una partita intera. Trascina per mirare, tieni premuto per la potenza e scorri di lato per dare effetto. La probabilità cambia mentre miri e quella che vedi è la probabilità vera.
12 tipi di momenti: uno contro uno, tiro dal limite, tiro da lontano, punizione a giro sopra la barriera, rigore, colpo di testa su cross, tiro al volo, ribattuta, due contro uno in cui tiri o passi, filtrante, dribbling sul difensore e scivolata all'ultimo secondo. Gli assist contano. Ogni gol torna al rallentatore e puoi condividerlo come clip verticale.

🌍 12 PAESI, 288 SQUADRE
Inizia in Italia, Inghilterra, Spagna, Germania, Francia, Brasile, Argentina, Turchia, Messico, Stati Uniti, Indonesia o Vietnam. Tre divisioni per paese, con promozioni e retrocessioni. Tutte le squadre sono inventate e puoi rinominare quella che vuoi.

🏆 COPPE E NAZIONALE
Serate di coppa nella Coppa dei Fondatori del tuo paese e nella Coppa d'Oro dei Club, con i rigori. Fatti convocare in nazionale per i tornei estivi: gironi, eliminazione diretta e rigori.

📝 CONTRATTI E TRASFERIMENTI
Offerte con durata, stipendio, ruolo, premio gol e cartellino. Chiedi di più (il club può ritirarsi), rinnova, vai in prestito o all'estero. Passa dalla panchina a titolare e poi capitano e guarda salire il tuo valore di mercato.

🥇 PREMI E RECORD
Giocatore del mese, capocannoniere, miglior giovane, squadra della stagione e il gala Golden Pitch per il miglior giocatore del mondo. Bacheca, storico delle stagioni, vittorie-pareggi-sconfitte, classifica marcatori e record di carriera.

🔥 UN MOTIVO OGNI GIORNO
Un tiro del giorno con una serie da tenere viva, tre obiettivi stagionali dal tuo allenatore, 22 traguardi e una classifica di leggende inventate da scalare. Fuori dal campo compra un appartamento, una villa sul mare o un'auto sportiva, e investi in un bar o nella tua scuola calcio.

📱 LA VITA FUORI DAL CAMPO
Il telefono squilla con agente, allenatore, tifosi, sponsor e famiglia, e le tue risposte cambiano morale e reputazione. Firma con gli sponsor, compra scarpini che migliorano le abilità, allena sei abilità con un esercizio di tempismo e, a fine carriera, entra nella hall of fame e ricomincia come ragazzo del vivaio.

✨ FATTO PER IL TUO TELEFONO
• Si gioca offline
• Testo grande e turni veloci per una pausa breve
• Fluido anche sui telefoni meno recenti
• 10 lingue: italiano, inglese, portoghese, spagnolo, turco, indonesiano, francese, tedesco, vietnamita e russo
• Video facoltativi: ripeti un tiro sbagliato, raddoppia un premio, recupera la forma o ottieni un'altra offerta di trasferimento

Tutte le squadre, i campionati, le coppe, i premi e i giocatori sono inventati. La carriera completa è gratuita e supportata da pubblicità, che appare solo quando sei online.""")

L['de-DE'] = dict(title="Fußball Karriere: Pitchbound",
short="Fußballkarriere: trainiere, triff im Moment, der zählt, werde Legende. Offline.",
whatsnew="Erste Version von Football Career: Pitchbound. 12 Spielszenen, die du selbst spielst, 12 Länder, Pokale, deine Nationalmannschaft, Verträge, Auszeichnungen und eine Karriere, die von Anfang bis Ende kostenlos ist.",
full="""Erlebe eine ganze Fußballkarriere, vom 17-jährigen Talent bis zur Legende. Die komplette Karriere ist kostenlos: jede Saison, jedes Land, jeder Pokal.

⚽ DU NIMMST DEN SCHUSS
Spiele halten in den entscheidenden Szenen an: 3 im schnellen Spiel, 5 im ganzen Spiel. Ziehe zum Zielen, halte für die Schusskraft und wische zur Seite für Effet. Deine Chance ändert sich beim Zielen, und die angezeigte Chance ist die echte.
12 Szenen: Eins gegen eins, Schuss von der Strafraumgrenze, Fernschuss, Freistoß mit Effet über die Mauer, Elfmeter, Kopfball nach Flanke, Volley, Abpraller, zwei gegen einen mit Schuss oder Pass, Steilpass, Dribbling gegen den Verteidiger und Grätsche in letzter Sekunde. Vorlagen zählen. Jedes Tor kommt in Zeitlupe zurück und lässt sich als Hochformat-Clip teilen.

🌍 12 LÄNDER, 288 VEREINE
Starte in Deutschland, England, Spanien, Italien, Frankreich, Brasilien, Argentinien, der Türkei, Mexiko, den USA, Indonesien oder Vietnam. Drei Ligen pro Land mit Auf- und Abstieg. Alle Vereine sind erfunden, und du kannst jeden umbenennen.

🏆 POKALE UND NATIONALTEAM
Pokalabende im Gründerpokal deines Landes und im Goldenen Klub-Pokal, mit Elfmeterschießen. Lass dich für die Sommerturniere ins Nationalteam berufen: Gruppen, K.-o.-Runden und Elfmeter.

📝 VERTRÄGE UND TRANSFERS
Angebote mit Laufzeit, Gehalt, Rolle, Torprämie und Ablöse. Verlange mehr (der Verein kann abspringen), verlängere, geh auf Leihbasis oder ins Ausland. Vom Ersatzspieler zum Stammspieler und Kapitän, während dein Marktwert steigt.

🥇 AUSZEICHNUNGEN UND REKORDE
Spieler des Monats, Torschützenkönig, bester junger Spieler, Team der Saison und die Golden-Pitch-Gala für den besten Spieler der Welt. Trophäenschrank, Saisonverlauf, Sieg-Remis-Niederlage-Bilanz, Torjägerliste und Karriererekorde.

🔥 JEDEN TAG EIN GRUND
Ein Tagesschuss mit einer Serie, die du halten willst, drei Saisonziele vom Trainer, 22 Erfolge und eine ewige Rangliste erfundener Legenden zum Erklimmen. Neben dem Platz kaufst du eine Wohnung, eine Villa am Meer oder einen Sportwagen und investierst in ein Café oder deine eigene Fußballschule.

📱 LEBEN NEBEN DEM PLATZ
Dein Handy meldet sich mit Berater, Trainer, Fans, Sponsoren und Familie, und deine Antworten verändern Moral und Ruf. Unterschreibe bei Sponsoren, kaufe Schuhe, die deine Fähigkeiten verbessern, trainiere sechs Fähigkeiten mit einer Timing-Übung und starte nach dem Karriereende in der Ruhmeshalle neu als Talent aus der Jugend.

✨ FÜR DEIN HANDY GEMACHT
• Offline spielbar
• Große Schrift und schnelle Runden für kurze Pausen
• Läuft flüssig auf älteren Handys
• 10 Sprachen: Deutsch, Englisch, Portugiesisch, Spanisch, Türkisch, Indonesisch, Französisch, Italienisch, Vietnamesisch und Russisch
• Freiwillige Videos: verschossenen Schuss wiederholen, Prämie verdoppeln, Fitness auffüllen oder ein weiteres Transferangebot bekommen

Alle Vereine, Ligen, Pokale, Auszeichnungen und Spieler sind erfunden. Die komplette Karriere ist kostenlos und durch Werbung finanziert, die nur erscheint, wenn du online bist.""")

L['vi'] = dict(title="Sự Nghiệp Bóng Đá: Pitchbound",
short="Game sự nghiệp bóng đá: tập luyện, sút quyết định, thành huyền thoại. Offline.",
whatsnew="Phiên bản đầu tiên của Football Career: Pitchbound. 12 loại tình huống do bạn tự chơi, 12 quốc gia, các cúp, đội tuyển quốc gia, hợp đồng, giải thưởng và sự nghiệp miễn phí từ đầu đến cuối.",
full="""Sống trọn một sự nghiệp bóng đá, từ cầu thủ trẻ 17 tuổi đến huyền thoại. Toàn bộ sự nghiệp đều miễn phí: mọi mùa giải, mọi quốc gia, mọi cúp.

⚽ BẠN LÀ NGƯỜI DỨT ĐIỂM
Trận đấu dừng lại ở những khoảnh khắc quan trọng: 3 tình huống ở trận nhanh, 5 ở trận đầy đủ. Kéo để ngắm, giữ để lấy lực và vuốt ngang để bóng xoáy. Cơ hội thay đổi khi bạn ngắm, và con số bạn thấy là cơ hội thật sự.
12 loại tình huống: đối mặt thủ môn, sút ngoài vòng cấm, sút xa, đá phạt cong qua hàng rào, phạt đền, đánh đầu từ quả tạt, vô lê, bóng bật ra, 2 đánh 1 khi bạn tự sút hoặc chuyền, chọc khe, qua người hậu vệ và xoạc bóng cứu thua. Kiến tạo cũng được tính. Mỗi bàn thắng được chiếu chậm và bạn có thể chia sẻ thành clip dọc.

🌍 12 QUỐC GIA, 288 CÂU LẠC BỘ
Bắt đầu ở Việt Nam, Indonesia, Anh, Tây Ban Nha, Ý, Đức, Pháp, Brazil, Argentina, Thổ Nhĩ Kỳ, Mexico hoặc Mỹ. Mỗi nước có ba hạng đấu với thăng hạng và xuống hạng. Mọi câu lạc bộ đều là hư cấu và bạn có thể đổi tên bất kỳ câu lạc bộ nào.

🏆 CÚP VÀ ĐỘI TUYỂN
Những đêm cúp ở Cúp Nhà sáng lập của nước bạn và Cúp Vàng các CLB, có cả loạt sút luân lưu. Được triệu tập lên đội tuyển cho các giải mùa hè: vòng bảng, loại trực tiếp và luân lưu.

📝 HỢP ĐỒNG VÀ CHUYỂN NHƯỢNG
Lời mời với thời hạn, lương, vai trò, thưởng bàn thắng và phí chuyển nhượng. Đòi thêm (CLB có thể rút lui), gia hạn, đi mượn hoặc ra nước ngoài thi đấu. Từ dự bị lên đá chính rồi làm đội trưởng, và nhìn giá trị chuyển nhượng tăng lên.

🥇 GIẢI THƯỞNG VÀ KỶ LỤC
Cầu thủ xuất sắc tháng, vua phá lưới, cầu thủ trẻ xuất sắc, đội hình tiêu biểu mùa và gala Golden Pitch cho cầu thủ hay nhất thế giới. Tủ danh hiệu, lịch sử mùa giải, thắng-hòa-thua, bảng xếp hạng ghi bàn và kỷ lục sự nghiệp.

🔥 MỖI NGÀY MỘT LÝ DO
Cú sút mỗi ngày với chuỗi cần giữ, ba mục tiêu mùa giải từ HLV, 22 thành tích và bảng xếp hạng mọi thời đại với các huyền thoại hư cấu để chinh phục. Ngoài sân cỏ, mua căn hộ, biệt thự bên biển hay xe thể thao, và đầu tư vào quán cà phê hoặc trường bóng đá của riêng bạn.

📱 CUỘC SỐNG NGOÀI SÂN CỎ
Điện thoại của bạn liên tục có tin từ người đại diện, HLV, người hâm mộ, nhà tài trợ và gia đình, và câu trả lời sẽ thay đổi tinh thần lẫn danh tiếng. Ký nhà tài trợ, mua giày tăng kỹ năng, luyện sáu kỹ năng với bài tập căn thời điểm, rồi giải nghệ vào đại sảnh danh vọng và bắt đầu lại như một cậu bé học viện.

✨ DÀNH CHO ĐIỆN THOẠI CỦA BẠN
• Chơi offline, không cần mạng
• Chữ to và lượt chơi nhanh cho những phút nghỉ ngắn
• Chạy mượt trên máy cũ
• 10 ngôn ngữ: tiếng Việt, Anh, Bồ Đào Nha, Tây Ban Nha, Thổ Nhĩ Kỳ, Indonesia, Pháp, Ý, Đức và Nga
• Video tùy chọn: sút lại cú hỏng, nhân đôi tiền thưởng, hồi thể lực hoặc nhận thêm một lời mời chuyển nhượng

Mọi câu lạc bộ, giải đấu, cúp, giải thưởng và cầu thủ đều là hư cấu. Toàn bộ sự nghiệp miễn phí và có quảng cáo, chỉ xuất hiện khi bạn trực tuyến.""")

L['ru-RU'] = dict(title="Футбольная карьера: Pitchbound",
short="Футбольная карьера: тренируйся, решай исход матча и стань легендой. Офлайн.",
whatsnew="Первая версия Football Career: Pitchbound. 12 типов эпизодов, которые ты играешь сам, 12 стран, кубки, сборная, контракты, награды и карьера, бесплатная от начала до конца.",
full="""Проживи целую футбольную карьеру: от 17-летнего новичка до легенды. Вся карьера бесплатна: каждый сезон, каждая страна, каждый кубок.

⚽ БЬЁШЬ ТЫ
Матчи останавливаются в ключевые моменты: 3 эпизода в быстром матче, 5 в полном. Проведи пальцем, чтобы прицелиться, удерживай для силы удара и смахни вбок, чтобы закрутить мяч. Шанс меняется, пока ты целишься, и показанный процент — это настоящий шанс.
12 типов эпизодов: выход один на один, удар с границы штрафной, дальний удар, закрученный штрафной через стенку, пенальти, удар головой после навеса, удар с лёта, добивание, два в одного, где ты бьёшь или пасуешь, пас в разрез, обводка защитника и подкат в последний момент. Голевые передачи тоже считаются. Каждый гол показывается в замедленном повторе, и им можно поделиться в виде вертикального клипа.

🌍 12 СТРАН, 288 КЛУБОВ
Начни в Англии, Испании, Италии, Германии, Франции, Бразилии, Аргентине, Турции, Мексике, США, Индонезии или Вьетнаме. В каждой стране три дивизиона с повышением и вылетом. Все клубы вымышленные, и любой из них можно переименовать.

🏆 КУБКИ И СБОРНАЯ
Кубковые вечера в Кубке основателей твоей страны и в Золотом клубном кубке, с сериями пенальти. Получи вызов в сборную на летние турниры: групповой этап, плей-офф и пенальти.

📝 КОНТРАКТЫ И ТРАНСФЕРЫ
Предложения со сроком, зарплатой, ролью, бонусом за гол и суммой трансфера. Проси больше (клуб может уйти), продлевай контракт, уходи в аренду или за границу. Пройди путь от запасного до игрока основы и капитана и смотри, как растёт твоя рыночная стоимость.

🥇 НАГРАДЫ И РЕКОРДЫ
Игрок месяца, лучший бомбардир, лучший молодой игрок, команда сезона и гала Golden Pitch для лучшего игрока мира. Витрина трофеев, история сезонов, победы-ничьи-поражения, таблица бомбардиров и рекорды карьеры.

🔥 ПОВОД ВЕРНУТЬСЯ КАЖДЫЙ ДЕНЬ
Удар дня с серией, которую жалко прерывать, три цели сезона от тренера, 22 достижения и рейтинг вымышленных легенд всех времён. Вне поля купи квартиру, виллу у моря или спорткар и вложись в кафе или собственную футбольную школу.

📱 ЖИЗНЬ ВНЕ ПОЛЯ
Тебе пишут агент, тренер, фанаты, спонсоры и семья, и твои ответы влияют на настрой и репутацию. Подписывай спонсоров, покупай бутсы, которые усиливают навыки, прокачивай шесть навыков с упражнением на реакцию, а после завершения карьеры попади в зал славы и начни заново как воспитанник академии.

✨ СДЕЛАНО ДЛЯ ТЕЛЕФОНА
• Играй без интернета
• Крупный текст и быстрые ходы для короткого перерыва
• Работает плавно даже на старых телефонах
• 10 языков: русский, английский, португальский, испанский, турецкий, индонезийский, французский, итальянский, немецкий и вьетнамский
• Видео по желанию: перебить незабитый удар, удвоить бонус, восстановить форму или получить ещё одно трансферное предложение

Все клубы, лиги, кубки, награды и игроки вымышленные. Вся карьера бесплатна и поддерживается рекламой, которая появляется только при подключении к интернету.""")

BANNED = re.compile(r"\b(official|original|real|king|asli)\b", re.I)

if __name__ == '__main__':
    here = os.path.dirname(os.path.abspath(__file__))
    ok = True
    md = ["# Football Career: Pitchbound 1.0.0 store listings (generated by listings.py)\n",
          "Do not change title or short description for 30 days after release (owner rule). Test only screenshots and icon.\n"]
    for loc, d in L.items():
        t, s, f, w = len(d['title']), len(d['short']), len(d['full']), len(d['whatsnew'])
        flag = (t > 30) or (s > 80) or (f > 4000) or (w > 500)
        bad = [m.group(0) for k in ('title', 'short', 'full', 'whatsnew') for m in BANNED.finditer(d[k])]
        free = any(x in d['full'].lower() for x in ['free', 'grátis', 'gratis', 'ücretsiz', 'gratuit', 'kostenlos', 'miễn phí', 'бесплат'])
        ok &= not flag and not bad and free
        print(f"{loc:6} title {t:2}/30  short {s:2}/80  full {f:4}/4000  new {w:3}/500 {'!!' if flag else ''} {'BANNED ' + str(bad) if bad else ''} {'' if free else 'NO FREE'}")
        md += [f"\n## {loc}\n", f"**Title** ({t}/30)\n```\n{d['title']}\n```", f"**Short description** ({s}/80)\n```\n{d['short']}\n```",
               f"**What's new 1.0.0** ({w}/500)\n```\n{d['whatsnew']}\n```", f"**Full description** ({f}/4000)\n```\n{d['full']}\n```"]
    json.dump(L, open(os.path.join(here, 'listings.json'), 'w'), ensure_ascii=False, indent=1)
    open(os.path.join(here, 'LISTINGS.md'), 'w').write('\n'.join(md) + '\n')
    print('OK' if ok else 'PROBLEM')
