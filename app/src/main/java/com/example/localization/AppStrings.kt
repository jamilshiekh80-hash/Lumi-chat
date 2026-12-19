package com.example.localization

data class LanguageOption(
    val code: String,
    val name: String,
    val nativeName: String,
    val flag: String,
    val isRtl: Boolean = false
)

val SupportedLanguages = listOf(
    LanguageOption("en", "English", "English", "🇬🇧"),
    LanguageOption("ur", "Urdu", "اردو", "🇵🇰", isRtl = true),
    LanguageOption("ar", "Arabic", "العربية", "🇸🇦", isRtl = true),
    LanguageOption("es", "Spanish", "Español", "🇪🇸"),
    LanguageOption("fr", "French", "Français", "🇫🇷"),
    LanguageOption("de", "German", "Deutsch", "🇩🇪"),
    LanguageOption("it", "Italian", "Italiano", "🇮🇹"),
    LanguageOption("pt", "Portuguese", "Português", "🇧🇷"),
    LanguageOption("tr", "Turkish", "Türkçe", "🇹🇷"),
    LanguageOption("zh", "Chinese Simplified", "简体中文", "🇨🇳"),
    LanguageOption("ja", "Japanese", "日本語", "🇯🇵"),
    LanguageOption("ko", "Korean", "한국어", "🇰🇷"),
    LanguageOption("hi", "Hindi", "हिन्दी", "🇮🇳"),
    LanguageOption("bn", "Bengali", "বাংলা", "🇧🇩"),
    LanguageOption("ru", "Russian", "Русский", "🇷🇺"),
    LanguageOption("id", "Indonesian", "Bahasa Indonesia", "🇮🇩")
)

fun findLanguage(code: String): LanguageOption =
    SupportedLanguages.firstOrNull { it.code == code } ?: SupportedLanguages.first()

data class LocalizedCopy(
    val chats: String,
    val friends: String,
    val discover: String,
    val calls: String,
    val profile: String,
    val searchChats: String,
    val newChat: String,
    val newGroup: String,
    val messageHint: String,
    val send: String,
    val translate: String,
    val showOriginal: String,
    val stickers: String,
    val chatTheme: String,
    val settings: String,
    val signOut: String,
    val online: String,
    val offline: String,
    val accept: String,
    val reject: String,
    val addFriend: String,
    val requested: String,
    val emptyChatsTitle: String,
    val emptyChatsBody: String,
    val welcomeTagline: String,
    val signInGoogle: String
)

