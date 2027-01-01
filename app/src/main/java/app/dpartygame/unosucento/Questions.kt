package app.dpartygame.unosucento

import app.dpartygame.plain
import kotlin.random.Random

/** Answered by choosing one of [options], or by writing a word, or a [number]. The [level] is how many people out of 100 can do it. */
data class Question(
    val level: Int,
    val text: String,
    /** The right one, then the other ways to write it. */
    val answers: List<String>,
    val why: String,
    val options: List<String> = emptyList(),
    val number: Boolean = false,
) {
    fun isRight(given: String): Boolean = when {
        options.isNotEmpty() -> given == answers[0]
        number -> given.toLongOrNull() == answers[0].toLong()
        else -> answers.any { plain(it) == plain(given.trim().replace(Article, "")) }
    }

    private companion object {
        val Article = Regex("^(il|lo|la|i|gli|le|un|uno|una) |^(l|un)['’]", RegexOption.IGNORE_CASE)
    }
}

/** All of them can be solved by looking and thinking, without knowing anything. The levels are our own guess, not a survey. */
object Questions {
    private class Level(val percent: Int) {
        val questions = mutableListOf<Question>()

        fun choose(text: String, right: String, vararg wrong: String, why: String) {
            questions += Question(percent, text, listOf(right), why, options = listOf(right) + wrong)
        }

        fun number(text: String, right: Int, why: String) {
            questions += Question(percent, text, listOf("$right"), why, number = true)
        }

        fun word(text: String, vararg right: String, why: String) {
            questions += Question(percent, text, right.toList(), why)
        }
    }

    private fun level(percent: Int, fill: Level.() -> Unit) = Level(percent).apply(fill).questions

