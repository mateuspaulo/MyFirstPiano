package com.playfulnotes.myfirstpiano.core.music

enum class SongDifficulty {
  EASY,
  MEDIUM,
  CHALLENGE
}

data class SongNoteEvent(
  val midi: Int,
  val durationBeats: Float = 1f,
  val chordMidis: List<Int> = emptyList(),
  val syllableByLang: Map<AppLanguage, String> = emptyMap()
)

data class SongDefinition(
  val id: String,
  val titles: Map<AppLanguage, String>,
  val originBadge: String,
  val difficulty: SongDifficulty,
  val defaultBpm: Int,
  val recommendedInstrument: InstrumentId,
  val notes: List<SongNoteEvent>
) {
  fun titleFor(language: AppLanguage): String = titles[language] ?: titles[AppLanguage.EN] ?: id
}

object SongCatalog {
  private fun n(
    midi: Int,
    beats: Float = 1f,
    chord: List<Int> = emptyList(),
    en: String = "",
    pt: String = "",
    it: String = "",
    fr: String = "",
    es: String = ""
  ): SongNoteEvent {
    val map = buildMap {
      if (en.isNotEmpty()) put(AppLanguage.EN, en)
      if (pt.isNotEmpty()) put(AppLanguage.PT, pt)
      if (it.isNotEmpty()) put(AppLanguage.IT, it)
      if (fr.isNotEmpty()) put(AppLanguage.FR, fr)
      if (es.isNotEmpty()) put(AppLanguage.ES, es)
    }
    return SongNoteEvent(midi = midi, durationBeats = beats, chordMidis = chord, syllableByLang = map)
  }

  private val cMaj = listOf(48, 52, 55)
  private val fMaj = listOf(48, 53, 57)
  private val gMaj = listOf(47, 50, 55)
  private val aMin = listOf(48, 52, 57)
  private val dMin = listOf(50, 53, 57)

