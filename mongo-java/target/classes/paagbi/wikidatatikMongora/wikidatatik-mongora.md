# Wikidatatik MongoDBra (Java)

## Helburua

Marie Curie gaiarekin lotutako bilaketa-terminoak erabilita, gehienez 40 Wikidata entitate inportatzen dira. Programak QID bakarrak biltzen ditu eta entitate bakoitzaren fitxa osoa deskargatzen du REST API v1 bidez. Gehieneko kopurua WIKIDATA_MAX_ITEMS aldagaiaren bidez alda daiteke.

## Prozesua

1. Bilaketa-terminoak ingelesez bilatu GET /search/items bidez, emaitzak orrialdeka eskuratuz.
2. QID errepikatuak saihestu eta Marie Curie (Q7186) beti gehitu.
3. Entitate bakoitzaren fitxa osoa GET /entities/items/{QID} bidez deskargatu.
4. MongoDBn 10 dokumentuko sortetan gorde edo eguneratu. APIa ez gehiegi kargatzeko, eskaeren artean itxaron eta erroreetan berriro saiatu.

## MongoDBko egitura

Datu-basea wikidata da, eta bilduma wikidataDatuak:

    {
      "_id": "Q7186",
      "metadata": {
        "source": "Wikidata REST API v1",
        "retrievedAt": "inportazio-data",
        "searchTerms": ["Marie Curie"]
      },
      "data": {
        "id": "Q7186",
        "labels": {},
        "descriptions": {},
        "statements": {},
        "aliases": {},
        "sitelinks": {}
      }
    }

data eremuak Wikidataren erantzun osoa gordetzen du. QIDa _id gisa erabiltzeak dokumentuak berriz inportatzean eguneratzea ahalbidetzen du; metadata.searchTerms eremuak entitatea zein bilaketaren bidez aurkitu den adierazten du.

## Exekuzioa

Beharrezkoa: Java 25, MongoDB martxan eta Maven proiektua (MongoDBren driver sinkronoa badu).

PowerShellen, mongo-java proiektuaren erro-direktoriotik, ingurune-aldagai hauek ezar daitezke:

    $env:MONGODB_URI = "mongodb://localhost:27017"
    $env:MONGODB_DATABASE = "wikidata"
    $env:MONGODB_COLLECTION = "wikidataDatuak"
    $env:WIKIDATA_MAX_ITEMS = "40"

IDEtik, WikidataMongoImporter klasea Java aplikazio gisa exekutatu.

## Mugak

Bilaketek konfiguratutako terminoekin bat datozen testu-emaitzak aurkitzen dituzte; ez dituzte automatikoki Marie Curie-rekin lotutako entitate guztiak aurkitzen. Propietateen balioak eta QIDak data.statements eremuan gordetzen dira, jatorrizko egituran. Datu gehiago inportatzeko, handitu WIKIDATA_MAX_ITEMS eta gehitu terminoak SEARCH_TERMS zerrendan.

## Erreferentziak

- [Wikidata REST API: oinarrizko helbidea, dokumentazioa eta erabilera-mugak](https://www.wikidata.org/wiki/Wikidata:REST_API)
- [Wikibase REST APIaren OpenAPI dokumentazioa](https://doc.wikimedia.org/Wikibase/master/js/rest-api/)
- [Elementuen bilaketa: erantzuna eta parametroak](https://phabricator.wikimedia.org/T383132)
- [Bilaketaren orrialdekatzea: 500 emaitza arte eta offset parametroa](https://phabricator.wikimedia.org/T389013)

