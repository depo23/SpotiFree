package com.project.lol.ui.materialui

import java.util.Locale

/**
 * Translations of the Material UI's own texts. English is the key; the other languages follow in the
 * order it, fr, es, pt, tr, ar, ru. Other app languages keep English. Looked up once per string and language.
 */
private val LANGS = listOf("it", "fr", "es", "pt", "tr", "ar", "ru")

private val TABLE: Map<String, List<String>> = mapOf(
    "Scan with a phone signed in to SpotiFree (same Wi-Fi)" to listOf("Scansiona con un telefono collegato a SpotiFree (stesso Wi-Fi)", "Scannez avec un téléphone connecté à SpotiFree (même Wi-Fi)", "Escanea con un móvil con sesión en SpotiFree (mismo Wi-Fi)", "Leia com um telefone conectado ao SpotiFree (mesmo Wi-Fi)", "SpotiFree oturumu açık bir telefonla tarayın (aynı Wi-Fi)", "امسح الرمز بهاتف مسجّل الدخول في SpotiFree (نفس شبكة Wi-Fi)", "Отсканируйте телефоном со входом в SpotiFree (та же Wi-Fi)"),
    "Sign in your TV?" to listOf("Collegare la TV?", "Connecter votre TV ?", "¿Iniciar sesión en tu TV?", "Entrar na sua TV?", "TV'niz oturum açsın mı?", "تسجيل الدخول على التلفاز؟", "Войти на телевизоре?"),
    "This sends your Spotify session to the device at" to listOf("Invia la tua sessione Spotify al dispositivo", "Envoie votre session Spotify à l'appareil", "Envía tu sesión de Spotify al dispositivo", "Envia sua sessão do Spotify ao dispositivo", "Spotify oturumunuz şu cihaza gönderilir:", "سيتم إرسال جلسة Spotify إلى الجهاز", "Ваша сессия Spotify будет отправлена на устройство"),
    "Continue only if you just scanned the code on your own TV." to listOf("Continua solo se hai appena scansionato il codice sulla tua TV.", "Continuez seulement si vous venez de scanner le code sur votre TV.", "Continúa solo si acabas de escanear el código de tu TV.", "Continue só se você acabou de ler o código na sua TV.", "Yalnızca kendi TV'nizdeki kodu az önce taradıysanız devam edin.", "تابع فقط إذا مسحت للتو الرمز على تلفازك.", "Продолжайте, только если вы только что отсканировали код на своём телевизоре."),
    "TV signed in" to listOf("TV collegata", "TV connectée", "TV conectada", "TV conectada", "TV oturum açtı", "تم تسجيل الدخول على التلفاز", "Телевизор подключён"),
    "Could not reach the TV" to listOf("TV non raggiungibile", "TV injoignable", "No se pudo conectar con la TV", "Não foi possível alcançar a TV", "TV'ye ulaşılamadı", "تعذّر الوصول إلى التلفاز", "Не удалось связаться с телевизором"),
    "tv_pointer_hint" to listOf("Sposta il puntatore con le frecce e premi OK per cliccare", "Déplacez le pointeur avec les flèches, appuyez sur OK pour cliquer", "Mueve el puntero con las flechas y pulsa OK para hacer clic", "Mova o ponteiro com as setas e pressione OK para clicar", "İmleci ok tuşlarıyla hareket ettirin, tıklamak için OK tuşuna basın", "حرّك المؤشر بالأسهم واضغط OK للنقر", "Перемещайте указатель стрелками и нажимайте OK для клика"),
    "Play" to listOf("Riproduci", "Lire", "Reproducir", "Reproduzir", "Oynat", "تشغيل", "Играть"),
    "Download" to listOf("Scarica", "Télécharger", "Descargar", "Baixar", "İndir", "تنزيل", "Скачать"),
    "Downloaded" to listOf("Scaricato", "Téléchargé", "Descargado", "Baixado", "İndirildi", "تم التنزيل", "Скачано"),
    "Cancel download" to listOf("Annulla download", "Annuler le téléchargement", "Cancelar descarga", "Cancelar download", "İndirmeyi iptal et", "إلغاء التنزيل", "Отменить загрузку"),
    "Remove downloaded file" to listOf("Rimuovi file scaricato", "Supprimer le fichier téléchargé", "Eliminar archivo descargado", "Remover arquivo baixado", "İndirilen dosyayı kaldır", "حذف الملف المُنزَّل", "Удалить скачанный файл"),
    "Back" to listOf("Indietro", "Retour", "Atrás", "Voltar", "Geri", "رجوع", "Назад"),
    "Close" to listOf("Chiudi", "Fermer", "Cerrar", "Fechar", "Kapat", "إغلاق", "Закрыть"),
    "Home" to listOf("Home", "Accueil", "Inicio", "Início", "Ana sayfa", "الرئيسية", "Главная"),
    "Library" to listOf("Libreria", "Bibliothèque", "Biblioteca", "Biblioteca", "Kitaplık", "المكتبة", "Медиатека"),
    "Search" to listOf("Cerca", "Rechercher", "Buscar", "Pesquisar", "Ara", "بحث", "Поиск"),
    "Share" to listOf("Condividi", "Partager", "Compartir", "Compartilhar", "Paylaş", "مشاركة", "Поделиться"),
    "Share…" to listOf("Condividi…", "Partager…", "Compartir…", "Compartilhar…", "Paylaş…", "مشاركة…", "Поделиться…"),
    "Copy link" to listOf("Copia link", "Copier le lien", "Copiar enlace", "Copiar link", "Bağlantıyı kopyala", "نسخ الرابط", "Копировать ссылку"),
    "Link copied" to listOf("Link copiato", "Lien copié", "Enlace copiado", "Link copiado", "Bağlantı kopyalandı", "تم نسخ الرابط", "Ссылка скопирована"),
    "Like" to listOf("Mi piace", "J'aime", "Me gusta", "Curtir", "Beğen", "إعجاب", "Нравится"),
    "Previous" to listOf("Precedente", "Précédent", "Anterior", "Anterior", "Önceki", "السابق", "Предыдущий"),
    "Next" to listOf("Successivo", "Suivant", "Siguiente", "Próxima", "Sonraki", "التالي", "Следующий"),
    "Pause" to listOf("Pausa", "Pause", "Pausa", "Pausar", "Duraklat", "إيقاف مؤقت", "Пауза"),
    "Sleep timer" to listOf("Timer di spegnimento", "Minuterie de sommeil", "Temporizador de sueño", "Temporizador de sono", "Uyku zamanlayıcısı", "مؤقت النوم", "Таймер сна"),
    "Queue" to listOf("Coda", "File d'attente", "Cola", "Fila", "Sıra", "قائمة الانتظار", "Очередь"),
    "Loading…" to listOf("Caricamento…", "Chargement…", "Cargando…", "Carregando…", "Yükleniyor…", "جارٍ التحميل…", "Загрузка…"),
    "Retry" to listOf("Riprova", "Réessayer", "Reintentar", "Tentar novamente", "Yeniden dene", "إعادة المحاولة", "Повторить"),
    "Web player" to listOf("Web player", "Lecteur web", "Reproductor web", "Player web", "Web oynatıcı", "مشغّل الويب", "Веб-плеер"),
    "Open in web player" to listOf("Apri nel web player", "Ouvrir dans le lecteur web", "Abrir en el reproductor web", "Abrir no player web", "Web oynatıcıda aç", "فتح في مشغّل الويب", "Открыть в веб-плеере"),
    "Your Library" to listOf("La tua libreria", "Votre bibliothèque", "Tu biblioteca", "Sua biblioteca", "Kitaplığın", "مكتبتك", "Ваша медиатека"),
    "Search in Your Library" to listOf("Cerca nella tua libreria", "Rechercher dans votre bibliothèque", "Buscar en tu biblioteca", "Pesquisar na sua biblioteca", "Kitaplığında ara", "ابحث في مكتبتك", "Поиск в медиатеке"),
    "Nothing here" to listOf("Niente qui", "Rien ici", "Nada aquí", "Nada aqui", "Burada hiçbir şey yok", "لا شيء هنا", "Здесь пусто"),
    "Tap to retry" to listOf("Tocca per riprovare", "Touchez pour réessayer", "Toca para reintentar", "Toque para tentar novamente", "Yeniden denemek için dokun", "اضغط لإعادة المحاولة", "Нажмите, чтобы повторить"),
    "Search Spotify" to listOf("Cerca su Spotify", "Rechercher sur Spotify", "Buscar en Spotify", "Pesquisar no Spotify", "Spotify'da ara", "ابحث في Spotify", "Поиск в Spotify"),
    "Clear" to listOf("Cancella", "Effacer", "Borrar", "Limpar", "Temizle", "مسح", "Очистить"),
    "Clear all" to listOf("Cancella tutto", "Tout effacer", "Borrar todo", "Limpar tudo", "Tümünü temizle", "مسح الكل", "Очистить всё"),
    "Recent searches" to listOf("Ricerche recenti", "Recherches récentes", "Búsquedas recientes", "Pesquisas recentes", "Son aramalar", "عمليات البحث الأخيرة", "Недавние запросы"),
    "Find songs, artists, albums and playlists" to listOf("Trova brani, artisti, album e playlist", "Trouvez des titres, artistes, albums et playlists", "Encuentra canciones, artistas, álbumes y listas", "Encontre músicas, artistas, álbuns e playlists", "Şarkı, sanatçı, albüm ve çalma listesi bul", "ابحث عن أغانٍ وفنانين وألبومات وقوائم تشغيل", "Ищите треки, исполнителей, альбомы и плейлисты"),
    "Nothing found" to listOf("Nessun risultato", "Aucun résultat", "Sin resultados", "Nada encontrado", "Sonuç bulunamadı", "لم يتم العثور على شيء", "Ничего не найдено"),
    "Top result" to listOf("Risultato principale", "Meilleur résultat", "Mejor resultado", "Melhor resultado", "En iyi sonuç", "أفضل نتيجة", "Лучший результат"),
    "Now playing" to listOf("In riproduzione", "En cours de lecture", "Reproduciendo", "Tocando agora", "Şimdi çalıyor", "يتم التشغيل الآن", "Сейчас играет"),
    "Nothing is queued after this track" to listOf("Niente in coda dopo questo brano", "Rien en attente après ce titre", "Nada en cola después de esta canción", "Nada na fila depois desta faixa", "Bu parçadan sonra sırada bir şey yok", "لا شيء في قائمة الانتظار بعد هذا المقطع", "После этого трека очередь пуста"),
    "Play or pause" to listOf("Riproduci o pausa", "Lecture ou pause", "Reproducir o pausar", "Reproduzir ou pausar", "Oynat veya duraklat", "تشغيل أو إيقاف مؤقت", "Играть или пауза"),
    "Popular" to listOf("Popolari", "Populaires", "Populares", "Populares", "Popüler", "الأشهر", "Популярное"),
    "Discography" to listOf("Discografia", "Discographie", "Discografía", "Discografia", "Diskografi", "الأعمال الفنية", "Дискография"),
    "Playlists" to listOf("Playlist", "Playlists", "Listas", "Playlists", "Çalma listeleri", "قوائم التشغيل", "Плейлисты"),
    "About" to listOf("Informazioni", "À propos", "Acerca de", "Sobre", "Hakkında", "نبذة", "Об исполнителе"),
    "Follow" to listOf("Segui", "Suivre", "Seguir", "Seguir", "Takip et", "متابعة", "Подписаться"),
    "Following" to listOf("Segui già", "Abonné", "Siguiendo", "Seguindo", "Takip ediliyor", "تتابعه", "Вы подписаны"),
    "plays" to listOf("riproduzioni", "écoutes", "reproducciones", "reproduções", "dinlenme", "تشغيل", "прослушиваний"),
    "Open settings" to listOf("Apri impostazioni", "Ouvrir les paramètres", "Abrir ajustes", "Abrir configurações", "Ayarları aç", "فتح الإعدادات", "Открыть настройки"),
    "Ask me later" to listOf("Chiedimelo più tardi", "Me redemander plus tard", "Preguntar más tarde", "Perguntar depois", "Daha sonra sor", "اسألني لاحقًا", "Спросить позже"),
    "Don't ask again" to listOf("Non chiedere più", "Ne plus demander", "No volver a preguntar", "Não perguntar novamente", "Bir daha sorma", "لا تسأل مرة أخرى", "Больше не спрашивать"),
    "Open Spotify links in SpotiFree?" to listOf("Aprire i link di Spotify in SpotiFree?", "Ouvrir les liens Spotify dans SpotiFree ?", "¿Abrir los enlaces de Spotify en SpotiFree?", "Abrir links do Spotify no SpotiFree?", "Spotify bağlantıları SpotiFree'de açılsın mı?", "فتح روابط Spotify في SpotiFree؟", "Открывать ссылки Spotify в SpotiFree?"),
    "link_dialog_body" to listOf("I link a brani, album, playlist e artisti ora si aprono in un'altra app. Nella schermata successiva scegli «Apri link supportati» (o «Apri per impostazione predefinita») e seleziona tutti i link.", "Les liens vers des titres, albums, playlists et artistes s'ouvrent actuellement dans une autre application. Sur l'écran suivant, choisissez « Ouvrir les liens pris en charge » (ou « Ouvrir par défaut ») et sélectionnez tous les liens.", "Los enlaces a canciones, álbumes, listas y artistas se abren ahora en otra aplicación. En la pantalla siguiente elige «Abrir enlaces compatibles» (o «Abrir de forma predeterminada») y selecciona todos los enlaces.", "Links de músicas, álbuns, playlists e artistas abrem agora em outro app. Na próxima tela, escolha \"Abrir links compatíveis\" (ou \"Abrir por padrão\") e selecione todos os links.", "Parça, albüm, çalma listesi ve sanatçı bağlantıları şu anda başka bir uygulamada açılıyor. Sonraki ekranda \"Desteklenen bağlantıları aç\" (veya \"Varsayılan olarak aç\") seçeneğini seçip tüm bağlantıları işaretleyin.", "تُفتح الآن روابط الأغاني والألبومات وقوائم التشغيل والفنانين في تطبيق آخر. في الشاشة التالية اختر «فتح الروابط المدعومة» (أو «الفتح افتراضيًا») وحدد جميع الروابط.", "Ссылки на треки, альбомы, плейлисты и исполнителей сейчас открываются в другом приложении. На следующем экране выберите «Открывать поддерживаемые ссылки» (или «Открывать по умолчанию») и отметьте все ссылки."),
    "Remove from library" to listOf("Rimuovi dalla libreria", "Retirer de la bibliothèque", "Quitar de la biblioteca", "Remover da biblioteca", "Kitaplıktan kaldır", "إزالة من المكتبة", "Удалить из медиатеки"),
    "Save to library" to listOf("Salva nella libreria", "Ajouter à la bibliothèque", "Guardar en la biblioteca", "Salvar na biblioteca", "Kitaplığa kaydet", "حفظ في المكتبة", "Сохранить в медиатеке"),
    "Downloading…" to listOf("Download in corso…", "Téléchargement…", "Descargando…", "Baixando…", "İndiriliyor…", "جارٍ التنزيل…", "Загрузка…"),
    "Download started" to listOf("Download avviato", "Téléchargement lancé", "Descarga iniciada", "Download iniciado", "İndirme başladı", "بدأ التنزيل", "Загрузка началась"),
    "Download failed" to listOf("Download non riuscito", "Échec du téléchargement", "Error de descarga", "Falha no download", "İndirme başarısız", "فشل التنزيل", "Не удалось скачать"),
    "Spotify link" to listOf("Link Spotify", "Lien Spotify", "Enlace de Spotify", "Link do Spotify", "Spotify bağlantısı", "رابط Spotify", "Ссылка Spotify"),
    "Shuffle" to listOf("Casuale", "Aléatoire", "Aleatorio", "Aleatório", "Karıştır", "عشوائي", "Перемешать"),
    "Repeat" to listOf("Ripeti", "Répéter", "Repetir", "Repetir", "Tekrarla", "تكرار", "Повтор"),
    "End of song" to listOf("Fine del brano", "Fin du titre", "Fin de la canción", "Fim da faixa", "Şarkı sonu", "نهاية الأغنية", "Конец трека"),
    "Songs" to listOf("Brani", "Titres", "Canciones", "Músicas", "Şarkılar", "الأغاني", "Треки"),
    "Artists" to listOf("Artisti", "Artistes", "Artistas", "Artistas", "Sanatçılar", "الفنانون", "Исполнители"),
    "Albums" to listOf("Album", "Albums", "Álbumes", "Álbuns", "Albümler", "الألبومات", "Альбомы"),
    "All" to listOf("Tutto", "Tout", "Todo", "Tudo", "Tümü", "الكل", "Все"),
    "Podcasts" to listOf("Podcast", "Podcasts", "Pódcast", "Podcasts", "Podcast'ler", "بودكاست", "Подкасты"),
    "Podcast" to listOf("Podcast", "Podcast", "Pódcast", "Podcast", "Podcast", "بودكاست", "Подкаст"),
    "Playlist" to listOf("Playlist", "Playlist", "Lista", "Playlist", "Çalma listesi", "قائمة تشغيل", "Плейлист"),
    "Album" to listOf("Album", "Album", "Álbum", "Álbum", "Albüm", "ألبوم", "Альбом"),
    "Artist" to listOf("Artista", "Artiste", "Artista", "Artista", "Sanatçı", "فنان", "Исполнитель"),
    "More" to listOf("Altro", "Plus", "Más", "Mais", "Daha fazla", "المزيد", "Ещё"),
    "Parse error" to listOf("Errore di lettura", "Erreur de lecture", "Error de lectura", "Erro de leitura", "Okuma hatası", "خطأ في القراءة", "Ошибка чтения"),
    "Unexpected answer" to listOf("Risposta inattesa", "Réponse inattendue", "Respuesta inesperada", "Resposta inesperada", "Beklenmeyen yanıt", "استجابة غير متوقعة", "Неожиданный ответ"),
    "No sections" to listOf("Nessuna sezione", "Aucune section", "Sin secciones", "Nenhuma seção", "Bölüm yok", "لا توجد أقسام", "Нет разделов"),
    "No items" to listOf("Nessun elemento", "Aucun élément", "Sin elementos", "Nenhum item", "Öğe yok", "لا توجد عناصر", "Нет элементов"),
    "Pre-saved" to listOf("Pre-salvato", "Pré-enregistré", "Pre-guardado", "Pré-salvo", "Ön kaydedildi", "تم الحفظ المسبق", "Предсохранено"),
    "Could not load" to listOf("Impossibile caricare", "Chargement impossible", "No se pudo cargar", "Não foi possível carregar", "Yüklenemedi", "تعذّر التحميل", "Не удалось загрузить")
)

private const val LINK_BODY = "Links to tracks, albums, playlists and artists open another app right now. " +
    "In the next screen choose \"Open supported links\" (or \"Open by default\") and select all the links."

fun tr(en: String): String {
    if (en == "tv_pointer_hint" && LANGS.indexOf(Locale.getDefault().language) < 0) return "Move the pointer with the arrows, press OK to click"
    if (en == "link_dialog_body" && LANGS.indexOf(Locale.getDefault().language) < 0) return LINK_BODY
    val i = LANGS.indexOf(Locale.getDefault().language)
    return if (i < 0) en else TABLE[en]?.get(i) ?: en
}
