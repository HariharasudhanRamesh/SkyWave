package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.AppLanguage

data class SkyWaveUiStrings(
    val feed: String,
    val stats: String,
    val search: String,
    val library: String,
    val settings: String,
    val quickPicks: String,
    val startMix: String,
    val playNext: String,
    val addToQueue: String,
    val download: String,
    val searchPlaceholder: String,
    val searchSettings: String,
    val wrappedTitle: String,
    val likedSongs: String,
    val downloads: String,
    val playlists: String,
    val localSongs: String
)

private val EnglishStrings = SkyWaveUiStrings(
    feed = "Feed", stats = "Stats", search = "Search", library = "Library",
    settings = "Settings", quickPicks = "Quick Picks", startMix = "Start Mix",
    playNext = "Play Next", addToQueue = "Add to Queue", download = "Download",
    searchPlaceholder = "Songs, videos, albums, artists…", searchSettings = "Search settings…",
    wrappedTitle = "SkyWave Wrapped", likedSongs = "Liked", downloads = "Downloads",
    playlists = "Playlists", localSongs = "Local"
)

private val TamilStrings = SkyWaveUiStrings(
    feed = "முகப்பு", stats = "புள்ளிவிவரம்", search = "தேடல்", library = "நூலகம்",
    settings = "அமைப்புகள்", quickPicks = "விரைவு தேர்வுகள்", startMix = "மிக்ஸ் தொடங்கு",
    playNext = "அடுத்து இயக்கு", addToQueue = "வரிசையில் சேர்", download = "பதிவிறக்கம்",
    searchPlaceholder = "பாடல், வீடியோ, கலைஞர் தேடு…", searchSettings = "அமைப்புகளில் தேடு…",
    wrappedTitle = "SkyWave சுருக்கம்", likedSongs = "பிடித்தவை", downloads = "பதிவிறக்கங்கள்",
    playlists = "பிளேலிஸ்ட்கள்", localSongs = "லோக்கல்"
)

private val HindiStrings = SkyWaveUiStrings(
    feed = "फ़ीड", stats = "आँकड़े", search = "खोजें", library = "लाइब्रेरी",
    settings = "सेटिंग्स", quickPicks = "त्वरित पसंद", startMix = "मिक्स चलाएँ",
    playNext = "अगला चलाएँ", addToQueue = "कतार में जोड़ें", download = "डाउनलोड",
    searchPlaceholder = "गाने, वीडियो, कलाकार खोजें…", searchSettings = "सेटिंग्स खोजें…",
    wrappedTitle = "SkyWave सारांश", likedSongs = "पसंद", downloads = "डाउनलोड",
    playlists = "प्लेलिस्ट", localSongs = "लोकल"
)

private val TeluguStrings = SkyWaveUiStrings(
    feed = "ఫీడ్", stats = "గణాంకాలు", search = "వెతకండి", library = "లైబ్రరీ",
    settings = "సెట్టింగ్స్", quickPicks = "త్వరిత ఎంపికలు", startMix = "మిక్స్ ప్రారంభించు",
    playNext = "తర్వాత ప్లే చేయి", addToQueue = "క్యూలో చేర్చు", download = "డౌన్‌లోడ్",
    searchPlaceholder = "పాటలు, వీడియోలు, కళాకారులను వెతకండి…", searchSettings = "సెట్టింగ్స్ వెతకండి…",
    wrappedTitle = "SkyWave సారాంశం", likedSongs = "ఇష్టమైనవి", downloads = "డౌన్‌లోడ్స్",
    playlists = "ప్లేలిస్ట్‌లు", localSongs = "లోకల్"
)

private val MalayalamStrings = SkyWaveUiStrings(
    feed = "ഫീഡ്", stats = "സ്ഥിതിവിവരം", search = "തിരയുക", library = "ലൈബ്രറി",
    settings = "ക്രമീകരണങ്ങൾ", quickPicks = "വേഗം തിരഞ്ഞെടുക്കാം", startMix = "മിക്സ് തുടങ്ങുക",
    playNext = "അടുത്തത് പ്ലേ ചെയ്യുക", addToQueue = "ക്യൂവിൽ ചേർക്കുക", download = "ഡൗൺലോഡ്",
    searchPlaceholder = "പാട്ടുകൾ, വീഡിയോകൾ, ഗായകർ…", searchSettings = "ക്രമീകരണങ്ങൾ തിരയുക…",
    wrappedTitle = "SkyWave സംഗ്രഹം", likedSongs = "ഇഷ്ടപ്പെട്ടവ", downloads = "ഡൗൺലോഡുകൾ",
    playlists = "പ്ലേലിസ്റ്റുകൾ", localSongs = "ലോക്കൽ"
)

