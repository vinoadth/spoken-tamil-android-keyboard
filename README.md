# Standard Spoken Tamil Keyboard

An Android on-screen keyboard for typing Tamil in the **Standard Spoken Tamil (SST)**
romanization. The layout is a port of the X11 `in(tam_sst)` keyboard layout.

## Keyboard layout

### Lower case

```
 1   2   3   4   5   6   7   8   9   0
 ǹ   ù   e   r   t   y   u   i   o   p
   a   s   d   f   g   h   j   k   l
 ⇧   ǯ   à   ĉ   v   b   n   m   ⌫
?123  🌐  ,  [     space     ]  .  ⏎
```

### Upper case

```
 !   @   #   $   %   ^   &   *   (   )
 ņ   è   é   ŗ   ţ   ì   ú   í   ó   p
   á   ş   ḑ   f   ğ   h   ñ   k   ļ
 ⇧   z   æ   ĉ   v   b   ň   ŋ   ⌫
?123  🌐  ,  [     space     ]  .  ⏎
```

## Using the keyboard

- **⇧ Shift**: tap once for a single upper-case letter; double-tap for caps lock.
- **Long-press** a letter to pick any of its characters, including the plain
  ASCII letter shown in the key's corner.
- **Long-press** `.` for the two dots below a letter (`◌̤`, typed after the
  letter), and `[` or `]` on the ?123 page for `〔` and `〕`.
- **🌐 Globe**: tap to return to your previous keyboard; long-press to choose
  another keyboard. Hidden when no other keyboard is enabled.
- **?123**: numbers and symbols.
- **⌫ Backspace**: hold to delete repeatedly.

## Pronunciation

