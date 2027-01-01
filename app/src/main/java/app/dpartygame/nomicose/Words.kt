package app.dpartygame.nomicose

/** What the phone can answer, letter by letter: names, things, animals and cities. Letters too hard in Italian are left out. */
object Words {
    private val byLetter: Map<Char, List<List<String>>> = """
        Anna, Andrea, Alice, Antonio, Alessandro, Arianna / Ago, Armadio, Anello, Aquilone, Accendino, Aspirapolvere / Aquila, Ape, Asino, Anatra, Alce, Agnello / Ancona, Aosta, Atene, Amsterdam, Arezzo, Avellino
        Beatrice, Bruno, Barbara, Bianca, Bernardo, Benedetta / Bottiglia, Bicicletta, Borsa, Bilancia, Bottone, Batteria / Balena, Bruco, Bisonte, Babbuino, Bradipo, Barbagianni / Bari, Bologna, Berlino, Barcellona, Brescia, Bergamo
        Carlo, Chiara, Claudia, Cristina, Camilla, Cesare / Chiave, Cuscino, Coltello, Candela, Cappello, Cucchiaio / Cane, Cavallo, Coniglio, Canguro, Capra, Coccodrillo / Catania, Cagliari, Como, Copenaghen, Caserta, Cremona
        Davide, Daniela, Diego, Dario, Diana, Domenico / Dado, Divano, Disco, Ditale, Damigiana, Diario / Delfino, Dromedario, Daino, Donnola, Dingo, Dugongo / Dublino, Dresda, Danzica, Dakar, Dallas, Düsseldorf
        Elena, Emanuele, Elisa, Enrico, Eva, Edoardo / Elastico, Elica, Elmetto, Etichetta, Enciclopedia, Estintore / Elefante, Ermellino, Emù, Echidna / Empoli, Enna, Edimburgo, Eboli, Ercolano, Erice
        Francesco, Federica, Fabio, Flavia, Filippo, Francesca / Forbici, Forchetta, Foglio, Frigorifero, Fischietto, Fionda / Farfalla, Falco, Foca, Formica, Fenicottero, Furetto / Firenze, Foggia, Ferrara, Forlì, Francoforte, Frosinone
        Giulia, Giovanni, Giorgio, Greta, Gaia, Gabriele / Gomma, Guanto, Ghirlanda, Gancio, Gonna, Grattugia / Gatto, Giraffa, Gufo, Gallina, Gorilla, Granchio / Genova, Gorizia, Grosseto, Ginevra, Granada, Glasgow
        Irene, Ivan, Ilaria, Isabella, Ignazio, Igor / Imbuto, Incudine, Interruttore, Impermeabile, Insegna, Inchiostro / Iguana, Ippopotamo, Istrice, Iena, Ibis, Impala / Imola, Istanbul, Ivrea, Imperia, Innsbruck, Isernia
        Luca, Laura, Lorenzo, Lucia, Leonardo, Ludovica / Lampada, Libro, Lavagna, Lenzuolo, Lente, Lucchetto / Leone, Lupo, Lepre, Lucertola, Lontra, Lama / Lecce, Livorno, Lucca, Londra, Lisbona, Latina
        Marco, Maria, Matteo, Martina, Michele, Marta / Martello, Matita, Maglione, Mappa, Mestolo, Microfono / Mucca, Maiale, Medusa, Marmotta, Mosca, Merlo / Milano, Modena, Messina, Madrid, Monaco, Matera
        Nicola, Noemi, Nadia, Nina, Nello, Norma / Nastro, Nave, Navicella, Nido, Nacchere, Navigatore / Narvalo, Nutria, Nasello, Nandù, Nibbio, Nasica / Napoli, Novara, Nuoro, Nizza, Nairobi, Norimberga
        Olga, Omar, Orazio, Ornella, Ottavia, Oscar / Ombrello, Orologio, Occhiali, Orecchino, Oblò, Organo / Orso, Oca, Orca, Otaria, Ornitorinco, Orango / Oristano, Otranto, Oslo, Orvieto, Oxford, Olbia
        Paolo, Paola, Pietro, Piero, Patrizia, Pasquale / Penna, Pentola, Piatto, Pallone, Pettine, Portafoglio / Pecora, Pinguino, Panda, Polpo, Pappagallo, Pipistrello / Palermo, Parma, Padova, Pisa, Parigi, Perugia
        Roberto, Rosa, Riccardo, Rita, Rebecca, Raffaele / Righello, Radio, Rastrello, Rubinetto, Ruota, Racchetta / Rana, Ragno, Riccio, Renna, Rinoceronte, Rondine / Roma, Rimini, Ravenna, Rieti, Reggio Calabria, Rotterdam
        Sara, Stefano, Silvia, Simone, Sofia, Sergio / Sedia, Scarpa, Specchio, Spazzola, Scala, Sveglia / Serpente, Scimmia, Squalo, Scoiattolo, Struzzo, Salmone / Siena, Salerno, Siracusa, Savona, Siviglia, Stoccolma
        Tommaso, Teresa, Tiziana, Tiziano, Tullio, Tania / Tavolo, Tazza, Telefono, Tappeto, Tamburo, Telescopio / Tigre, Topo, Tartaruga, Toro, Tasso, Tonno / Torino, Trieste, Trento, Taranto, Tokyo, Tunisi
        Ugo, Umberto, Ursula, Ulisse, Ubaldo / Uncino, Uniforme, Ukulele, Uncinetto, Urna / Upupa, Usignolo, Uria, Uistitì / Udine, Urbino, Utrecht, Ulm, Uppsala
        Valentina, Vincenzo, Valerio, Vittoria, Viola, Vito / Vaso, Valigia, Ventilatore, Violino, Vite, Vassoio / Volpe, Vipera, Vespa, Vitello, Visone, Vongola / Venezia, Verona, Viterbo, Vicenza, Valencia, Vienna
        Zeno, Zaira, Zoe, Zaccaria, Zita / Zaino, Zappa, Zerbino, Zattera, Zanzariera, Zuccheriera / Zebra, Zanzara, Zecca, Zibellino, Zebù, Zibetto / Zurigo, Zagabria, Zara, Zanzibar
    """.trim().lines().associate { line ->
        line.trim()[0] to line.split("/").map { words -> words.split(",").map(String::trim) }
    }

    val letters: Set<Char> = byLetter.keys

    /** The words for [letter], one list for each [Category]. */
    fun of(letter: Char): List<List<String>> = byLetter.getValue(letter)
}