private val KannadaStrings = SkyWaveUiStrings(
    feed = "ಫೀಡ್", stats = "ಅಂಕಿಅಂಶ", search = "ಹುಡುಕಿ", library = "ಲೈಬ್ರರಿ",
    settings = "ಸೆಟ್ಟಿಂಗ್‌ಗಳು", quickPicks = "ತ್ವರಿತ ಆಯ್ಕೆಗಳು", startMix = "ಮಿಕ್ಸ್ ಆರಂಭಿಸಿ",
    playNext = "ಮುಂದೆ ಪ್ಲೇ ಮಾಡಿ", addToQueue = "ಕ್ಯೂಗೆ ಸೇರಿಸಿ", download = "ಡೌನ್‌ಲೋಡ್",
    searchPlaceholder = "ಹಾಡುಗಳು, ವಿಡಿಯೋಗಳು, ಕಲಾವಿದರು…", searchSettings = "ಸೆಟ್ಟಿಂಗ್‌ಗಳನ್ನು ಹುಡುಕಿ…",
    wrappedTitle = "SkyWave ಸಾರಾಂಶ", likedSongs = "ಮೆಚ್ಚಿದವು", downloads = "ಡೌನ್‌ಲೋಡ್‌ಗಳು",
    playlists = "ಪ್ಲೇಲಿಸ್ಟ್‌ಗಳು", localSongs = "ಲೋಕಲ್"
)

private val BengaliStrings = SkyWaveUiStrings(
    feed = "ফিড", stats = "পরিসংখ্যান", search = "খুঁজুন", library = "লাইব্রেরি",
    settings = "সেটিংস", quickPicks = "দ্রুত পছন্দ", startMix = "মিক্স শুরু করুন",
    playNext = "পরবর্তী চালান", addToQueue = "কিউতে যোগ করুন", download = "ডাউনলোড",
    searchPlaceholder = "গান, ভিডিও, শিল্পী খুঁজুন…", searchSettings = "সেটিংস খুঁজুন…",
    wrappedTitle = "SkyWave সারসংক্ষেপ", likedSongs = "পছন্দের", downloads = "ডাউনলোড",
    playlists = "প্লেলিস্ট", localSongs = "লোকাল"
)

private val MarathiStrings = SkyWaveUiStrings(
    feed = "फीड", stats = "आकडेवारी", search = "शोधा", library = "लायब्ररी",
    settings = "सेटिंग्ज", quickPicks = "झटपट निवडी", startMix = "मिक्स सुरू करा",
    playNext = "पुढे वाजवा", addToQueue = "रांगेत जोडा", download = "डाउनलोड",
    searchPlaceholder = "गाणी, व्हिडिओ, कलाकार शोधा…", searchSettings = "सेटिंग्ज शोधा…",
    wrappedTitle = "SkyWave सारांश", likedSongs = "आवडती", downloads = "डाउनलोड्स",
    playlists = "प्लेलिस्ट", localSongs = "लोकल"
)

private val GujaratiStrings = SkyWaveUiStrings(
    feed = "ફીડ", stats = "આંકડા", search = "શોધો", library = "લાઇબ્રેરી",
    settings = "સેટિંગ્સ", quickPicks = "ઝડપી પસંદગી", startMix = "મિક્સ શરૂ કરો",
    playNext = "પછી વગાડો", addToQueue = "કતારમાં ઉમેરો", download = "ડાઉનલોડ",
    searchPlaceholder = "ગીતો, વિડિઓ, કલાકારો શોધો…", searchSettings = "સેટિંગ્સ શોધો…",
    wrappedTitle = "SkyWave સારાંશ", likedSongs = "મનપસંદ", downloads = "ડાઉનલોડ્સ",
    playlists = "પ્લેલિસ્ટ", localSongs = "લોકલ"
)