The keyboard writes Tamil in a Latin alphabet with diacritics, where each letter
maps to a single Standard Spoken Tamil sound. The tables below give the
[IPA](https://en.wikipedia.org/wiki/International_Phonetic_Alphabet) value of every
letter. Long-press a key to reach its diacritic forms.

### Vowels

| Letter | IPA | Sound |
| :----: | :-: | ----- |
| a | `a` | short open vowel |
| á | `aː` | long open vowel |
| i | `i` | short close front vowel |
| í | `iː` | long close front vowel |
| u | `u` | short close back rounded vowel |
| ú | `uː` | long close back rounded vowel |
| e | `e̞` | short mid front vowel |
| é | `e̞ː` | long mid front vowel |
| o | `o̞` | short mid back rounded vowel |
| ó | `o̞ː` | long mid back rounded vowel |
| à | `æ` | short near-open front vowel |
| æ | `æː` | long near-open front vowel |
| ì | `y̆` | ultra-short close front rounded vowel |
| ù | `ɯ̆` | ultra-short close back unrounded vowel |

> Note on ù: right before or after r, l, ļ, ǯ or v, ù is not ultra-short but a normal short [ɯ], as in meǯùgùvatti [me̞ɻɯɡɯʋat̪ːi] and muǹdùri [mun̪d̪ɯɾi].

### Consonants

The consonant inventory is divided below into stops and affricates, followed by
nasals, fricatives, approximants, and rhotics.

#### Stops and affricates

| Letter | IPA | Sound |
| :----: | :-: | ----- |
| k | `k` | voiceless velar stop |
| g | `ɡ` | voiced velar stop |
| ĉ | `t͡ʃ` | voiceless post-alveolar affricate |
| j | `d͡ʒ` | voiced post-alveolar affricate |
| ţ | `ʈ` | voiceless retroflex stop |
| ḑ | `ɖ` | voiced retroflex stop |
| t | `t̪` | voiceless dental stop |
| d | `d̪` | voiced dental stop |
| p | `p` | voiceless bilabial stop |
| b | `b` | voiced bilabial stop |

#### Nasals, fricatives, approximants, and rhotics

| Letter | IPA | Sound |
| :----: | :-: | ----- |
| m | `m` | bilabial nasal |
| ǹ | `n̪` | dental nasal |
| n | `n` | alveolar nasal |
| ņ | `ɳ` | retroflex nasal |
| ñ | `ɲ` | palatal nasal |
| ň | `ŋ` | velar nasal (the ng in English sing) |
| ŋ | `Ṽ` | nasalisation of the preceding vowel (word-final; no consonant is pronounced) |
| f | `f` | voiceless labiodental fricative |
| ğ | `w` | labial–velar approximant (or [ɡ]) |
| s | `s` | voiceless alveolar fricative |
| z | `z` | voiced alveolar fricative |
| ş | `ʂ` | voiceless retroflex fricative |
| h | `h` | voiceless glottal fricative |
| v | `ʋ` | voiced labiodental approximant (lower lip touching upper front teeth) |
| y | `j` | palatal approximant |
| r | `ɾ` | alveolar tap |
| ŗ | `r` | alveolar trill |
| l | `l` | alveolar lateral approximant |
| ļ | `ɭ` | retroflex lateral approximant |
| ǯ | `ɻ` | retroflex approximant |

> Note on ğ: ğ is normally pronounced [w], with rounded lips and no teeth touching. If someone pronounces it as [ɡ], listeners do not perceive any difference. In careful or formal reading you may also hear [ɣ], a soft sound made at the back of the mouth.

### Nasal vowels and nasal clusters

A nasal letter does one of two things: ŋ nasalises the vowel before it, and every other nasal letter is a real consonant.

1. Vowel + ŋ: a ŋ written after a vowel is not a separate consonant. It nasalises the vowel before it, shown in IPA as a tilde (◌̃), and keeps that vowel’s quality and length:

   | Spelling | IPA | | Spelling | IPA |
   | :------: | :-: | - | :------: | :-: |
   | aŋ | `ã`  | | óŋ | `õ̞ː` |
   | áŋ | `ãː` | | uŋ | `ũ`  |
   | eŋ | `ẽ̞`  | | | |
   | éŋ | `ẽ̞ː` | | | |
   | oŋ | `õ̞`  | | | |

2. Nasal + stop: both consonants are pronounced. Do not mix up ŋ and ň: ň is a real ng sound, as in English sing.

   | Spelling | IPA | Example |
   | :------: | :-: | ------- |
   | ňg | `ŋɡ` | saňgùli [saŋɡɯli], chain |
   | ñj | `ɲd͡ʒ` | árañjù [aːɾaɲd͡ʒɯ̆], orange |
   | ņḑ | `ɳɖ` | naņḑù [naɳɖɯ̆], crab |
   | ǹd | `n̪d̪` | paǹdù [pan̪d̪ɯ̆], ball |
   | mb | `mb` | uḑumbù [uɖumbɯ̆], monitor lizard |

For example, avaŋ is [aʋã] and maroŋ is [maɾõ̞].

### Complete alphabetical order

The complete ordered inventory of letters used in the Spoken Tamil transliteration
system is listed below. Examples and vocabulary throughout this guide follow this
sequential order.

| Letter | Order | | Letter | Order |
| :----: | :---: | - | :----: | :---: |
| a | 1  | | ţ | 23 |
| á | 2  | | ḑ | 24 |
| i | 3  | | ņ | 25 |
| í | 4  | | t | 26 |
| u | 5  | | d | 27 |
| ú | 6  | | ǹ | 28 |
| e | 7  | | p | 29 |
| é | 8  | | b | 30 |
| à | 9  | | m | 31 |
| æ | 10 | | ŗ | 32 |
| o | 11 | | n | 33 |
| ó | 12 | | y | 34 |
| ì | 13 | | r | 35 |
| ù | 14 | | l | 36 |
| ŋ | 15 | | v | 37 |
| k | 16 | | f | 38 |
| g | 17 | | ǯ | 39 |
| ğ | 18 | | ļ | 40 |
| ň | 19 | | ş | 41 |
| ĉ | 20 | | s | 42 |
| j | 21 | | z | 43 |
| ñ | 22 | | h | 44 |

### Examples

The vocabulary list below demonstrates typical Spoken Tamil words along with their
IPA pronunciations and meanings.

| Word | IPA | Meaning |
| ---- | --- | ------- |
| aìs kaţţi | `[ay̆s kaʈːi]` | ice chunk or ice cube |
| aņil | `[aɳil]` | squirrel |
| áḑù | `[aːɖɯ̆]` | goat |
| árañjù | `[aːɾaɲd͡ʒɯ̆]` | orange |
| í | `[iː]` | housefly |
| uḑumbù | `[uɖumbɯ̆]` | monitor lizard |
| uļi | `[uɭi]` | awl |
| úñjal | `[uːɲd͡ʒal]` | swing |
| eŗumbù | `[e̞rumbɯ̆]` | ant |
| éņi | `[e̞ːɳi]` | ladder |
| odaḑù | `[o̞d̪aɖɯ̆]` | lips |
| kayìŗù | `[kay̆rɯ̆]` | rope |
| karaḑi | `[kaɾaɖi]` | bear |
| kiļi | `[kiɭi]` | parrot |
| kúḑù | `[kuːɖɯ̆]` | nest |
| kogà | `[ko̞ɡæ]` | cave |
| koḑi | `[ko̞ɖi]` | flag |
| jáḑi | `[d͡ʒaːɖi]` | jar |
| jeţţù | `[d͡ʒe̞ʈːɯ̆]` | jet |
| taţţù | `[t̪aʈːɯ̆]` | plate |
| paţţáŋ púĉĉi | `[paʈːaː̃ puːt͡ʃːi]` | butterfly |
| paţţoŋ | `[paʈːõ̞]` | kite |
| paǹdù | `[pan̪d̪ɯ̆]` | ball |
| pánà | `[paːnæ]` | pot |
| pæņţù | `[pæːɳʈɯ̆]` | pants |
| breḑḑù | `[bɾe̞ɖːɯ̆]` | bread |
| maroŋ | `[maɾõ̞]` | tree |
| mínù | `[miːnɯ̆]` | fish |
| muǹdùri | `[mun̪d̪ɯɾi]` | cashew |
| meǯùgùvatti | `[me̞ɻɯɡɯʋat̪ːi]` | candle |
| naņḑù | `[naɳɖɯ̆]` | crab |
| nattà | `[nat̪ːæ]` | snail |
| rójá | `[ro̞ːd͡ʒaː]` | rose |
| lifţ | `[lifʈ]` | lift (elevator) |
| vaļàyal | `[ʋaɭæjal]` | bangle |
| váĉĉù | `[ʋaːt͡ʃːɯ̆]` | watch (wristwatch) |
| váǯà | `[ʋaːɻæ]` | banana |
| véli | `[ʋe̞ːli]` | fence |
| fænù | `[fæːnɯ̆]` | fan |
| şárţs | `[ʂaːɾʈs]` | shorts |
| şú | `[ʂuː]` | shoe |
| saìkkìl | `[say̆kːyl]` | bicycle |
| saňgùli | `[saŋɡɯli]` | chain |
| siňgoŋ | `[siŋɡõ̞]` | lion |
| sóļoŋ | `[so̞ːɭõ̞]` | corn |
| zíbrákŗásiň | `[ziːbɾaːkraːsiŋ]` | zebra crossing |
| zú | `[zuː]` | zoo |
| hárţs | `[haːɾʈs]` | hearts (card game) |
| hóţţel | `[ho̞ːʈːe̞l]` | hotel |
| póğádà | `[po̞ːwaːd̪æ]` | don't go |

## Setup

1. Install the app and open **Standard Spoken Tamil Keyboard**.
2. Tap **Enable keyboard** and turn on *Tamil (Standard Spoken Tamil)*.
3. Tap **Select keyboard** and choose it.
4. Try it in the text field on the same screen.

## Building

Requires Android Studio (or the Android SDK) and JDK 17+. The app supports
Android 8.0 (API 26) and later.

```bash
./gradlew assembleDebug        # build the APK
./gradlew testDebugUnitTest    # run unit tests
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Word suggestions

The bar above the keys knows Spoken Tamil grammar. It scrolls sideways.

- **While you type** it completes the word. Shift and long-press can be skipped: `vidù` finds `víḑù`.
- **A root or a plain noun offers its other forms**, also when the stem changes:
  `víḑù` gives `víţţùkkù`, `víţţùlà`, …; `varù` gives `vaŗàŋ`, `vara`, `vaǹdù`, ….
- **A complete word offers endings**: `varùváŋ` gives `varùváná`, `varùváŋnù`, …. After picking a
  suggestion, press ⌫ once to remove the space and get the endings of that word.
- **After a space** it predicts the next word from the words before it. Verbs follow the subject:
  `náŋ … vaŗàŋ`, `ava … vaŗá`.

### Updating the words

Everything comes from `app/src/main/assets/language_model.tsv`, which is generated from the Spoken Tamil
database (`sst-lingua-data`) of the book project. That folder is only read. When the data has improved:

```bash
cd ../spoken-tamil-doc/sst-lingua-data && .venv/bin/python tools/build_duckdb.py   # refresh build/sst.duckdb
cd - && make language-model        # rebuild the suggestions; SST_DATA=/path if the folder is elsewhere
make test                          # check the new file
make prediction-quality            # optional: measure it on sentences left out of the model
```

The DuckDB file and the Neo4j graph are built from the same data files, so DuckDB is enough here.

- Forms the author has not checked yet are included with a lower weight.
- `dictionary-builder/endings.tsv` lists the endings the keyboard joins to a word by itself (question
  `-á`, quote `-ìnù`, …), each with the place in the book that shows the join. Add a row to teach it another.

## Privacy

The keyboard works entirely offline and collects no data. See the
[Privacy Policy](PRIVACY_POLICY.md).

## License

[MIT](LICENSE) © 2026 Vinoth G <vinoth@mail.ru>
