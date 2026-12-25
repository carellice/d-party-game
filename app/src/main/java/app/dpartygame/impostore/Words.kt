package app.dpartygame.impostore

/** The secret words, by category: the category is the impostor's only hint. */
object Words {
    private val byCategory: Map<String, String> = linkedMapOf(
        "Cibo" to "Pizza, Lasagne, Gelato, Tiramisù, Carbonara, Sushi, Polenta, Arancino, Parmigiano, Nutella, Pesto, Mozzarella, Popcorn, Hamburger, Cioccolato, Anguria, Minestrone, Cornetto, Focaccia, Caffè, Tartufo, Kebab, Risotto, Cannolo, Prosciutto, Fragola, Miele, Gnocchi, Patatine fritte, Panettone",
        "Animali" to "Gatto, Cane, Elefante, Pinguino, Delfino, Serpente, Zanzara, Giraffa, Leone, Coniglio, Cavallo, Pipistrello, Polpo, Tartaruga, Squalo, Gallina, Scimmia, Farfalla, Riccio, Gufo, Lupo, Cammello, Pavone, Koala, Lumaca, Canguro, Maiale, Fenicottero, Topo, Ape",
        "Luoghi" to "Spiaggia, Ospedale, Aeroporto, Palestra, Biblioteca, Supermercato, Discoteca, Chiesa, Museo, Cinema, Prigione, Castello, Stadio, Farmacia, Campeggio, Ristorante, Cimitero, Parrucchiere, Zoo, Autogrill, Stazione, Mercato, Teatro, Piscina, Faro, Fattoria, Casinò, Ascensore, Luna park, Terme",
        "Mestieri" to "Pompiere, Dentista, Cuoco, Astronauta, Idraulico, Maestra, Giudice, Pilota, Barista, Fotografo, Contadino, Chirurgo, Postino, Meccanico, Attore, Veterinario, Architetto, Tassista, Bagnino, Giornalista, Sarto, Mago, Arbitro, Elettricista, Pescatore, Panettiere, Detective, Ballerina, Falegname, Notaio",
        "In casa" to "Divano, Frigorifero, Lavatrice, Specchio, Forno, Aspirapolvere, Cuscino, Telecomando, Doccia, Scopa, Lampadina, Tappeto, Sveglia, Ombrello, Forbici, Moka, Spazzolino, Armadio, Candela, Chiavi, Ferro da stiro, Balcone, Citofono, Materasso, Padella, Tenda, Bilancia, Presa elettrica, Scolapasta, Cassetto",
        "Sport e giochi" to "Calcio, Tennis, Nuoto, Sci, Pallavolo, Boxe, Scacchi, Ciclismo, Golf, Surf, Rugby, Scherma, Bowling, Arrampicata, Pattinaggio, Yoga, Maratona, Formula 1, Biliardo, Tiro con l’arco, Basket, Karate, Nascondino, Monopoly, Briscola, Equitazione, Ping pong, Freccette, Tombola, Paracadutismo",
        "In viaggio" to "Valigia, Passaporto, Crociera, Tenda da campeggio, Treno, Cartolina, Zaino, Mongolfiera, Hotel, Autostrada, Bussola, Souvenir, Bicicletta, Traghetto, Selfie, Crema solare, Parigi, Venezia, New York, Egitto, Giappone, Vulcano, Deserto, Isola, Montagna, Metropolitana, Mappa, Camper, Benzina, Colosseo",
        "Cinema e storie" to "Titanic, Harry Potter, Batman, Pinocchio, Cenerentola, Dracula, Superman, James Bond, King Kong, Shrek, Biancaneve, Zorro, Sherlock Holmes, Robin Hood, Star Wars, Il Padrino, Jurassic Park, Peter Pan, Frankenstein, Spider-Man, Il Re Leone, Matrix, Rocky, Topolino, Frozen, Indiana Jones, Fantozzi, Cappuccetto Rosso, La Sirenetta, Don Chisciotte",
        "Feste e tradizioni" to "Natale, Matrimonio, Compleanno, Carnevale, Halloween, Capodanno, Befana, Pasqua, Ferragosto, San Valentino, Laurea, Presepe, Fuochi d’artificio, Palloncino, Torta nuziale, Babbo Natale, Uovo di Pasqua, Coriandoli, Brindisi, Regalo, Albero di Natale, Karaoke, Sagra, Testimone di nozze, Festival di Sanremo, Addio al celibato, Grigliata, Bomboniera, Zampogna, Calza",
        "Natura e scienza" to "Luna, Arcobaleno, Terremoto, Fulmine, Sole, Cascata, Neve, Dinosauro, Girasole, Cactus, Fungo, Marea, Eclissi, Nuvola, Diamante, Robot, Microscopio, Calamita, Razzo, Scheletro, Cervello, Tornado, Ghiacciaio, Conchiglia, Bosco, Gravità, Fossile, Rosa, Ragnatela, Telescopio",
    )

    val categories: List<String> = byCategory.keys.toList()

    val all: List<Word> = byCategory.flatMap { (category, words) -> words.split(", ").map { Word(it, category) } }
}