private val PunjabiStrings = SkyWaveUiStrings(
    feed = "ਫੀਡ", stats = "ਅੰਕੜੇ", search = "ਖੋਜੋ", library = "ਲਾਇਬ੍ਰੇਰੀ",
    settings = "ਸੈਟਿੰਗਾਂ", quickPicks = "ਤੁਰੰਤ ਚੋਣਾਂ", startMix = "ਮਿਕਸ ਚਲਾਓ",
    playNext = "ਅੱਗੇ ਚਲਾਓ", addToQueue = "ਕਤਾਰ ਵਿੱਚ ਜੋੜੋ", download = "ਡਾਊਨਲੋਡ",
    searchPlaceholder = "ਗੀਤ, ਵੀਡੀਓ, ਕਲਾਕਾਰ ਖੋਜੋ…", searchSettings = "ਸੈਟਿੰਗਾਂ ਖੋਜੋ…",
    wrappedTitle = "SkyWave ਸਾਰ", likedSongs = "ਪਸੰਦੀਦਾ", downloads = "ਡਾਊਨਲੋਡ",
    playlists = "ਪਲੇਲਿਸਟ", localSongs = "ਲੋਕਲ"
)

private val OdiaStrings = SkyWaveUiStrings(
    feed = "ଫିଡ୍", stats = "ପରିସଂଖ୍ୟାନ", search = "ଖୋଜନ୍ତୁ", library = "ଲାଇବ୍ରେରୀ",
    settings = "ସେଟିଙ୍ଗ୍ସ", quickPicks = "ଶୀଘ୍ର ପସନ୍ଦ", startMix = "ମିକ୍ସ ଆରମ୍ଭ କରନ୍ତୁ",
    playNext = "ପରବର୍ତ୍ତୀ ଚଲାନ୍ତୁ", addToQueue = "ଧାଡ଼ିରେ ଯୋଡନ୍ତୁ", download = "ଡାଉନଲୋଡ୍",
    searchPlaceholder = "ଗୀତ, ଭିଡିଓ, କଳାକାର ଖୋଜନ୍ତୁ…", searchSettings = "ସେଟିଙ୍ଗ୍ସ ଖୋଜନ୍ତୁ…",
    wrappedTitle = "SkyWave ସାରାଂଶ", likedSongs = "ପସନ୍ଦ", downloads = "ଡାଉନଲୋଡ୍",
    playlists = "ପ୍ଲେଲିଷ୍ଟ", localSongs = "ଲୋକାଲ୍"
)

private val AssameseStrings = SkyWaveUiStrings(
    feed = "ফিড", stats = "পৰিসংখ্যা", search = "সন্ধান", library = "লাইব্ৰেৰী",
    settings = "ছেটিংছ", quickPicks = "দ্ৰুত পছন্দ", startMix = "মিক্স আৰম্ভ কৰক",
    playNext = "পৰৱৰ্তী বজাওক", addToQueue = "শাৰীত যোগ কৰক", download = "ডাউনলোড",
    searchPlaceholder = "গীত, ভিডিঅ’, শিল্পী বিচাৰক…", searchSettings = "ছেটিংছ বিচাৰক…",
    wrappedTitle = "SkyWave সাৰাংশ", likedSongs = "পছন্দৰ", downloads = "ডাউনলোড",
    playlists = "প্লেলিষ্ট", localSongs = "লকেল"
)

private val UrduStrings = SkyWaveUiStrings(
    feed = "فیڈ", stats = "اعداد و شمار", search = "تلاش کریں", library = "لائبریری",
    settings = "ترتیبات", quickPicks = "فوری انتخاب", startMix = "مکس شروع کریں",
    playNext = "اگلا چلائیں", addToQueue = "قطار میں شامل کریں", download = "ڈاؤن لوڈ",
    searchPlaceholder = "گانے، ویڈیوز، فنکار تلاش کریں…", searchSettings = "ترتیبات تلاش کریں…",
    wrappedTitle = "SkyWave خلاصہ", likedSongs = "پسندیدہ", downloads = "ڈاؤن لوڈز",
    playlists = "پلے لسٹس", localSongs = "لوکل"
)

fun stringsFor(language: AppLanguage): SkyWaveUiStrings = when (language) {
    AppLanguage.EN -> EnglishStrings
    AppLanguage.TA -> TamilStrings
    AppLanguage.HI -> HindiStrings
    AppLanguage.TE -> TeluguStrings
    AppLanguage.ML -> MalayalamStrings
    AppLanguage.KN -> KannadaStrings
    AppLanguage.BN -> BengaliStrings
    AppLanguage.MR -> MarathiStrings
    AppLanguage.GU -> GujaratiStrings
    AppLanguage.PA -> PunjabiStrings
    AppLanguage.OR -> OdiaStrings
    AppLanguage.AS -> AssameseStrings
    AppLanguage.UR -> UrduStrings
}

val LocalSkyWaveStrings = staticCompositionLocalOf { EnglishStrings }