  val allSongs: List<SongDefinition> = listOf(
    SongDefinition(
      id = "twinkle",
      titles = mapOf(
        AppLanguage.EN to "Twinkle, Twinkle, Little Star",
        AppLanguage.PT to "Brilha, Brilha, Estrelinha",
        AppLanguage.IT to "Stella, Stellina",
        AppLanguage.FR to "Ah! Vous dirai-je, maman",
        AppLanguage.ES to "Estrellita, ¿Dónde Estás?"
      ),
      originBadge = "★",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 92,
      recommendedInstrument = InstrumentId.MUSIC_BOX,
      notes = listOf(
        n(60, 1f, cMaj, "Twin-", "Bri-", "Stel-", "Ah!", "Es-"),
        n(60, 1f, emptyList(), "kle", "lha,", "la", "vous", "tre-"),
        n(67, 1f, cMaj, "twin-", "bri-", "stel-", "di-", "lli-"),
        n(67, 1f, emptyList(), "kle", "lha,", "li-", "rai-", "ta"),
        n(69, 1f, fMaj, "lit-", "es-", "na", "je", "¿dón-"),
        n(69, 1f, emptyList(), "tle", "tre-", "la", "ma-", "de"),
        n(67, 2f, cMaj, "star!", "linha!", "not-", "man", "tás?"),
        n(65, 1f, fMaj, "How", "Que-", "te", "Ce", "Me"),
        n(65, 1f, emptyList(), "I", "ro", "s'av-", "qui", "pre-"),
        n(64, 1f, cMaj, "won-", "ver", "vi-", "cau-", "gun-"),
        n(64, 1f, emptyList(), "der", "vo-", "ci-", "se", "to"),
        n(62, 1f, gMaj, "what", "cê", "na!", "mon", "quién"),
        n(62, 1f, emptyList(), "you", "bri-", "...", "tour-", "se-"),
        n(60, 2f, cMaj, "are!", "lhar!", "★", "ment!", "rás!"),
        n(67, 1f, cMaj, "Up", "Lá", "Bim", "Pa-", "En"),
        n(67, 1f, emptyList(), "a-", "no", "ba", "pa", "el"),
        n(65, 1f, fMaj, "bove", "al-", "nel", "veut", "cie-"),
        n(65, 1f, emptyList(), "the", "to", "let-", "que", "lo"),
        n(64, 1f, cMaj, "world", "lá", "ti-", "je", "so-"),
        n(64, 1f, emptyList(), "so", "no", "no", "rai-", "bre el"),
        n(62, 2f, gMaj, "high,", "céu,", "su,", "son-", "mar,"),
        n(67, 1f, cMaj, "Like", "Co-", "La", "Comme", "Un"),
        n(67, 1f, emptyList(), "a", "mo um", "pe-", "une", "dia-"),
        n(65, 1f, fMaj, "dia-", "lin-", "co-", "gran-", "man-"),
        n(65, 1f, emptyList(), "mond", "do", "rel-", "de", "te"),
        n(64, 1f, cMaj, "in", "a-", "la", "per-", "de"),
        n(64, 1f, emptyList(), "the", "nel!", "sta", "son-", "ver-"),
        n(62, 2f, gMaj, "sky!", "★", "su!", "ne!", "dad!"),
        n(60, 1f, cMaj, "Twin-", "Bri-", "Stel-", "Ah!", "Es-"),
        n(60, 1f, emptyList(), "kle", "lha,", "la", "vous", "tre-"),
        n(67, 1f, cMaj, "twin-", "bri-", "stel-", "di-", "lli-"),
        n(67, 1f, emptyList(), "kle", "lha,", "li-", "rai-", "ta"),
        n(69, 1f, fMaj, "lit-", "es-", "na", "je", "¿dón-"),
        n(69, 1f, emptyList(), "tle", "tre-", "la", "ma-", "de"),
        n(67, 2f, cMaj, "star!", "linha!", "not-", "man", "tás?"),
        n(65, 1f, fMaj, "How", "Que-", "te", "Ce", "Me"),
        n(65, 1f, emptyList(), "I", "ro", "s'av-", "qui", "pre-"),
        n(64, 1f, cMaj, "won-", "ver", "vi-", "cau-", "gun-"),
        n(64, 1f, emptyList(), "der", "vo-", "ci-", "se", "to"),
        n(62, 1f, gMaj, "what", "cê", "na!", "mon", "quién"),
        n(62, 1f, emptyList(), "you", "bri-", "...", "tour-", "se-"),
        n(60, 2f, cMaj, "are!", "lhar!", "★", "ment!", "rás!")
      )
    ),
    SongDefinition(
      id = "ode_to_joy",
      titles = mapOf(
        AppLanguage.EN to "Ode to Joy (Beethoven)",
        AppLanguage.PT to "Hino à Alegria (Beethoven)",
        AppLanguage.IT to "Inno alla Gioia (Beethoven)",
        AppLanguage.FR to "Hymne à la Joie (Beethoven)",
        AppLanguage.ES to "Himno a la Alegría (Beethoven)"
      ),
      originBadge = "♪",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 104,
      recommendedInstrument = InstrumentId.GRAND_PIANO,
      notes = listOf(
        n(64, 1f, cMaj), n(64, 1f), n(65, 1f), n(67, 1f, gMaj),
        n(67, 1f), n(65, 1f), n(64, 1f, cMaj), n(62, 1f, gMaj),
        n(60, 1f, cMaj), n(60, 1f), n(62, 1f), n(64, 1f),
        n(64, 1.5f, cMaj), n(62, 0.5f), n(62, 2f, gMaj),
        n(64, 1f, cMaj), n(64, 1f), n(65, 1f), n(67, 1f, gMaj),
        n(67, 1f), n(65, 1f), n(64, 1f, cMaj), n(62, 1f, gMaj),
        n(60, 1f, cMaj), n(60, 1f), n(62, 1f), n(64, 1f),
        n(62, 1.5f, gMaj), n(60, 0.5f), n(60, 2f, cMaj)
      )
    ),
    SongDefinition(
      id = "frere_jacques",
      titles = mapOf(
        AppLanguage.EN to "Are You Sleeping (Brother John)",
        AppLanguage.PT to "Irmão Jacó",
        AppLanguage.IT to "Fra Martino Campanaro",
        AppLanguage.FR to "Frère Jacques",
        AppLanguage.ES to "Fray Santiago"
      ),
      originBadge = "FR",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 100,
      recommendedInstrument = InstrumentId.XYLOPHONE,
      notes = listOf(
        n(60, 1f, cMaj, "Are", "Ir-", "Fra", "Frè-", "Fray"),
        n(62, 1f, emptyList(), "you", "mão", "Mar-", "re", "San-"),
        n(64, 1f, emptyList(), "sleep-", "Ja-", "ti-", "Jac-", "tia-"),
        n(60, 1f, emptyList(), "ing,", "có,", "no,", "ques,", "go,"),
        n(60, 1f, cMaj, "Are", "Ir-", "Fra", "Frè-", "Fray"),
        n(62, 1f, emptyList(), "you", "mão", "Mar-", "re", "San-"),
        n(64, 1f, emptyList(), "sleep-", "Ja-", "ti-", "Jac-", "tia-"),
        n(60, 1f, emptyList(), "ing,", "có,", "no,", "ques,", "go,"),
        n(64, 1f, cMaj, "Bro-", "Dor-", "Cam-", "Dor-", "¿Duer-"),
        n(65, 1f, fMaj, "ther", "me", "pa-", "mez-", "mes"),
        n(67, 2f, cMaj, "John?", "já?", "ro,", "vous?", "ya?"),
        n(64, 1f, cMaj, "Bro-", "Dor-", "Cam-", "Dor-", "¿Duer-"),
        n(65, 1f, fMaj, "ther", "me", "pa-", "mez-", "mes"),
        n(67, 2f, cMaj, "John?", "já?", "ro,", "vous?", "ya?"),
        n(67, 0.5f, cMaj, "Morn-", "O", "Suo-", "Son-", "To-"),
        n(69, 0.5f, emptyList(), "ing", "si-", "na le", "nez", "ca"),
        n(67, 0.5f, emptyList(), "bells", "ni-", "cam-", "les", "la"),
        n(65, 0.5f, emptyList(), "are", "nho", "pa-", "ma-", "cam-"),
        n(64, 1f, cMaj, "ring-", "to-", "ne,", "ti-", "pa-"),
        n(60, 1f, emptyList(), "ing!", "ca!", "!", "nes!", "na!"),
        n(67, 0.5f, cMaj, "Morn-", "O", "Suo-", "Son-", "To-"),
        n(69, 0.5f, emptyList(), "ing", "si-", "na le", "nez", "ca"),
        n(67, 0.5f, emptyList(), "bells", "ni-", "cam-", "les", "la"),
        n(65, 0.5f, emptyList(), "are", "nho", "pa-", "ma-", "cam-"),
        n(64, 1f, cMaj, "ring-", "to-", "ne,", "ti-", "pa-"),
        n(60, 1f, emptyList(), "ing!", "ca!", "!", "nes!", "na!"),
        n(60, 1f, cMaj, "Ding", "Din", "Din", "Ding", "Din"),
        n(67, 1f, gMaj, "dang", "don", "don", "dang", "don"),
        n(60, 2f, cMaj, "dong!", "dan!", "dan!", "dong!", "dan!"),
        n(60, 1f, cMaj, "Ding", "Din", "Din", "Ding", "Din"),
        n(67, 1f, gMaj, "dang", "don", "don", "dang", "don"),
        n(60, 2f, cMaj, "dong!", "dan!", "dan!", "dong!", "dan!")
      )
    ),
    SongDefinition(
      id = "mary_lamb",
      titles = mapOf(
        AppLanguage.EN to "Mary Had a Little Lamb",
        AppLanguage.PT to "Maria Tinha um Carneirinho",
        AppLanguage.IT to "Maria Aveva un Agnello",
        AppLanguage.FR to "Marie Avait un Petit Agneau",
        AppLanguage.ES to "María Tenía un Corderito"
      ),
      originBadge = "EN",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 104,
      recommendedInstrument = InstrumentId.GRAND_PIANO,
      notes = listOf(
        n(64, 1f, cMaj), n(62, 1f), n(60, 1f), n(62, 1f),
        n(64, 1f, cMaj), n(64, 1f), n(64, 2f),
        n(62, 1f, gMaj), n(62, 1f), n(62, 2f),
        n(64, 1f, cMaj), n(67, 1f), n(67, 2f),
        n(64, 1f, cMaj), n(62, 1f), n(60, 1f), n(62, 1f),
        n(64, 1f, cMaj), n(64, 1f), n(64, 1f), n(64, 1f),
        n(62, 1f, gMaj), n(62, 1f), n(64, 1f), n(62, 1f),
        n(60, 3f, cMaj)
      )
    ),
    SongDefinition(
      id = "ciranda",
      titles = mapOf(
        AppLanguage.EN to "Ciranda Round Dance",
        AppLanguage.PT to "Ciranda, Cirandinha",
        AppLanguage.IT to "Ciranda, Girotondo",
        AppLanguage.FR to "La Ronde Ciranda",
        AppLanguage.ES to "Ronda Ciranda"
      ),
      originBadge = "PT",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 102,
      recommendedInstrument = InstrumentId.UKULELE,
      notes = listOf(
        n(67, 1f, cMaj, "", "Ci-"), n(67, 1f, emptyList(), "", "ran-"), n(69, 1f, fMaj, "", "da"),
        n(67, 1f, emptyList(), "", "ci-"), n(65, 1f, emptyList(), "", "ran-"), n(64, 1f, cMaj, "", "di-"), n(62, 2f, gMaj, "", "nha"),
        n(65, 1f, dMin, "", "Va-"), n(65, 1f, emptyList(), "", "mos"), n(67, 1f, gMaj, "", "to-"),
        n(65, 1f, emptyList(), "", "dos"), n(64, 1f, cMaj, "", "ci-"), n(62, 1f, gMaj, "", "ran-"), n(60, 2f, cMaj, "", "dar!"),
        n(60, 1f, cMaj, "", "Va-"), n(64, 1f, emptyList(), "", "mos"), n(67, 1f, emptyList(), "", "dar"),
        n(67, 1f, emptyList(), "", "a"), n(69, 1f, fMaj, "", "mei-"), n(67, 1f, emptyList(), "", "a"), n(65, 2f, emptyList(), "", "vol-ta"),
        n(64, 1f, cMaj, "", "Vol-ta"), n(67, 1f, emptyList(), "", "e"), n(65, 1f, gMaj, "", "mei-a"),
        n(64, 1f, emptyList(), "", "va-"), n(62, 1f, gMaj, "", "mos"), n(60, 2f, cMaj, "", "dar!")
      )
    ),
    SongDefinition(
      id = "alecrim",
      titles = mapOf(
        AppLanguage.EN to "Golden Rosemary",
        AppLanguage.PT to "Alecrim Dourado",
        AppLanguage.IT to "Rosmarino Dorato",
        AppLanguage.FR to "Romarin Doré",
        AppLanguage.ES to "Romero Dorado"
      ),
      originBadge = "PT",
      difficulty = SongDifficulty.MEDIUM,
      defaultBpm = 108,
      recommendedInstrument = InstrumentId.FLUTE,
      notes = listOf(
        n(64, 0.5f, cMaj, "", "A-"), n(67, 0.5f, emptyList(), "", "le-"), n(69, 1f, fMaj, "", "crim,"),
        n(64, 0.5f, cMaj, "", "a-"), n(67, 0.5f, emptyList(), "", "le-"), n(69, 1f, fMaj, "", "crim"),
        n(67, 0.5f, cMaj, "", "dou-"), n(64, 0.5f, emptyList(), "", "ra-"), n(62, 2f, gMaj, "", "do"),
        n(62, 0.5f, gMaj, "", "que"), n(65, 0.5f, emptyList(), "", "nas-"), n(67, 1f, emptyList(), "", "ceu"),
        n(62, 0.5f, gMaj, "", "no"), n(65, 0.5f, emptyList(), "", "cam-"), n(67, 1f, emptyList(), "", "po"),
        n(65, 0.5f, gMaj, "", "sem"), n(64, 0.5f, emptyList(), "", "ser"), n(62, 0.5f, emptyList(), "", "se-"), n(60, 2f, cMaj, "", "meado!")
      )
    ),
    SongDefinition(
      id = "old_macdonald",
      titles = mapOf(
        AppLanguage.EN to "Old MacDonald Had a Farm",
        AppLanguage.PT to "Seu Lobato Tinha um Sítio",
        AppLanguage.IT to "Nella Vecchia Fattoria",
        AppLanguage.FR to "La Ferme à Mathurin",
        AppLanguage.ES to "En la Granja de Mi Tío"
      ),
      originBadge = "🐾",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 112,
      recommendedInstrument = InstrumentId.CAT_PIANO,
      notes = listOf(
        n(67, 1f, cMaj), n(67, 1f), n(67, 1f), n(62, 1f, gMaj),
        n(64, 1f, cMaj), n(64, 1f), n(62, 2f, gMaj),
        n(71, 1f, gMaj), n(71, 1f), n(69, 1f, dMin), n(69, 1f),
        n(67, 2f, gMaj),
        n(62, 1f, gMaj), n(67, 1f, cMaj), n(67, 1f), n(67, 1f),
        n(62, 1f, gMaj), n(64, 1f, cMaj), n(64, 1f), n(62, 2f, gMaj),
        n(71, 1f, gMaj), n(71, 1f), n(69, 1f, dMin), n(69, 1f),
        n(67, 3f, gMaj)
      )
    ),
    SongDefinition(
      id = "jingle_bells",
      titles = mapOf(
        AppLanguage.EN to "Jingle Bells",
        AppLanguage.PT to "Bate o Sino (Jingle Bells)",
        AppLanguage.IT to "Jingle Bells (Din Don Dan)",
        AppLanguage.FR to "Vive le Vent",
        AppLanguage.ES to "Cascabel (Jingle Bells)"
      ),
      originBadge = "🔔",
      difficulty = SongDifficulty.MEDIUM,
      defaultBpm = 120,
      recommendedInstrument = InstrumentId.MAGIC_BELL,
      notes = listOf(
        n(64, 1f, cMaj), n(64, 1f), n(64, 2f),
        n(64, 1f, cMaj), n(64, 1f), n(64, 2f),
        n(64, 1f, cMaj), n(67, 1f), n(60, 1.5f), n(62, 0.5f), n(64, 3f),
        n(65, 1f, fMaj), n(65, 1f), n(65, 1.5f), n(65, 0.5f),
        n(65, 1f, cMaj), n(64, 1f), n(64, 1f), n(64, 0.5f), n(64, 0.5f),
        n(67, 1f, gMaj), n(67, 1f), n(65, 1f), n(62, 1f), n(60, 3f, cMaj)
      )
    ),
    SongDefinition(
      id = "row_boat",
      titles = mapOf(
        AppLanguage.EN to "Row, Row, Row Your Boat",
        AppLanguage.PT to "Reme, Reme o Seu Barquinho",
        AppLanguage.IT to "Rema, Rema la Tua Barca",
        AppLanguage.FR to "Rame, Rame Ton Bateau",
        AppLanguage.ES to "Rema, Rema Tu Barquito"
      ),
      originBadge = "⛵",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 96,
      recommendedInstrument = InstrumentId.XYLOPHONE,
      notes = listOf(
        n(60, 1.5f, cMaj), n(60, 1.5f), n(60, 1f), n(62, 0.5f), n(64, 1.5f),
        n(64, 1f, cMaj), n(62, 0.5f), n(64, 1f), n(65, 0.5f), n(67, 2.5f),
        n(72, 0.5f, cMaj), n(72, 0.5f), n(72, 0.5f),
        n(67, 0.5f), n(67, 0.5f), n(67, 0.5f),
        n(64, 0.5f), n(64, 0.5f), n(64, 0.5f),
        n(60, 0.5f), n(60, 0.5f), n(60, 0.5f),
        n(67, 1f, gMaj), n(65, 0.5f), n(64, 1f), n(62, 0.5f), n(60, 2.5f, cMaj)
      )
    ),
    SongDefinition(
      id = "au_clair",
      titles = mapOf(
        AppLanguage.EN to "By the Light of the Moon",
        AppLanguage.PT to "Ao Luar (Au Clair de la Lune)",
        AppLanguage.IT to "Al Chiaro di Luna",
        AppLanguage.FR to "Au Clair de la Lune",
        AppLanguage.ES to "A la Luz de la Luna"
      ),
      originBadge = "FR",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 90,
      recommendedInstrument = InstrumentId.MUSIC_BOX,
      notes = listOf(
        n(65, 1f, fMaj), n(65, 1f), n(65, 1f), n(67, 1f),
        n(69, 2f, fMaj), n(67, 2f, cMaj),
        n(65, 1f, fMaj), n(69, 1f), n(67, 1f, cMaj), n(67, 1f), n(65, 3f, fMaj),
        n(65, 1f, fMaj), n(65, 1f), n(65, 1f), n(67, 1f),
        n(69, 2f, fMaj), n(67, 2f, cMaj),
        n(65, 1f, fMaj), n(69, 1f), n(67, 1f, cMaj), n(67, 1f), n(65, 3f, fMaj)
      )
    ),
    SongDefinition(
      id = "avignon",
      titles = mapOf(
        AppLanguage.EN to "On the Bridge of Avignon",
        AppLanguage.PT to "Na Ponte de Avignon",
        AppLanguage.IT to "Sul Ponte d'Avignone",
        AppLanguage.FR to "Sur le Pont d'Avignon",
        AppLanguage.ES to "En el Puente de Aviñón"
      ),
      originBadge = "FR",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 108,
      recommendedInstrument = InstrumentId.FLUTE,
      notes = listOf(
        n(60, 1f, cMaj), n(60, 1f), n(62, 1f), n(64, 1f),
        n(64, 1f, cMaj), n(65, 1f), n(67, 2f),
        n(64, 1f, cMaj), n(65, 1f), n(67, 2f),
        n(64, 1f, cMaj), n(65, 1f), n(67, 2f),
        n(60, 1f, cMaj), n(60, 1f), n(62, 1f), n(64, 1f),
        n(67, 1f, gMaj), n(65, 1f), n(64, 1f), n(62, 1f), n(60, 2f, cMaj)
      )
    ),
    SongDefinition(
      id = "giro_tondo",
      titles = mapOf(
        AppLanguage.EN to "Ring Around the Rosie",
        AppLanguage.PT to "Roda de Giro Tondo",
        AppLanguage.IT to "Giro Giro Tondo",
        AppLanguage.FR to "Tourne, Tourne en Rond",
        AppLanguage.ES to "Gira en Redondo"
      ),
      originBadge = "IT",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 106,
      recommendedInstrument = InstrumentId.XYLOPHONE,
      notes = listOf(
        n(67, 1f, cMaj), n(64, 1f), n(67, 1f), n(64, 1f),
        n(67, 1f, cMaj), n(69, 1f), n(67, 1f), n(64, 1f),
        n(65, 1f, gMaj), n(62, 1f), n(65, 1f), n(62, 1f),
        n(65, 1f, gMaj), n(67, 1f), n(65, 1f), n(62, 1f),
        n(67, 1f, cMaj), n(64, 1f), n(67, 1f), n(64, 1f),
        n(65, 1f, gMaj), n(62, 1f), n(64, 1f), n(62, 1f), n(60, 2f, cMaj)
      )
    ),
    SongDefinition(
      id = "los_pollitos",
      titles = mapOf(
        AppLanguage.EN to "The Little Chicks Say Peep",
        AppLanguage.PT to "Os Pintinhos Dizem Piu",
        AppLanguage.IT to "I Pulcini Dicono Pio",
        AppLanguage.FR to "Les Poussins Font Piou",
        AppLanguage.ES to "Los Pollitos Dicen"
      ),
      originBadge = "ES",
      difficulty = SongDifficulty.EASY,
      defaultBpm = 104,
      recommendedInstrument = InstrumentId.TRUMPET,
      notes = listOf(
        n(60, 1f, cMaj), n(62, 1f), n(64, 1f), n(65, 1f), n(67, 2f, cMaj), n(67, 2f),
        n(69, 1f, fMaj), n(69, 1f), n(69, 1f), n(69, 1f), n(67, 2f, cMaj), n(67, 2f),
        n(65, 1f, fMaj), n(65, 1f), n(65, 1f), n(65, 1f), n(64, 2f, cMaj), n(64, 2f),
        n(62, 1f, gMaj), n(62, 1f), n(62, 1f), n(62, 1f), n(60, 2f, cMaj), n(60, 2f)
      )
    ),
    SongDefinition(
      id = "arroz_con_leche",
      titles = mapOf(
        AppLanguage.EN to "Rice Pudding Waltz",
        AppLanguage.PT to "Arroz com Leite",
        AppLanguage.IT to "Riso e Latte",
        AppLanguage.FR to "Riz au Lait",
        AppLanguage.ES to "Arroz con Leche"
      ),
      originBadge = "ES",
      difficulty = SongDifficulty.MEDIUM,
      defaultBpm = 100,
      recommendedInstrument = InstrumentId.UKULELE,
      notes = listOf(
        n(67, 1f, cMaj), n(72, 1f), n(67, 1f), n(69, 1f, fMaj),
        n(67, 1f, cMaj), n(65, 1f), n(64, 2f),
        n(62, 1f, gMaj), n(64, 1f), n(65, 1f), n(67, 1f),
        n(64, 1.5f, cMaj), n(60, 2.5f)
      )
    ),
    SongDefinition(
      id = "fur_elise_easy",
      titles = mapOf(
        AppLanguage.EN to "Für Elise (Kids Theme)",
        AppLanguage.PT to "Para Elise (Tema Fácil)",
        AppLanguage.IT to "Per Elisa (Tema Facile)",
        AppLanguage.FR to "La Lettre à Élise (Facile)",
        AppLanguage.ES to "Para Elisa (Tema Fácil)"
      ),
      originBadge = "♪",
      difficulty = SongDifficulty.CHALLENGE,
      defaultBpm = 104,
      recommendedInstrument = InstrumentId.GRAND_PIANO,
      notes = listOf(
        n(76, 0.5f, aMin), n(75, 0.5f), n(76, 0.5f), n(75, 0.5f), n(76, 0.5f),
        n(71, 0.5f), n(74, 0.5f), n(72, 0.5f), n(69, 1.5f, aMin),
        n(60, 0.5f, cMaj), n(64, 0.5f), n(69, 0.5f), n(71, 1.5f, gMaj),
        n(64, 0.5f, cMaj), n(68, 0.5f), n(71, 0.5f), n(72, 1.5f, aMin),
        n(64, 0.5f, cMaj), n(76, 0.5f), n(75, 0.5f), n(76, 0.5f), n(75, 0.5f), n(76, 0.5f),
        n(71, 0.5f), n(74, 0.5f), n(72, 0.5f), n(69, 2f, aMin)
      )
    )
  )

  fun findById(id: String?): SongDefinition? = allSongs.firstOrNull { it.id == id }
}
