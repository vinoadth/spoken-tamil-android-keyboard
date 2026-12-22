package com.standardspokentamil

import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class PronunciationActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_pronunciation)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.pron_root)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        buildPronunciation(findViewById(R.id.pron_container))
        buildExamples(findViewById(R.id.pron_examples_container))
    }

    /** Fills the examples section with a Word / IPA / Meaning table. */
    private fun buildExamples(container: LinearLayout) {
        container.addView(bodyText(getString(R.string.pron_examples_body)))
        if (EXAMPLES.isEmpty()) return
        val table = TableLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(12) }
            addView(exampleRow(arrayOf("Word", "IPA", "Meaning"), header = true))
            for (row in EXAMPLES) {
                addView(exampleRow(row))
            }
        }
        container.addView(table)
    }

    private fun exampleRow(cells: Array<String>, header: Boolean = false): TableRow =
        TableRow(this).apply {
            val color = if (header) R.color.app_primary else R.color.app_on_background
            addView(cell(cells[0], sp = 14f, bold = header, color = color, stretch = true))
            addView(cell(cells[1], sp = 14f, mono = !header, bold = header, color = color, stretch = true))
            addView(cell(cells[2], sp = 14f, bold = header, color = color, stretch = true))
        }

    /** Fills the pronunciation section with the letter tables and the nasal-vowel notes. */
    private fun buildPronunciation(container: LinearLayout) {
        container.addView(sectionTitle(getString(R.string.pron_vowels_title), topMarginDp = 24))
        container.addView(letterTable(VOWELS))
        container.addView(bodyText(getString(R.string.pron_vowels_note), topMarginDp = 12))

        container.addView(sectionTitle(getString(R.string.pron_consonants_title)))
        container.addView(bodyText(getString(R.string.pron_consonants_body), topMarginDp = 12))
        container.addView(subTitle(getString(R.string.pron_consonants_stops_title)))
        container.addView(letterTable(CONSONANTS_STOPS))
        container.addView(subTitle(getString(R.string.pron_consonants_sonorants_title)))
        container.addView(letterTable(CONSONANTS_SONORANTS))
        container.addView(bodyText(getString(R.string.pron_consonants_g_note), topMarginDp = 12))

        container.addView(sectionTitle(getString(R.string.pron_nasal_title)))
        container.addView(bodyText(getString(R.string.pron_nasal_body), topMarginDp = 12))
        container.addView(bodyText(getString(R.string.pron_nasal_rule1), topMarginDp = 12))
        container.addView(letterTable(NASAL_NG))
        container.addView(bodyText(getString(R.string.pron_nasal_rule2), topMarginDp = 12))
        container.addView(letterTable(NASAL_CLUSTERS))
        container.addView(bodyText(getString(R.string.pron_nasal_examples), topMarginDp = 12))

        container.addView(sectionTitle(getString(R.string.pron_order_title)))
        container.addView(bodyText(getString(R.string.pron_order_body), topMarginDp = 12))
        container.addView(orderTable(ALPHABET))
    }

    private fun subTitle(text: String): TextView =
        TextView(this).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.app_on_background))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(12) }
        }

    /** Builds a two-up Letter / Order table that lays the alphabet out in sequence. */
    private fun orderTable(letters: List<String>): TableLayout =
        TableLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8) }
            val rows = (letters.size + 1) / 2
            for (i in 0 until rows) {
                addView(orderRow(letters, left = i, right = i + rows))
            }
        }

    private fun orderRow(letters: List<String>, left: Int, right: Int): TableRow =
        TableRow(this).apply {
            addView(cell(letters[left], sp = 18f, bold = true, color = R.color.app_primary, widthDp = 48))
            addView(cell("${left + 1}", sp = 14f, color = R.color.app_on_background, widthDp = 48))
            if (right < letters.size) {
                addView(cell(letters[right], sp = 18f, bold = true, color = R.color.app_primary, widthDp = 48))
                addView(cell("${right + 1}", sp = 14f, color = R.color.app_on_background, stretch = true))
            }
        }

    private fun sectionTitle(text: String, topMarginDp: Int = 20): TextView =
        TextView(this).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.app_primary))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(topMarginDp) }
        }

    private fun bodyText(text: String, topMarginDp: Int = 0): TextView =
        TextView(this).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(ContextCompat.getColor(context, R.color.app_on_background))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(topMarginDp) }
        }

    /** Builds a Letter / IPA / Sound table; the third column is optional. */
    private fun letterTable(rows: List<Array<String>>): TableLayout =
        TableLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8) }
            for (row in rows) {
                addView(letterRow(row))
            }
        }

    private fun letterRow(cells: Array<String>): TableRow =
        TableRow(this).apply {
            addView(cell(cells[0], sp = 18f, bold = true, color = R.color.app_primary, widthDp = 48))
            addView(cell(cells[1], sp = 16f, mono = true, color = R.color.app_on_background, widthDp = 64))
            if (cells.size > 2) {
                addView(cell(cells[2], sp = 14f, color = R.color.app_on_background, stretch = true))
            }
        }

    private fun cell(
        text: String,
        sp: Float,
        bold: Boolean = false,
        mono: Boolean = false,
        color: Int,
        widthDp: Int = 0,
        stretch: Boolean = false,
    ): TextView = TextView(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(ContextCompat.getColor(context, color))
        if (bold) setTypeface(typeface, Typeface.BOLD)
        if (mono) typeface = Typeface.MONOSPACE
        gravity = Gravity.CENTER_VERTICAL
        val params = TableRow.LayoutParams(
            if (widthDp > 0) dp(widthDp) else TableRow.LayoutParams.WRAP_CONTENT,
            TableRow.LayoutParams.WRAP_CONTENT,
        )
        if (stretch) {
            params.width = 0
            params.weight = 1f
        }
        params.topMargin = dp(4)
        params.bottomMargin = dp(4)
        layoutParams = params
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private companion object {
        // Letter, IPA, sound. The tables here and in README.md copy chapter 2 of the Standard Spoken Tamil book.
        val VOWELS = listOf(
            arrayOf("a", "a", "short open vowel"),
            arrayOf("á", "aː", "long open vowel"),
            arrayOf("i", "i", "short close front vowel"),
            arrayOf("í", "iː", "long close front vowel"),
            arrayOf("u", "u", "short close back rounded vowel"),
            arrayOf("ú", "uː", "long close back rounded vowel"),
            arrayOf("e", "e̞", "short mid front vowel"),
            arrayOf("é", "e̞ː", "long mid front vowel"),
            arrayOf("o", "o̞", "short mid back rounded vowel"),
            arrayOf("ó", "o̞ː", "long mid back rounded vowel"),
            arrayOf("à", "æ", "short near-open front vowel"),
            arrayOf("æ", "æː", "long near-open front vowel"),
            arrayOf("ì", "y̆", "ultra-short close front rounded vowel"),
            arrayOf("ù", "ɯ̆", "ultra-short close back unrounded vowel"),
        )

        val CONSONANTS_STOPS = listOf(
            arrayOf("k", "k", "voiceless velar stop"),
            arrayOf("g", "ɡ", "voiced velar stop"),
            arrayOf("ĉ", "t͡ʃ", "voiceless post-alveolar affricate"),
            arrayOf("j", "d͡ʒ", "voiced post-alveolar affricate"),
            arrayOf("ţ", "ʈ", "voiceless retroflex stop"),
            arrayOf("ḑ", "ɖ", "voiced retroflex stop"),
            arrayOf("t", "t̪", "voiceless dental stop"),
            arrayOf("d", "d̪", "voiced dental stop"),
            arrayOf("p", "p", "voiceless bilabial stop"),
            arrayOf("b", "b", "voiced bilabial stop"),
        )

        val CONSONANTS_SONORANTS = listOf(
            arrayOf("m", "m", "bilabial nasal"),
            arrayOf("ǹ", "n̪", "dental nasal"),
            arrayOf("n", "n", "alveolar nasal"),
            arrayOf("ņ", "ɳ", "retroflex nasal"),
            arrayOf("ñ", "ɲ", "palatal nasal"),
            arrayOf("ň", "ŋ", "velar nasal (the ng in English sing)"),
            arrayOf("ŋ", "Ṽ", "nasalisation of the preceding vowel (word-final; no consonant is pronounced)"),
            arrayOf("f", "f", "voiceless labiodental fricative"),
            arrayOf("ğ", "w", "labial–velar approximant (or [ɡ])"),
            arrayOf("s", "s", "voiceless alveolar fricative"),
            arrayOf("z", "z", "voiced alveolar fricative"),
            arrayOf("ş", "ʂ", "voiceless retroflex fricative"),
            arrayOf("h", "h", "voiceless glottal fricative"),
            arrayOf("v", "ʋ", "voiced labiodental approximant (lower lip touching upper front teeth)"),
            arrayOf("y", "j", "palatal approximant"),
            arrayOf("r", "ɾ", "alveolar tap"),
            arrayOf("ŗ", "r", "alveolar trill"),
            arrayOf("l", "l", "alveolar lateral approximant"),
            arrayOf("ļ", "ɭ", "retroflex lateral approximant"),
            arrayOf("ǯ", "ɻ", "retroflex approximant"),
        )

        // Complete ordered inventory; positions 1..44 are rendered from this order.
        val ALPHABET = listOf(
            "a", "á", "i", "í", "u", "ú", "e", "é", "à", "æ", "o",
            "ó", "ì", "ù", "ŋ", "k", "g", "ğ", "ň", "ĉ", "j", "ñ",
            "ţ", "ḑ", "ņ", "t", "d", "ǹ", "p", "b", "m", "ŗ", "n",
            "y", "r", "l", "v", "f", "ǯ", "ļ", "ş", "s", "z", "h",
        )

        val NASAL_NG = listOf(
            arrayOf("aŋ", "ã"),
            arrayOf("áŋ", "ãː"),
            arrayOf("eŋ", "ẽ̞"),
            arrayOf("éŋ", "ẽ̞ː"),
            arrayOf("oŋ", "õ̞"),
            arrayOf("óŋ", "õ̞ː"),
            arrayOf("uŋ", "ũ"),
        )

        val NASAL_CLUSTERS = listOf(
            arrayOf("ňg", "ŋɡ", "saňgùli [saŋɡɯli], chain"),
            arrayOf("ñj", "ɲd͡ʒ", "árañjù [aːɾaɲd͡ʒɯ̆], orange"),
            arrayOf("ņḑ", "ɳɖ", "naņḑù [naɳɖɯ̆], crab"),
            arrayOf("ǹd", "n̪d̪", "paǹdù [pan̪d̪ɯ̆], ball"),
            arrayOf("mb", "mb", "uḑumbù [uɖumbɯ̆], monitor lizard"),
        )

        // Word, IPA, meaning. Mirrors the examples table in README.md.
        val EXAMPLES = listOf(
            arrayOf("aìs kaţţi", "[ay̆s kaʈːi]", "ice chunk or ice cube"),
            arrayOf("aņil", "[aɳil]", "squirrel"),
            arrayOf("áḑù", "[aːɖɯ̆]", "goat"),
            arrayOf("árañjù", "[aːɾaɲd͡ʒɯ̆]", "orange"),
            arrayOf("í", "[iː]", "housefly"),
            arrayOf("uḑumbù", "[uɖumbɯ̆]", "monitor lizard"),
            arrayOf("uļi", "[uɭi]", "awl"),
            arrayOf("úñjal", "[uːɲd͡ʒal]", "swing"),
            arrayOf("eŗumbù", "[e̞rumbɯ̆]", "ant"),
            arrayOf("éņi", "[e̞ːɳi]", "ladder"),
            arrayOf("odaḑù", "[o̞d̪aɖɯ̆]", "lips"),
            arrayOf("kayìŗù", "[kay̆rɯ̆]", "rope"),
            arrayOf("karaḑi", "[kaɾaɖi]", "bear"),
            arrayOf("kiļi", "[kiɭi]", "parrot"),
            arrayOf("kúḑù", "[kuːɖɯ̆]", "nest"),
            arrayOf("kogà", "[ko̞ɡæ]", "cave"),
            arrayOf("koḑi", "[ko̞ɖi]", "flag"),
            arrayOf("jáḑi", "[d͡ʒaːɖi]", "jar"),
            arrayOf("jeţţù", "[d͡ʒe̞ʈːɯ̆]", "jet"),
            arrayOf("taţţù", "[t̪aʈːɯ̆]", "plate"),
            arrayOf("paţţáŋ púĉĉi", "[paʈːaː̃ puːt͡ʃːi]", "butterfly"),
            arrayOf("paţţoŋ", "[paʈːõ̞]", "kite"),
            arrayOf("paǹdù", "[pan̪d̪ɯ̆]", "ball"),
            arrayOf("pánà", "[paːnæ]", "pot"),
            arrayOf("pæņţù", "[pæːɳʈɯ̆]", "pants"),
            arrayOf("breḑḑù", "[bɾe̞ɖːɯ̆]", "bread"),
            arrayOf("maroŋ", "[maɾõ̞]", "tree"),
            arrayOf("mínù", "[miːnɯ̆]", "fish"),
            arrayOf("muǹdùri", "[mun̪d̪ɯɾi]", "cashew"),
            arrayOf("meǯùgùvatti", "[me̞ɻɯɡɯʋat̪ːi]", "candle"),
            arrayOf("naņḑù", "[naɳɖɯ̆]", "crab"),
            arrayOf("nattà", "[nat̪ːæ]", "snail"),
            arrayOf("rójá", "[ro̞ːd͡ʒaː]", "rose"),
            arrayOf("lifţ", "[lifʈ]", "lift (elevator)"),
            arrayOf("vaļàyal", "[ʋaɭæjal]", "bangle"),
            arrayOf("váĉĉù", "[ʋaːt͡ʃːɯ̆]", "watch (wristwatch)"),
            arrayOf("váǯà", "[ʋaːɻæ]", "banana"),
            arrayOf("véli", "[ʋe̞ːli]", "fence"),
            arrayOf("fænù", "[fæːnɯ̆]", "fan"),
            arrayOf("şárţs", "[ʂaːɾʈs]", "shorts"),
            arrayOf("şú", "[ʂuː]", "shoe"),
            arrayOf("saìkkìl", "[say̆kːyl]", "bicycle"),
            arrayOf("saňgùli", "[saŋɡɯli]", "chain"),
            arrayOf("siňgoŋ", "[siŋɡõ̞]", "lion"),
            arrayOf("sóļoŋ", "[so̞ːɭõ̞]", "corn"),
            arrayOf("zíbrákŗásiň", "[ziːbɾaːkraːsiŋ]", "zebra crossing"),
            arrayOf("zú", "[zuː]", "zoo"),
            arrayOf("hárţs", "[haːɾʈs]", "hearts (card game)"),
            arrayOf("hóţţel", "[ho̞ːʈːe̞l]", "hotel"),
            arrayOf("póğádà", "[po̞ːwaːd̪æ]", "don't go"),
        )
    }
}