fun localizedStrings(code: String): LocalizedCopy = when (code) {
    "ur" -> LocalizedCopy(
        chats = "چیٹس", friends = "دوست", discover = "دریافت", calls = "کالز", profile = "پروفائل",
        searchChats = "چیٹس تلاش کریں...", newChat = "نئی چیٹ", newGroup = "نیا گروپ",
        messageHint = "پیغام لکھیں...", send = "بھیجیں", translate = "ترجمہ کریں",
        showOriginal = "اصل دیکھیں", stickers = "اسٹیکرز", chatTheme = "چیٹ تھیم",
        settings = "ترتیبات", signOut = "سائن آؤٹ", online = "آن لائن", offline = "آف لائن",
        accept = "قبول", reject = "رد", addFriend = "دوست بنائیں", requested = "درخواست بھیجی",
        emptyChatsTitle = "اپنی پہلی گفتگو شروع کریں", emptyChatsBody = "دنیا بھر کے دوستوں کو دریافت کریں اور مختلف زبانوں میں بات چیت کریں۔",
        welcomeTagline = "دنیا بھر میں دوستی، چیٹ اور اے آئی ترجمہ۔", signInGoogle = "Google کے ساتھ سائن ان کریں"
    )
    "ar" -> LocalizedCopy(
        chats = "المحادثات", friends = "الأصدقاء", discover = "استكشاف", calls = "المكالمات", profile = "الملف",
        searchChats = "ابحث في المحادثات...", newChat = "محادثة جديدة", newGroup = "مجموعة جديدة",
        messageHint = "اكتب رسالة...", send = "إرسال", translate = "ترجمة",
        showOriginal = "الأصلية", stickers = "ملصقات", chatTheme = "سمة المحادثة",
        settings = "الإعدادات", signOut = "تسجيل الخروج", online = "متصل", offline = "غير متصل",
        accept = "قبول", reject = "رفض", addFriend = "إضافة صديق", requested = "تم الإرسال",
        emptyChatsTitle = "ابدأ أول محادثة لك", emptyChatsBody = "اكتشف أصدقاء جدداً حول العالم وتحدث بكل لغة بسهولة.",
        welcomeTagline = "تواصل عالمي وترجمة ذكية فورية.", signInGoogle = "تسجيل الدخول عبر Google"
    )
    "es" -> LocalizedCopy(
        chats = "Chats", friends = "Amigos", discover = "Descubrir", calls = "Llamadas", profile = "Perfil",
        searchChats = "Buscar chats...", newChat = "Nuevo chat", newGroup = "Nuevo grupo",
        messageHint = "Escribe un mensaje...", send = "Enviar", translate = "Traducir",
        showOriginal = "Original", stickers = "Stickers", chatTheme = "Tema",
        settings = "Ajustes", signOut = "Cerrar sesión", online = "En línea", offline = "Desconectado",
        accept = "Aceptar", reject = "Rechazar", addFriend = "Añadir", requested = "Enviada",
        emptyChatsTitle = "Empieza tu primera charla", emptyChatsBody = "Descubre amigos de todo el mundo y chatea en cualquier idioma.",
        welcomeTagline = "Amistad global, chats con estilo y traducción IA.", signInGoogle = "Continuar con Google"
    )
    "fr" -> LocalizedCopy(
        chats = "Chats", friends = "Amis", discover = "Découvrir", calls = "Appels", profile = "Profil",
        searchChats = "Rechercher...", newChat = "Nouveau chat", newGroup = "Nouveau groupe",
        messageHint = "Écrire un message...", send = "Envoyer", translate = "Traduire",
        showOriginal = "Original", stickers = "Stickers", chatTheme = "Thème",
        settings = "Paramètres", signOut = "Déconnexion", online = "En ligne", offline = "Hors ligne",
        accept = "Accepter", reject = "Refuser", addFriend = "Ajouter", requested = "Envoyée",
        emptyChatsTitle = "Lancez votre première discussion", emptyChatsBody = "Rencontrez des amis partout dans le monde et discutez sans barrière.",
        welcomeTagline = "Amitié mondiale, thèmes uniques et traduction IA.", signInGoogle = "Continuer avec Google"
    )
    "de" -> LocalizedCopy(
        chats = "Chats", friends = "Freunde", discover = "Entdecken", calls = "Anrufe", profile = "Profil",
        searchChats = "Chats suchen...", newChat = "Neuer Chat", newGroup = "Neue Gruppe",
        messageHint = "Nachricht schreiben...", send = "Senden", translate = "Übersetzen",
        showOriginal = "Original", stickers = "Sticker", chatTheme = "Design",
        settings = "Einstellungen", signOut = "Abmelden", online = "Online", offline = "Offline",
        accept = "Annehmen", reject = "Ablehnen", addFriend = "Hinzufügen", requested = "Angefragt",
        emptyChatsTitle = "Starte deinen ersten Chat", emptyChatsBody = "Finde Freunde weltweit und schreibe in jeder Sprache.",
        welcomeTagline = "Globale Freundschaft, Chat-Themes & KI-Übersetzung.", signInGoogle = "Mit Google anmelden"
    )
    "tr" -> LocalizedCopy(
        chats = "Sohbetler", friends = "Arkadaşlar", discover = "Keşfet", calls = "Aramalar", profile = "Profil",
        searchChats = "Sohbet ara...", newChat = "Yeni sohbet", newGroup = "Yeni grup",
        messageHint = "Mesaj yaz...", send = "Gönder", translate = "Çevir",
        showOriginal = "Orijinal", stickers = "Çıkartmalar", chatTheme = "Sohbet teması",
        settings = "Ayarlar", signOut = "Çıkış yap", online = "Çevrimiçi", offline = "Çevrimdışı",
        accept = "Kabul et", reject = "Reddet", addFriend = "Ekle", requested = "İstek gönderildi",
        emptyChatsTitle = "İlk sohbetini başlat", emptyChatsBody = "Dünyanın her yerinden arkadaş bul ve her dilde konuş.",
        welcomeTagline = "Küresel arkadaşlık, temalar ve yapay zeka çevirisi.", signInGoogle = "Google ile devam et"
    )
    "zh" -> LocalizedCopy(
        chats = "聊天", friends = "好友", discover = "发现", calls = "通话", profile = "我的",
        searchChats = "搜索聊天...", newChat = "新对话", newGroup = "新建群聊",
        messageHint = "输入消息...", send = "发送", translate = "翻译",
        showOriginal = "原文", stickers = "贴纸", chatTheme = "聊天主题",
        settings = "设置", signOut = "退出登录", online = "在线", offline = "离线",
        accept = "同意", reject = "拒绝", addFriend = "添加好友", requested = "已发送",
        emptyChatsTitle = "开启你的第一次对话", emptyChatsBody = "结识世界各地的朋友，跨语言轻松沟通。",
        welcomeTagline = "全球社交、个性主题与AI实时翻译。", signInGoogle = "使用 Google 登录"
    )
    "ja" -> LocalizedCopy(
        chats = "チャット", friends = "友達", discover = "探す", calls = "通話", profile = "プロフィール",
        searchChats = "チャットを検索...", newChat = "新規チャット", newGroup = "グループ作成",
        messageHint = "メッセージを入力...", send = "送信", translate = "翻訳",
        showOriginal = "原文", stickers = "スタンプ", chatTheme = "テーマ",
        settings = "設定", signOut = "ログアウト", online = "オンライン", offline = "オフライン",
        accept = "承認", reject = "拒否", addFriend = "追加", requested = "申請済み",
        emptyChatsTitle = "最初の会話を始めよう", emptyChatsBody = "世界中の友達を見つけて、どの言語でも会話できます。",
        welcomeTagline = "世界の友達とつながるAI翻訳メッセンジャー。", signInGoogle = "Googleでログイン"
    )
    "hi" -> LocalizedCopy(
        chats = "चैट", friends = "दोस्त", discover = "खोजें", calls = "कॉल", profile = "प्रोफ़ाइल",
        searchChats = "चैट खोजें...", newChat = "नई चैट", newGroup = "नया ग्रुप",
        messageHint = "संदेश लिखें...", send = "भेजें", translate = "अनुवाद करें",
        showOriginal = "मूल संदेश", stickers = "स्टिकर", chatTheme = "चैट थीम",
        settings = "सेटिंग्स", signOut = "साइन आउट", online = "ऑनलाइन", offline = "ऑफ़लाइन",
        accept = "स्वीकार", reject = "अस्वीकार", addFriend = "जोड़ें", requested = "अनुरोध भेजा",
        emptyChatsTitle = "अपनी पहली बातचीत शुरू करें", emptyChatsBody = "दुनिया भर के दोस्त खोजें और किसी भी भाषा में बात करें।",
        welcomeTagline = "वैश्विक दोस्ती, कस्टम थीम और एआई अनुवाद।", signInGoogle = "Google से साइन इन करें"
    )
    else -> LocalizedCopy(
        chats = "Chats", friends = "Friends", discover = "Discover", calls = "Calls", profile = "Profile",
        searchChats = "Search conversations...", newChat = "New Chat", newGroup = "New Group",
        messageHint = "Type a message...", send = "Send", translate = "Translate",
        showOriginal = "Original", stickers = "Stickers", chatTheme = "Chat Theme",
        settings = "Settings", signOut = "Sign Out", online = "Online", offline = "Offline",
        accept = "Accept", reject = "Decline", addFriend = "Add Friend", requested = "Requested",
        emptyChatsTitle = "Start your first conversation",
        emptyChatsBody = "Discover friends worldwide, customize every chat theme, and translate any message instantly with AI.",
        welcomeTagline = "Global friendship, expressive themes & instant AI translation.",
        signInGoogle = "Continue with Google"
    )
}