    val all: List<Question> = listOf(
        level(90) {
            choose("Che cosa viene dopo?\n🔴 🔵 🔴 🔵 🔴", "🔵", "🔴", "🟢", "🟡", why = "Rosso e blu si alternano.")
            choose("Quale nome si legge uguale anche al contrario?", "ANNA", "LUCA", "SARA", "MARIO", why = "ANNA al contrario è ancora ANNA.")
            number("Quante lettere ha la parola CINQUE?", 6, why = "C-I-N-Q-U-E: sono sei, non cinque.")
            choose("Sono le 00:59. Tra un minuto che ore segna l’orologio digitale?", "01:00", "00:60", "01:59", "00:00", why = "Dopo 59 minuti scatta l’ora.")
            choose("Togli la prima lettera a SCALA. Che cosa resta?", "CALA", "SCAL", "ALA", "SALA", why = "S + CALA.")
            choose("Chi è l’intruso?\n🍎 🍌 🥕 🍇", "🥕", "🍎", "🍌", "🍇", why = "La carota è l’unica che non è un frutto.")
            choose("Quale parola nasconde dell’ORO?", "TESORO", "TEMPO", "TORRE", "ARGENTO", why = "TES-ORO.")
            number("Quale numero manca?\n1  2  3  5  6  7", 4, why = "Dal 3 si salta al 5.")
        },
        level(80) {
            number("Continua la serie:\n20  17  14  11  …", 8, why = "Si toglie 3 ogni volta.")
            choose("Ieri era lunedì. Che giorno sarà domani?", "Mercoledì", "Martedì", "Giovedì", "Domenica", why = "Oggi è martedì, domani mercoledì.")
            number("Quante zampe hanno in tutto due cani e una gallina?", 10, why = "4 + 4 + 2.")
            choose("Togli la prima lettera: quale resta una parola italiana?", "PORTO", "LIBRO", "SEDIA", "MELA", why = "P-ORTO. Le altre diventano IBRO, EDIA, ELA.")
            choose("Marta è più alta di Lucia. Lucia è più alta di Giulia. Chi è la più bassa?", "Giulia", "Lucia", "Marta", "Non si può sapere", why = "Marta, poi Lucia, poi Giulia.")
            choose("Quale lettera resta uguale se la guardi allo specchio?", "A", "F", "L", "R", why = "La A ha la parte destra uguale alla sinistra.")
            number("In una scatola ci sono 3 scatolette, e in ogni scatoletta 2 palline. Quante palline ci sono?", 6, why = "3 × 2.")
            word("Rimetti in ordine le lettere e trova un animale:\nE N A C", "cane", why = "C-A-N-E.")
            number("Le facce opposte di un dado sommano sempre 7. Se sopra c’è il 2, che numero c’è sotto?", 5, why = "2 + 5 = 7.")
        },
        level(70) {
            choose("Quale parola ha tutte e cinque le vocali?", "AIUOLE", "ALBERO", "FINESTRA", "MUSICA", why = "A-I-U-O-L-E: una sola consonante.")
            number("Continua la serie:\n1  2  4  8  16  …", 32, why = "Ogni numero è il doppio di quello prima.")
            number("Quante A ci sono in «La banana è matura»?", 6, why = "l-A b-A-n-A-n-A è m-A-t-u-r-A: una, tre e due.")
            number("Sei in fila alla cassa: 3 persone davanti e 4 dietro. Quante persone ci sono in fila, te compreso?", 8, why = "3 + 4 + te.")
            number("Oggi è il 31 del mese. Che numero avrà il giorno di domani?", 1, why = "Dopo il 31 comincia sempre un mese nuovo.")
            choose("Quale numero è l’intruso?", "35", "12", "24", "48", why = "È l’unico dispari.")
            choose("Quale mese nasconde un numero?", "SETTEMBRE", "GENNAIO", "MAGGIO", "APRILE", why = "SETTE-MBRE.")
            choose("Pesa di più un chilo di ferro o un chilo di piume?", "Pesano uguale", "Il ferro", "Le piume", "Dipende dalle piume", why = "Un chilo è un chilo.")
            word("Quale lettera continua la serie?\nA  C  E  G  …", "I", why = "Una sì e una no: A b C d E f G h I.")
        },
        level(60) {
            word("Il papà di Luca ha tre figli. Due si chiamano Anna e Paolo. Come si chiama il terzo?", "Luca", why = "È il papà di Luca!")
            number("Quanti quadrati ci sono, di ogni grandezza?\n⬜⬜\n⬜⬜", 5, why = "Quattro piccoli, più quello grande che formano insieme.")
            word("Quale lettera continua la serie?\nL  M  M  G  V  …", "S", "sabato", why = "Sono i giorni della settimana: dopo venerdì viene Sabato.")
            number("Elisa ha 5 fratelli maschi. Ognuno di loro ha una sola sorella. Quanti figli ci sono in famiglia?", 6, why = "La sorella è sempre Elisa: 5 + 1.")
            choose(
                "Quale frase dice la verità?", "Questa frase ha cinque parole", "Questa frase ha quattro parole", "Questa frase ha sei parole", "Questa frase ne ha tre",
                why = "Sono tutte di cinque parole, ma solo una lo dice.",
            )
            number("Quanto fa il doppio della metà di 10?", 10, why = "La metà è 5, il doppio di 5 è di nuovo 10.")
            choose("Quale numero resta uguale se giri il telefono sottosopra?", "96", "66", "86", "16", why = "Il 9 diventa 6, il 6 diventa 9, e si scambiano di posto.")
            choose("Tutti i gatti di Anna sono neri. Micio è un gatto bianco. Che cosa è sicuro?", "Micio non è di Anna", "Micio è di Anna", "Anna ha un solo gatto", "Anna ha anche Micio", why = "Se fosse di Anna, sarebbe nero.")
            number("Quante E ci sono nella parola PERFETTAMENTE?", 4, why = "p-E-r-f-E-t-t-a-m-E-n-t-E.")
        },
        level(50) {
            choose("Quale parola, letta al contrario, diventa un’altra parola italiana?", "ENOTECA", "CUCINA", "GIARDINO", "BOTTEGA", why = "ENOTECA al contrario è ACETONE.")
            number("UNO vale 3, TRE vale 3, QUATTRO vale 7, CINQUE vale 6.\nQuanto vale SETTE?", 5, why = "Conta le lettere: S-E-T-T-E.")
            choose("Quale parola resta uguale se giri il telefono sottosopra?", "SOS", "OTTO", "ALA", "MAMMA", why = "S, O e S sottosopra restano S, O e S.")
            number("Con un taglio dritto togli una punta piccola piccola a un foglio rettangolare. Quanti angoli ha adesso il foglio?", 5, why = "Dove c’era un angolo ora ce ne sono due: 3 + 2.")
            number("Scrivi tutti i numeri da 1 a 50. Quante volte scrivi la cifra 9?", 5, why = "9, 19, 29, 39 e 49.")
            choose("Un treno elettrico va verso nord. Il vento soffia verso est. Da che parte va il fumo?", "Da nessuna parte", "Verso est", "Verso sud", "Verso ovest", why = "Un treno elettrico non fa fumo.")
            word("Quale lettera continua la serie?\nU  D  T  Q  C  S  …", "S", "sette", why = "Uno, Due, Tre, Quattro, Cinque, Sei… Sette.")
            word("Leggi bene. Quale parola è di troppo?\n«Il gatto di Marta dorme sul\nsul divano rosso»", "sul", why = "«Sul» è scritto due volte: alla fine della riga e all’inizio dell’altra.")
            number("Un orologio a lancette è fermo. Quante volte al giorno segna l’ora giusta?", 2, why = "Una volta di notte e una di giorno.")
            choose("Ada arriva prima di Bea. Carlo arriva dopo Dino. Bea arriva prima di Dino. Chi è ultimo?", "Carlo", "Dino", "Bea", "Ada", why = "Ada, Bea, Dino, Carlo.")
            number("Quanto fa?\n9 × 8 × 7 × 6 × 5 × 4 × 3 × 2 × 1 × 0", 0, why = "Qualunque cosa per zero fa zero.")
            number("Su un tavolo ci sono 12 mele. Tu ne prendi 5. Quante mele hai?", 5, why = "Quelle che hai preso.")
        },
        level(45) {
            choose("Devi prendere 3 pillole, una ogni mezz’ora. Quanto tempo passa dalla prima all’ultima?", "1 ora", "1 ora e mezza", "2 ore", "Mezz’ora", why = "Subito, dopo mezz’ora, dopo un’ora.")
            choose("In una corsa superi chi è al secondo posto. In che posizione sei?", "Secondo", "Primo", "Terzo", "Non si può sapere", why = "Prendi il suo posto. Il primo è ancora davanti.")
            number("Continua la serie:\n1  1  2  3  5  8  …", 13, why = "Ogni numero è la somma dei due prima: 5 + 8.")
            number("Quanti mesi dell’anno hanno almeno 28 giorni?", 12, why = "Tutti!")
            word("Leggi solo le iniziali. Che cosa ti viene?\n«Se ogni notte non ozi…»", "sonno", why = "Se Ogni Notte Non Ozi: S-O-N-N-O.")
            number("Un pastore ha 17 pecore. Scappano tutte tranne 9. Quante ne restano?", 9, why = "«Tutte tranne 9»: ne restano 9.")
            number("Quale numero manca?\n2  4  6\n3  6  9\n4  8  ?", 12, why = "Ogni riga aggiunge sempre lo stesso numero: 4, 8, 12.")
            number("In una stanza quadrata c’è un gatto in ogni angolo. Ogni gatto vede 3 gatti. Quanti gatti ci sono?", 4, why = "Uno per angolo: ciascuno vede gli altri tre.")
            word("Quale lettera chiude la serie?\nG F M A M G L A S O N …", "D", "dicembre", why = "Sono i mesi: manca Dicembre.")
            choose("Più ne togli, più diventa grande. Che cos’è?", "Un buco", "Un debito", "Una pila di piatti", "Un’ombra", why = "Più terra togli, più il buco cresce.")
            number("CANE = 4\nFORMICA = 6\nRAGNO = 8\nGALLINA = ?", 2, why = "Non sono le lettere: sono le zampe.")
            word("In quale mese si dorme di meno?", "febbraio", why = "Ha meno notti di tutti gli altri.")
            choose("Ogni volta cambia una sola lettera. Quale parola può venire dopo?\nPANE  RANE  RAME  …", "FAME", "REMI", "MARE", "ARMA", why = "RAME, FAME: cambia solo la prima.")
        },
        level(40) {
            word("Quale parola sta bene davanti a tutte e tre?\n…LAVORO  …STAZIONE  …GIRO", "capo", why = "Capolavoro, capostazione, capogiro.")
            number("In un cassetto buio ci sono tanti calzini rossi e blu, mischiati. Quanti ne devi prendere, come minimo, per averne di sicuro due uguali?", 3, why = "I primi due possono essere diversi. Il terzo è per forza uguale a uno dei due.")
            number("Quante ore passano dalle 22 di lunedì alle 7 di mercoledì?", 33, why = "24 ore fino alle 22 di martedì, più altre 9.")
            choose("Che cosa metti tra 4 e 5 per avere un numero più grande di 4 e più piccolo di 5?", "Una virgola", "Un più", "Un meno", "Un per", why = "4,5.")
            word("Tra una parola e l’altra si nasconde un animale. Quale?\n«Di sera canto poco»", "topo", why = "Di sera can-TO PO-co.")
            number("Quanti tagli servono per dividere un tronco in 10 pezzi?", 9, why = "L’ultimo taglio fa due pezzi.")
            choose("Due monete fanno 1,50 €. Una delle due non è da 1 €. Quali sono?", "1 € e 50 centesimi", "2 € e 50 centesimi", "Due da 75 centesimi", "Non è possibile", why = "Una non è da 1 €: è quella da 50 centesimi. L’altra sì.")
            choose("Quale parola ha le stesse vocali di MONTAGNA, nello stesso ordine?", "COLLANA", "CAMPAGNA", "BOTTIGLIA", "PORTONE", why = "O-A-A, come c-O-ll-A-n-A.")
            choose("Se CANE si scrive DBOF, come si scrive GATTO?", "HBUUP", "HBTTP", "FZSSN", "HCUUP", why = "Ogni lettera diventa quella che la segue nell’alfabeto.")
            word("Con tutte le lettere di ATTORE si scrive il posto dove lavora. Quale?", "teatro", why = "A-T-T-O-R-E, T-E-A-T-R-O.")
            word("Dopodomani è sabato. Che giorno era l’altro ieri?", "martedì", why = "Oggi è giovedì, ieri era mercoledì, l’altro ieri martedì.")
        },
        level(35) {
            number("Un libro costa 10 € più metà del suo prezzo. Quanti euro costa?", 20, why = "Se 10 € sono una metà, anche l’altra metà vale 10 €.")
            number("Una lumaca sale su un muro di 5 metri. Di giorno sale di 3 metri, di notte scivola giù di 2. In quale giorno arriva in cima?", 3, why = "Il terzo giorno parte da 2 metri, sale di 3 ed è arrivata.")
            choose("Un orologio digitale segna 12:21, che si legge uguale anche al contrario. Quando succede di nuovo?", "13:31", "12:12", "13:13", "21:12", why = "13:31 è la prima: 21:12 arriva molto dopo.")
            word("Quale parola finisce la prima e comincia la seconda?\nGIRA( ? )GGIATO", "sole", why = "Girasole e soleggiato.")
            number("Un solo numero, scritto in lettere, ha tante lettere quanto vale. Quale?", 3, why = "T-R-E.")
            number("Quanti cani arrivano prima del prossimo gatto?\n🐶🐱🐶🐶🐱🐶🐶🐶🐱…", 4, why = "Uno, due, tre… e poi quattro.")
            number("Quanti numeri di due cifre hanno le due cifre uguali?", 9, why = "11, 22, 33 e così via fino a 99.")
            number("Continua la serie:\n3  4  6  9  13  …", 18, why = "Si aggiunge 1, poi 2, 3, 4… e adesso 5.")
            word("Quale parola sta bene dietro a tutte e tre?\nASCIUGA…  CORRI…  BACIA…", "mano", why = "Asciugamano, corrimano, baciamano.")
            word("Tra una parola e l’altra si nasconde una città. Quale?\n«Io dico molto meno di te»", "Como", why = "Io di-CO MO-lto meno di te.")
            number("Continua la serie:\n1  4  9  16  25  …", 36, why = "1 × 1, 2 × 2, 3 × 3… e adesso 6 × 6.")
        },
        level(30) {
            number("Quanto fa undicimila più undicento più undici?", 12111, why = "Undicento è 1100: 11000 + 1100 + 11.")
            number("Un padre e un figlio hanno in tutto 36 anni. Il padre ne ha 30 più del figlio. Quanti anni ha il figlio?", 3, why = "3 e 33: la differenza è 30 e la somma 36. Con 6 la somma sarebbe 42.")
            number("Ci sono 10 candele accese e ognuna dura 3 ore. Subito il vento ne spegne 3. Quante candele ci sono ancora il giorno dopo?", 3, why = "Le altre 7 si sono consumate. Restano solo quelle spente dal vento.")
            number("Scrivi tutti i numeri da 1 a 20. Quante volte scrivi la cifra 1?", 12, why = "Una nell’1, una nel 10, due nell’11 e una in ognuno degli otto da 12 a 19.")
            number("Una ninfea raddoppia ogni giorno. In 30 giorni copre tutto il lago. In quanti giorni ne copre metà?", 29, why = "Il giorno dopo raddoppia, e lo copre tutto.")
            word("Quale parola sta bene davanti a tutte e tre?\n…GIORNO  …BUSTO  …FONDO", "mezzo", why = "Mezzogiorno, mezzobusto, mezzofondo.")
            number("Anna ha il doppio delle caramelle di Bruno. Se gliene dà 3, ne hanno lo stesso numero. Quante ne ha Anna?", 12, why = "12 e 6: dandone 3, diventano 9 e 9.")
            choose("Guardi un orologio a lancette, senza numeri, in uno specchio. Sembrano le 3 in punto. Che ore sono?", "Le 9", "Le 3", "Le 6", "Le 12", why = "Lo specchio scambia destra e sinistra: la lancetta corta punta dall’altra parte.")
            word("Metti in ordine alfabetico i numeri da 1 a 10, scritti in lettere. Quale viene per primo?", "cinque", "5", why = "Cinque, dieci, due, nove, otto…")
            choose("Tra 20 minuti mancherà mezz’ora a mezzogiorno. Che ore sono?", "11:10", "11:30", "11:50", "10:50", why = "Mezz’ora a mezzogiorno sono le 11:30. Venti minuti prima, le 11:10.")
        },
        level(25) {
            choose("5 macchine fanno 5 viti in 5 minuti. Quanto ci mettono 100 macchine a fare 100 viti?", "5 minuti", "100 minuti", "1 minuto", "20 minuti", why = "Ogni macchina fa una vite in 5 minuti, e lavorano tutte insieme.")
            number("In una famiglia ogni figlio, maschio o femmina, ha almeno un fratello e almeno una sorella. Quanti figli ci sono, come minimo?", 4, why = "Due maschi e due femmine: con uno solo, lui non avrebbe un fratello.")
            number("Un dado è sul tavolo e mostra il 6. Quanto fa la somma di tutte le altre facce?", 15, why = "1 + 2 + 3 + 4 + 5.")
            number("In una fila Marco è il quindicesimo da sinistra e anche il quindicesimo da destra. Quante persone ci sono?", 29, why = "14 da una parte, 14 dall’altra, e Marco.")
            number("Cinque amici si stringono tutti la mano, una volta per coppia. Quante strette di mano sono?", 10, why = "4 + 3 + 2 + 1.")
            number("Continua la serie:\n2  3  5  7  11  13  …", 17, why = "Sono i numeri che si dividono solo per 1 e per sé stessi.")
            word("Oggi è lunedì. Che giorno viene prima di quello che viene dopo domani?", "martedì", why = "Dopo domani viene mercoledì. Prima di mercoledì c’è martedì.")
            word("Quale parola tutti leggono sbagliata, anche i professori?", "sbagliata", why = "Come altro si può leggere «sbagliata»?")
        },
        level(20) {
            choose("Un panino e un’acqua costano 5,50 €. Il panino costa 5 € più dell’acqua. Quanto costa l’acqua?", "25 centesimi", "50 centesimi", "75 centesimi", "1 €", why = "0,25 e 5,25. Con 50 centesimi la differenza sarebbe solo 4,50 €.")
            number("Un mattone pesa un chilo più mezzo mattone. Quanti chili pesano un mattone e mezzo?", 3, why = "Mezzo mattone pesa un chilo, uno intero due: 2 + 1.")
            number("2 e 3 fanno 10\n7 e 2 fanno 63\n6 e 5 fanno 66\n8 e 4 fanno …", 96, why = "Si sommano e si moltiplica per il primo: (8 + 4) × 8.")
            number("Paolo ha 10 anni e sua madre 34. Tra quanti anni lei avrà il doppio degli anni di lui?", 14, why = "24 e 48: tra loro ci sono sempre 24 anni.")
            number("Una campana batte 3 rintocchi: dal primo all’ultimo passano 4 secondi. Quanti secondi passano se ne batte 6?", 10, why = "Contano gli intervalli, di 2 secondi: con 6 rintocchi sono 5.")
            choose("In un negozio 8 costa 1 €, 24 costa 2 € e 135 costa 3 €. Che cosa vende?", "Numeri civici", "Viti", "Uova", "Corda al metro", why = "Si paga una cifra alla volta: 1 € l’una.")
            choose("Un prezzo sale del 10%, poi scende del 10%. Rispetto all’inizio com’è?", "Un po’ più basso", "Uguale", "Un po’ più alto", "Dipende dal prezzo", why = "100, poi 110, poi 99: il secondo 10% è più grande.")
            number("Da una barca pende una scaletta: l’acqua copre 2 gradini, distanti 20 cm. La marea sale di 20 cm l’ora. Quanti gradini copre dopo 3 ore?", 2, why = "La barca galleggia, e la scaletta sale con lei.")
        },
        level(15) {
            choose(
                "Il premio è in una scatola, e una sola scritta è vera.\nRossa: «È qui»\nBlu: «Non è qui»\nVerde: «Non è nella rossa»", "Nella blu", "Nella rossa", "Nella verde", "Non si può sapere",
                why = "Se è nella blu, solo la verde dice il vero. Nella rossa o nella verde, le scritte vere sarebbero due.",
            )
            number("Un treno lungo 1 km entra in una galleria lunga 1 km, a 60 km all’ora. Dopo quanti minuti è tutto fuori?", 2, why = "Da quando entra la testa a quando esce la coda fa 2 km, uno al minuto.")
            number("Quante cifre servono per numerare le pagine di un libro da 1 a 100?", 192, why = "9 per i numeri a una cifra, 180 per quelli a due, 3 per il 100.")
            number("Quanti quadrati ci sono, di ogni grandezza?\n⬜⬜⬜\n⬜⬜⬜\n⬜⬜⬜", 14, why = "9 piccoli, 4 da due per due, e quello grande.")
            number("È un numero di due cifre che sommate fanno 9. Letto al contrario vale 27 in meno. Qual è?", 63, why = "6 + 3 = 9 e 63 − 36 = 27.")
            choose("Un uomo senza fratelli né sorelle guarda un ritratto e dice: «Suo padre è il figlio di mio padre». Chi c’è nel ritratto?", "Suo figlio", "Lui stesso", "Suo padre", "Suo nonno", why = "Il figlio di suo padre è lui. Quindi è lui il padre di chi è nel ritratto.")
            number("In un torneo di tennis ci sono 64 giocatori, e chi perde è fuori. Quante partite si giocano in tutto?", 63, why = "Ogni partita elimina un giocatore, e ne resta uno.")
            number("Ho meno di 50 biglie. Se le divido per 2 ne avanza 1, per 3 ne avanzano 2, per 5 ne avanzano 4. Quante sono?", 29, why = "Con una in più si dividerebbero per 2, per 3 e per 5: 30.")
            number("Continua la serie:\n1  2  6  24  120  …", 720, why = "Si moltiplica per 2, per 3, per 4, per 5… e adesso per 6.")
            number("Quante volte compare la lettera E in questa domanda?", 7, why = "quant-E volt-E compar-E la l-E-tt-E-ra E in qu-E-sta domanda.")
        },
        level(10) {
            choose(
                "Ogni carta ha una lettera da un lato e un numero dall’altro. Ne vedi quattro:\nA  K  4  7\n«Dietro una vocale c’è sempre un pari». Quali devi girare, per forza, per controllare?",
                "A e 7", "A e 4", "Solo la A", "Tutte", why = "La A deve avere un pari, e il 7 non deve avere una vocale. Dietro al 4 va bene qualunque cosa.",
            )
            number("Con 3 bottiglie vuote te ne danno una piena. Ne compri 9. Quante ne bevi in tutto?", 13, why = "9, poi 3 con le vuote, poi 1 con quelle tre.")
            number("Vai da casa al mare a 60 km all’ora e torni a 30. Qual è la velocità media del viaggio?", 40, why = "Al ritorno ci metti il doppio. Per 60 km: un’ora e poi due, cioè 120 km in 3 ore.")
            number("Una tavoletta ha 4 file da 6 quadretti. Ogni volta spezzi un solo pezzo in due. Quante volte devi farlo per separarli tutti?", 23, why = "Ogni volta c’è un pezzo in più: da 1 a 24 servono 23 volte, comunque tu faccia.")
            number("Una di 8 monete uguali pesa un po’ di più. Con una bilancia a due piatti, quante pesate bastano per trovarla di sicuro?", 2, why = "3 contro 3. Poi, tra le tre più pesanti, 1 contro 1. Se sono pari, resta da pesare le altre due.")
            choose(
                "C’è chi dice sempre il vero e chi mente sempre. Ugo dice: «Io e Pia mentiamo tutti e due». Che cosa sono?", "Ugo mente, Pia dice il vero", "Mentono tutti e due", "Ugo dice il vero, Pia mente", "Dicono il vero tutti e due",
                why = "Se Ugo dicesse il vero, mentirebbe. Quindi mente, e non mentono tutti e due.",
            )
            choose("Alle 3 e un quarto, che angolo c’è tra le due lancette?", "7 gradi e mezzo", "0 gradi", "15 gradi", "3 gradi", why = "Nel frattempo anche la lancetta delle ore si è mossa: un quarto dei 30 gradi tra il 3 e il 4.")
            number("Un cubo fatto di 27 cubetti viene dipinto da fuori. Quanti cubetti hanno esattamente due facce dipinte?", 12, why = "Uno al centro di ogni spigolo, e gli spigoli sono 12.")
            number("Quanto fa la somma di tutti i numeri da 1 a 100?", 5050, why = "1 + 100, 2 + 99, 3 + 98…: 50 coppie da 101.")
        },
        level(5) {
            number("Continua la serie:\n1\n11\n21\n1211\n111221\n…", 312211, why = "Ogni riga legge quella prima: tre 1, due 2, un 1.")
            number("Un pesce ha la testa di 9 cm. La coda è lunga come la testa più mezzo corpo. Il corpo è lungo come testa e coda insieme. Quanti cm è lungo tutto?", 72, why = "Testa 9, coda 27, corpo 36.")
            number("Un’auto copre il numero del suo posto. Quale?\n16  06  68  88  🚗  98", 87, why = "Guardali dall’altra parte, sottosopra: 86, 87, 88, 89, 90, 91.")
            number("Tre scatole: mele, pere, e mele con pere. Le etichette sono tutte sbagliate. Quanti frutti devi tirare fuori, come minimo, per sapere che cosa c’è in ognuna?", 1, why = "Dalla scatola «mele con pere», che ha un frutto solo. Le altre due vanno di conseguenza.")
            number("Ogni fratello ha tante sorelle quanti fratelli. Ogni sorella ha il doppio di fratelli che di sorelle. Quanti figli sono in tutto?", 7, why = "4 maschi e 3 femmine: un fratello ne ha 3 e 3, una sorella 4 e 2.")
            word("«L’altro ieri avevo 16 anni, e l’anno prossimo ne compirò 19». Che giorno è, se è vero?", "1 gennaio", "primo gennaio", "capodanno", "primo dell’anno", "1º gennaio", "gennaio 1", why = "Li compie il 31 dicembre: ieri 17, quest’anno 18, l’anno prossimo 19. Oggi è il primo gennaio.")
            number("Continua la serie:\n77  49  36  18  …", 8, why = "Si moltiplicano le cifre: 7 × 7, 4 × 9, 3 × 6, 1 × 8.")
            number("8809 = 6\n7111 = 0\n2172 = 0\n6666 = 4\n2581 = ?", 2, why = "Conta i cerchietti: l’8 ne ha due.")
            choose(
                "Tre porte, un premio. Ne scegli una. Il conduttore, che sa tutto, ne apre un’altra: vuota. Se cambi porta, quante probabilità hai?", "2 su 3", "1 su 2", "1 su 3", "3 su 4",
                why = "La prima scelta è giusta 1 volta su 3. In tutte le altre, il premio è dietro la porta rimasta.",
            )
        },
        level(1) {
            number("Quante volte in un giorno la lancetta dei minuti raggiunge quella delle ore?", 22, why = "Ogni 65 minuti e mezzo circa: 11 volte ogni 12 ore, non 12.")
            number("20 porte chiuse, 20 persone. La prima cambia stato a tutte, la seconda a una ogni 2, la terza a una ogni 3, e così via. Quante restano aperte?", 4, why = "La 1, la 4, la 9 e la 16: solo loro vengono toccate un numero dispari di volte.")
            number("Continua la serie:\n10  11  12  13  14  20  22  101  …", 1010, why = "È sempre il numero dieci, scritto in base 10, 9, 8, 7, 6, 5, 4, 3… e 2.")
            number("Quanti numeri da 1 a 1000 contengono almeno un 7?", 271, why = "Senza il 7 restano 9 cifre per ogni posto: 1000 − 9 × 9 × 9.")
            number("100 kg di angurie sono acqua al 99%. Stanno al sole e l’acqua scende al 98%. Quanti kg pesano adesso?", 50, why = "La parte secca è sempre 1 kg, ma adesso è il 2% del totale.")
            number("Due treni distanti 100 km si vengono incontro, a 50 km all’ora ciascuno. Una mosca vola avanti e indietro tra i due a 75 km all’ora. Quanti km fa prima che si incontrino?", 75, why = "I treni si incontrano dopo un’ora, e la mosca in un’ora fa 75 km.")
            number("Moltiplica tutti i numeri da 1 a 25. Con quanti zeri finisce il risultato?", 6, why = "Ogni 5 fa uno zero: 5, 10, 15 e 20 ne hanno uno, 25 ne ha due.")
            number("Continua la serie:\n3  3  3  7  6  3  5  …", 4, why = "Sono le lettere di uno, due, tre, quattro, cinque, sei, sette… e otto.")
        },
    ).flatten()

    /** From the easiest to the hardest. */
    val levels: List<Int> = all.map { it.level }.distinct()

    /** One question for each level, among those not [seen] yet, with the options shuffled. */
    fun draw(seen: Set<String>, random: Random): List<Question> = levels.map { level ->
        val questions = all.filter { it.level == level }
        questions.filter { it.text !in seen }.ifEmpty { questions }.random(random).let { it.copy(options = it.options.shuffled(random)) }
    }

    /** [seen] and one more; when a level has no new ones left, it starts over. */
    fun see(seen: Set<String>, question: Question): Set<String> {
        val level = all.filter { it.level == question.level }.map { it.text }.toSet()
        return if ((seen + question.text).containsAll(level)) seen - level + question.text else seen + question.text
    }
}
