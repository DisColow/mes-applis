package com.discolow.echo.data

/**
 * Une langue que la voix sait parler. [rate] : son débit habituel, en octets de texte par seconde (c'est ainsi que le
 * modèle le compte), mesuré sur ses propres phrases (VoixTest les redit). [sample] : une phrase d'essai.
 */
class Lang(val code: String, val name: String, val own: String, val rate: Float, val sample: String) {
    /** La traduction hors ligne n'existe pas pour ces trois langues. */
    val translates get() = code !in setOf("ml", "pa", "or")
}

object Langs {
    val ALL = listOf(
        Lang("fr", "Français", "Français", 15f, "Bonjour ! Ceci est ma voix, et pourtant c'est mon téléphone qui parle."),
        Lang("en", "Anglais", "English", 14.5f, "Hello! This is my voice, and yet it is my phone that is speaking."),
        Lang("es", "Espagnol", "Español", 13.3f, "¡Hola! Esta es mi voz, y sin embargo es mi teléfono el que habla."),
        Lang("de", "Allemand", "Deutsch", 13.6f, "Hallo! Das ist meine Stimme, und doch ist es mein Telefon, das spricht."),
        Lang("it", "Italien", "Italiano", 14f, "Ciao! Questa è la mia voce, eppure è il mio telefono che parla."),
        Lang("pt", "Portugais", "Português", 15f, "Olá! Esta é a minha voz, e no entanto é o meu telefone que está a falar."),
        Lang("nl", "Néerlandais", "Nederlands", 14.8f, "Hallo! Dit is mijn stem, en toch is het mijn telefoon die praat."),
        Lang("ar", "Arabe", "العربية", 15.6f, "مرحبا! هذا صوتي، ومع ذلك فإن هاتفي هو الذي يتكلم."),
        Lang("bn", "Bengali", "বাংলা", 27.4f, "নমস্কার! এটা আমার কণ্ঠ, তবুও আমার ফোন কথা বলছে।"),
        Lang("bg", "Bulgare", "Български", 24.3f, "Здравейте! Това е моят глас, но въпреки това говори телефонът ми."),
        Lang("zh", "Chinois", "中文", 14.6f, "你好！这是我的声音，但说话的是我的手机。"),
        Lang("ko", "Coréen", "한국어", 18.2f, "안녕하세요! 이것은 제 목소리지만, 말하고 있는 것은 제 전화기입니다."),
        Lang("da", "Danois", "Dansk", 12.8f, "Hej! Det her er min stemme, og alligevel er det min telefon, der taler."),
        Lang("fi", "Finnois", "Suomi", 12.4f, "Hei! Tämä on minun ääneni, ja silti puhelimeni puhuu."),
        Lang("ka", "Géorgien", "ქართული", 29f, "გამარჯობა! ეს ჩემი ხმაა, მაგრამ ჩემი ტელეფონი ლაპარაკობს."),
        Lang("el", "Grec", "Ελληνικά", 28f, "Γεια σας! Αυτή είναι η φωνή μου, κι όμως μιλάει το τηλέφωνό μου."),
        Lang("gu", "Gujarati", "ગુજરાતી", 29f, "નમસ્તે! આ મારો અવાજ છે, છતાં મારો ફોન બોલી રહ્યો છે."),
        Lang("he", "Hébreu", "עברית", 18.7f, "שלום! זה הקול שלי, ובכל זאת הטלפון שלי הוא שמדבר."),
        Lang("hi", "Hindi", "हिन्दी", 28.5f, "नमस्ते! यह मेरी आवाज़ है, फिर भी मेरा फ़ोन बोल रहा है।"),
        Lang("hu", "Hongrois", "Magyar", 12.6f, "Jó napot! Ez az én hangom, és mégis a telefonom beszél."),
        Lang("id", "Indonésien", "Bahasa Indonesia", 11.9f, "Halo! Ini suara saya, tetapi yang berbicara adalah telepon saya."),
        Lang("ja", "Japonais", "日本語", 17.5f, "こんにちは！これは私の声ですが、話しているのは私の電話です。"),
        Lang("kn", "Kannada", "ಕನ್ನಡ", 27.8f, "ನಮಸ್ಕಾರ! ಇದು ನನ್ನ ಧ್ವನಿ, ಆದರೆ ನನ್ನ ಫೋನ್ ಮಾತನಾಡುತ್ತಿದೆ."),
        Lang("ms", "Malais", "Bahasa Melayu", 12.4f, "Helo! Ini suara saya, tetapi yang bercakap ialah telefon saya."),
        Lang("ml", "Malayalam", "മലയാളം", 29f, "നമസ്കാരം! ഇത് എന്റെ ശബ്ദമാണ്, പക്ഷേ എന്റെ ഫോൺ ആണ് സംസാരിക്കുന്നത്."),
        Lang("mr", "Marathi", "मराठी", 26.7f, "नमस्कार! हा माझा आवाज आहे, तरीही माझा फोन बोलत आहे."),
        Lang("no", "Norvégien", "Norsk", 13.8f, "Hei! Dette er stemmen min, og likevel er det telefonen min som snakker."),
        Lang("or", "Odia", "ଓଡ଼ିଆ", 28.4f, "ନମସ୍କାର! ଏହା ମୋର ସ୍ୱର, କିନ୍ତୁ ମୋର ଫୋନ୍ କଥା କହୁଛି।"),
        Lang("ur", "Ourdou", "اردو", 20f, "سلام! یہ میری آواز ہے، پھر بھی میرا فون بول رہا ہے۔"),
        Lang("pa", "Pendjabi", "ਪੰਜਾਬੀ", 25.4f, "ਸਤ ਸ੍ਰੀ ਅਕਾਲ! ਇਹ ਮੇਰੀ ਆਵਾਜ਼ ਹੈ, ਪਰ ਮੇਰਾ ਫ਼ੋਨ ਬੋਲ ਰਿਹਾ ਹੈ।"),
        Lang("pl", "Polonais", "Polski", 14.2f, "Dzień dobry! To jest mój głos, a jednak mówi mój telefon."),
        Lang("ro", "Roumain", "Română", 14.2f, "Bună ziua! Aceasta este vocea mea, și totuși vorbește telefonul meu."),
        Lang("ru", "Russe", "Русский", 23f, "Здравствуйте! Это мой голос, и всё же говорит мой телефон."),
        Lang("sk", "Slovaque", "Slovenčina", 14.2f, "Dobrý deň! Toto je môj hlas, a predsa hovorí môj telefón."),
        Lang("sv", "Suédois", "Svenska", 15f, "Hej! Det här är min röst, och ändå är det min telefon som pratar."),
        Lang("tl", "Tagalog", "Tagalog", 12.8f, "Kumusta! Ito ang boses ko, pero ang telepono ko ang nagsasalita."),
        Lang("ta", "Tamoul", "தமிழ்", 29f, "வணக்கம்! இது என் குரல், ஆனால் என் தொலைபேசி பேசுகிறது."),
        Lang("cs", "Tchèque", "Čeština", 13.6f, "Dobrý den! Tohle je můj hlas, a přesto mluví můj telefon."),
        Lang("te", "Télougou", "తెలుగు", 29f, "నమస్కారం! ఇది నా గొంతు, కానీ నా ఫోన్ మాట్లాడుతోంది."),
        Lang("th", "Thaï", "ไทย", 29f, "สวัสดี นี่คือเสียงของฉัน แต่โทรศัพท์ของฉันกำลังพูดอยู่"),
        Lang("tr", "Turc", "Türkçe", 11.6f, "Merhaba! Bu benim sesim, ama yine de konuşan telefonum."),
        Lang("uk", "Ukrainien", "Українська", 21.1f, "Вітаю! Це мій голос, і все ж говорить мій телефон."),
        Lang("vi", "Vietnamien", "Tiếng Việt", 19.6f, "Xin chào! Đây là giọng nói của tôi, nhưng chính điện thoại của tôi đang nói."))
    private val map = ALL.associateBy { it.code }
    operator fun get(code: String) = map[code] ?: ALL[1]
}
