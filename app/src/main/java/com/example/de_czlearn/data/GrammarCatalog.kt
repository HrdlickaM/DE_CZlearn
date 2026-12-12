package com.example.de_czlearn.data

import com.example.de_czlearn.model.GrammarExample
import com.example.de_czlearn.model.GrammarQuestion
import com.example.de_czlearn.model.GrammarSection
import com.example.de_czlearn.model.GrammarTopic

object GrammarCatalog {

    val topics: List<GrammarTopic> = listOf(
        // ============================================================
        // LEKCE 1 (Strana 2 z přiložených materiálů)
        // ============================================================
        GrammarTopic(
            id = "g_adjektiv",
            lessonId = 1,
            order = 1,
            title = "Adjektivdeklination vor Nomen ohne Artikel",
            czechSubtitle = "Skloňování přídavných jmen bez členu",
            refCode = "G: 5.1",
            summaryCz = "Pokud před podstatným jménem nestojí žádný člen (např. „sonniger Balkon“, „neue Küche“), převezme koncovku určitého členu (der/die/das) samotné přídavné jméno.",
            sections = listOf(
                GrammarSection.RuleCard(
                    title = "Zlaté pravidlo",
                    bodyCz = "Přídavná jména před podstatným jménem bez členu mají v 1., 4. a 3. pádě jednotného i množného čísla koncovky určitého členu (der → -er, das → -es, die → -e, den → -en, dem → -em).",
                    highlight = "der → -er | das → -es | die → -e | den → -en | dem → -em"
                ),
                GrammarSection.TableSection(
                    title = "Přehled koncovek (Nom., Akk., Dat.)",
                    headers = listOf("Pád", "Maskulinum (M)", "Neutrum (N)", "Femininum (F)", "Plural (M, N, F)"),
                    rows = listOf(
                        listOf("Nom.", "der → sonniger Balkon", "das → helles Zimmer", "die → neue Küche", "die → alte Fenster"),
                        listOf("Akk.", "den → sonnigen Balkon", "das → helles Zimmer", "die → neue Küche", "die → alte Fenster"),
                        listOf("Dat.", "mit dem → mit sonnigem Balkon", "in dem → in hellem Zimmer", "mit der → mit neuer Küche", "mit den → mit alten Fenstern")
                    ),
                    footerNote = "V Dativu množného čísla se navíc k podstatnému jménu přidává -n (mit alten Fenstern)."
                ),
                GrammarSection.ExampleListSection(
                    title = "Příklady pro test",
                    examples = listOf(
                        GrammarExample("Wir suchen eine Wohnung mit sonnigem Balkon.", "Hledáme byt se slunným balkonem.", "Dat. M (-em)"),
                        GrammarExample("Die Wohnung hat ein helles Zimmer... vs. Helles Zimmer gesucht!", "Světlý pokoj hledán! (bez členu)", "Nom. N (-es)"),
                        GrammarExample("In neuer Küche kocht man gern.", "V nové kuchyni se vaří rádo.", "Dat. F (-er)"),
                        GrammarExample("Ich mag ruhige Nachbarn und alte Bäume.", "Mám rád klidné sousedy a staré stromy.", "Akk. Pl (-e)")
                    )
                )
            )
        ),
        GrammarTopic(
            id = "g_wechsel_bedeutung",
            lessonId = 1,
            order = 2,
            title = "Wechselpräpositionen – význam",
            czechSubtitle = "9 obousměrných předložek místa",
            refCode = "G: 6.2",
            summaryCz = "Devět prostorových předložek (an, auf, in, hinter, vor, über, unter, neben, zwischen) se může pojit jak se 3. pádem (kde?), tak se 4. pádem (kam?).",
            hasPrepositionDiagram = true,
            sections = listOf(
                GrammarSection.TableSection(
                    title = "Přehled předložek a rozdíl an vs. auf",
                    headers = listOf("Předložka", "Význam", "Typický příklad"),
                    rows = listOf(
                        listOf("an", "u, na (svislé ploše / u kraje)", "Das Bild hängt an der Wand."),
                        listOf("auf", "na (vodorovné ploše, s dotykem)", "Die Lampe steht auf dem Tisch."),
                        listOf("in", "v, do (uvnitř prostoru)", "Der Schrank steht in der Ecke."),
                        listOf("hinter", "za", "Der Stuhl steht hinter dem Sofa."),
                        listOf("vor", "před", "Der Teppich liegt vor dem Bett."),
                        listOf("über", "nad (bez dotyku)", "Die Lampe hängt über dem Esstisch."),
                        listOf("unter", "pod", "Die Tasche liegt unter dem Stuhl."),
                        listOf("neben", "vedle", "Die Kommode steht neben dem Bett."),
                        listOf("zwischen", "mezi (dvěma věcmi)", "Der Tisch steht zwischen dem Sofa und dem Regal.")
                    )
                ),
                GrammarSection.RuleCard(
                    title = "Častá chyba v testech: an vs. auf vs. über",
                    bodyCz = "Na svislou plochu (stěna, okno, dveře) použij vždy AN. Na vodorovnou plochu s dotykem (stůl, podlaha, parapet) použij AUF. Nad něčím bez dotyku je ÜBER."
                )
            )
        ),
        GrammarTopic(
            id = "g_wechsel_kasus",
            lessonId = 1,
            order = 3,
            title = "Wechselpräpositionen: Wo? vs. Wohin?",
            czechSubtitle = "3. pád (Dativ) vs. 4. pád (Akkusativ) a stažené tvary",
            refCode = "G: 6.2",
            summaryCz = "Otázka „Wo?“ (kde se něco nachází = klid/pozice) vyžaduje Dativ. Otázka „Wohin?“ (kam se něco dává = pohyb/směr) vyžaduje Akkusativ.",
            sections = listOf(
                GrammarSection.ComparisonSection(
                    leftTitle = "Wohin? → Akkusativ (Pohyb)",
                    leftItems = listOf(
                        "an, auf, in, hinter, vor, über, unter, neben, zwischen",
                        "Stažené tvary: an + das → ans | in + das → ins",
                        "Hovorově: aufs, hinters, übers, vors, unters / aufn, hintern, übern, untern",
                        "Wohin stellst du die Gläser? → Ich stelle die Gläser auf den Tisch.",
                        "Wohin steckt Christian das Handy? → Er steckt es in die Hosentasche."
                    ),
                    rightTitle = "Wo? → Dativ (Pozice)",
                    rightItems = listOf(
                        "an, auf, in, hinter, vor, über, unter, neben, zwischen",
                        "Stažené tvary: an + dem → am | in + dem → im",
                        "Hovorově: aufm, hinterm, überm, vorm, unterm",
                        "Wo stehen die Gläser? → Die Gläser stehen auf dem Tisch.",
                        "Wo steckt das Handy? → Das Handy steckt in der Hosentasche."
                    )
                ),
                GrammarSection.TableSection(
                    title = "Rychlá kontrola členů pro Dativ vs. Akkusativ",
                    headers = listOf("Rod", "Wohin? (Akkusativ)", "Wo? (Dativ)"),
                    rows = listOf(
                        listOf("Maskulinum (der Tisch)", "auf den Tisch", "auf dem Tisch"),
                        listOf("Neutrum (das Sofa)", "hinter das (hinters) Sofa", "hinter dem Sofa"),
                        listOf("Femininum (die Wand)", "an die Wand", "an der Wand"),
                        listOf("Plural (die Stühle)", "zwischen die Stühle", "zwischen den Stühlen")
                    )
                )
            )
        ),
        GrammarTopic(
            id = "g_perfekt_pos",
            lessonId = 1,
            order = 4,
            title = "Perfekt: stellen/stehen, legen/liegen, …",
            czechSubtitle = "Slovesa pohybu (pravidelná) vs. polohy (nepravidelná)",
            refCode = "G: 6.2",
            summaryCz = "Slovesa vyjadřující pohyb/změnu místa (Wohin? + Akk.) tvoří Perfektum pravidelně (-t). Slovesa vyjadřující klidovou polohu (Wo? + Dat.) jsou nepravidelná (-en), s výjimkou slovesa stecken.",
            sections = listOf(
                GrammarSection.ComparisonSection(
                    leftTitle = "Bewegung (Wohin? + Akk.) – pravidelná",
                    leftItems = listOf(
                        "stellen – hat gestellt (postavit)",
                        "legen – hat gelegt (položit)",
                        "hängen – hat gehängt (pověsit)",
                        "setzen – hat gesetzt (posadit)",
                        "stecken – hat gesteckt (strčit)"
                    ),
                    rightTitle = "Position (Wo? + Dat.) – nepravidelná",
                    rightItems = listOf(
                        "stehen – hat gestanden (stát)",
                        "liegen – hat gelegen (ležet)",
                        "hängen – hat gehangen (viset)",
                        "sitzen – hat gesessen (sedět)",
                        "Výjimka: stecken – hat gesteckt (vězet, pravidelně)"
                    ),
                    footerNote = "Pozor na sloveso „hängen“: má stejný infinitiv pro oba významy, ale v Perfektu rozlišuje hat gehängt (pověsil) vs. hat gehangen (visel)!"
                ),
                GrammarSection.ExampleListSection(
                    title = "Příklady v Perfektu",
                    examples = listOf(
                        GrammarExample("Ich habe die Lampe auf den Schrank gestellt.", "Postavil jsem lampu na skříň. (Wohin? + Akk.)", "pohyb"),
                        GrammarExample("Die Lampe hat auf dem Schrank gestanden.", "Lampa stála na skříni. (Wo? + Dat.)", "poloha"),
                        GrammarExample("Sie hat das Bild an die Wand gehängt.", "Pověsila obraz na stěnu.", "hat gehängt"),
                        GrammarExample("Das Bild hat an der Wand gehangen.", "Obraz visel na stěně.", "hat gehangen"),
                        GrammarExample("Der Schlüssel hat in der Tasche gesteckt.", "Klíč vězel v tašce. (výjimka!)", "hat gesteckt")
                    )
                )
            )
        ),

        // ============================================================
        // LEKCE 2 (Strana 1 z přiložených materiálů)
        // ============================================================
        GrammarTopic(
            id = "g_pronomen",
            lessonId = 2,
            order = 5,
            title = "Personalpronomen (Nom., Akk., Dat.)",
            czechSubtitle = "Osobní zájmena v 1., 4. a 3. pádě",
            refCode = "G: 3.1",
            summaryCz = "Kompletní tabulka osobních zájmen. Pozor především na rozdíly mezi mich/mir, dich/dir, ihn/ihm, sie/ihr a sie/ihnen.",
            sections = listOf(
                GrammarSection.TableSection(
                    title = "Tabulka osobních zájmen",
                    headers = listOf("Nom.", "Akk.", "Dat."),
                    rows = listOf(
                        listOf("ich (já)", "mich", "mir"),
                        listOf("du (ty)", "dich", "dir"),
                        listOf("er (on)", "ihn", "ihm"),
                        listOf("sie (ona)", "sie", "ihr"),
                        listOf("es (ono)", "es", "ihm"),
                        listOf("wir (my)", "uns", "uns"),
                        listOf("ihr (vy)", "euch", "euch"),
                        listOf("sie (oni)", "sie", "ihnen"),
                        listOf("Sie (Vy)", "Sie", "Ihnen")
                    ),
                    footerNote = "Vykání (Sie / Ihnen) se vždy píše s velkým počátečním písmenem."
                ),
                GrammarSection.ExampleListSection(
                    title = "Příklady použití",
                    examples = listOf(
                        GrammarExample("Ich lade dich herzlich ein.", "Srdečně tě zvu. (einladen + Akk.)", "Akkusativ"),
                        GrammarExample("Die Idee gefällt mir.", "Ten nápad se mi líbí. (gefallen + Dat.)", "Dativ"),
                        GrammarExample("Ich möchte Ihnen herzlich gratulieren.", "Chtěl bych Vám srdečně pogratulovat.", "Dativ (Sie)"),
                        GrammarExample("Wir haben ihnen geholfen.", "Pomohli jsme jim.", "Dativ (sie Pl.)")
                    )
                )
            )
        ),
        GrammarTopic(
            id = "g_nomen_dativ",
            lessonId = 2,
            order = 6,
            title = "Nomen im Dativ",
            czechSubtitle = "Podstatná jména ve 3. pádě (člen určitý, neurčitý, záporný, přivlastňovací)",
            refCode = "G: 2.1",
            summaryCz = "V Dativu se mění členy na dem (M/N), der (F) a den (Plural) + podstatné jméno v množném čísle dostává koncovku -n.",
            sections = listOf(
                GrammarSection.TableSection(
                    title = "Členy ve 3. pádě (Dativ)",
                    headers = listOf("Typ členu", "Maskulinum (M)", "Neutrum (N)", "Femininum (F)", "Plural (M, N, F)"),
                    rows = listOf(
                        listOf("bestimmter Artikel", "mit dem Chef", "mit dem Team", "mit der Kollegin", "mit den Mitarbeitern"),
                        listOf("unbestimmter / Negativ-", "mit einem / keinem Chef", "mit einem / keinem Team", "mit einer / keiner Kollegin", "mit Ø / keinen Kollegen"),
                        listOf("Possessivartikel", "mit meinem Chef", "mit meinem Team", "mit meiner Kollegin", "mit meinen Freunden")
                    ),
                    footerNote = "V množném čísle Dativu přidáváme -n na konec podstatného jména (Freunden, Mitarbeitern), pokud už nekončí na -n nebo -s (Autos, Kollegen)."
                ),
                GrammarSection.RuleCard(
                    title = "Rychlá pomůcka",
                    bodyCz = "Koncovky pro Dativ jsou pro všechny typy členů stejné: M = -m (dem/einem/meinem), N = -m, F = -r (der/einer/meiner), Plural = -n (den/keinen/meinen + -n u podstatného jména)."
                )
            )
        ),
        GrammarTopic(
            id = "g_akk_dat_satz",
            lessonId = 2,
            order = 7,
            title = "Akkusativ und Dativ im Satz",
            czechSubtitle = "Pořadí 3. a 4. pádu ve větě (slovosled)",
            refCode = "G: 2.2",
            summaryCz = "Když jsou ve větě dva předměty (komu? = Dativ a co? = Akkusativ), jejich pořadí se řídí třemi pevnými pravidly podle toho, zda jde o podstatné jméno nebo zájmeno.",
            sections = listOf(
                GrammarSection.TableSection(
                    title = "3 pravidla slovosledu",
                    headers = listOf("Kombinace", "Pravidlo pořadí", "Příklad"),
                    rows = listOf(
                        listOf("Nomen + Nomen", "zuerst Dativ, dann Akkusativ", "Der Fahrer gibt dem Kunden die Rechnung."),
                        listOf("Pronomen + Pronomen", "zuerst Akkusativ, dann Dativ", "Der Fahrer gibt sie ihm."),
                        listOf("Pronomen + Nomen", "zuerst Pronomen, dann Nomen", "Der Fahrer gibt sie dem Kunden.\nDer Fahrer gibt ihm die Rechnung.")
                    )
                ),
                GrammarSection.RuleCard(
                    title = "Jak si to snadno zapamatovat",
                    bodyCz = "1) Zájmeno má vždy přednost před podstatným jménem.\n2) Pokud jsou oba tvary podstatná jména → Dativ před Akkusativem (osoba před věcí).\n3) Pokud jsou oba tvary osobní zájmena → Akkusativ před Dativem (gibt sie ihm)."
                )
            )
        ),
        GrammarTopic(
            id = "g_verben_dativ",
            lessonId = 2,
            order = 8,
            title = "Verben mit Dativ",
            czechSubtitle = "Slovesa pojící se s 3. pádem (Dativergänzung)",
            refCode = "G: 2.2",
            summaryCz = "Těchto 7 důležitých sloves z lekce vyžaduje předmět ve 3. pádě (Wem? – komu/čemu?), kterým je nejčastěji osoba.",
            sections = listOf(
                GrammarSection.TableSection(
                    title = "Přehled sloves s Dativem",
                    headers = listOf("Sloveso", "Příkladová věta (Nominativ + sloveso + Dativ)", "Překlad"),
                    rows = listOf(
                        listOf("danken", "Manuela dankt ihren Kollegen.", "Manuela děkuje svým kolegům."),
                        listOf("gefallen", "Die Party gefällt den Gästen.", "Párty se hostům líbí."),
                        listOf("gehören", "Die Bierbänke gehören der Firma Lorenz.", "Pivní lavice patří firmě Lorenz."),
                        listOf("gratulieren", "Ihre Kollegen haben ihr gratuliert.", "Její kolegové jí pogratulovali."),
                        listOf("helfen", "Frank möchte seiner Frau helfen.", "Frank chce pomoci své ženě."),
                        listOf("passen", "Das Sommerkleid passt Manuela.", "Letní šaty Manuele padnou / hodí se."),
                        listOf("schmecken", "Der Kartoffelsalat schmeckt den Gästen.", "Bramborový salát hostům chutná.")
                    ),
                    footerNote = "Pozor na pořadí jako u češtiny: Uns gehört der Garten. → Der Garten gehört uns."
                )
            )
        )
    )

    val topicById: Map<String, GrammarTopic> = topics.associateBy { it.id }

    val questions: List<GrammarQuestion> = listOf(
        // ============================================================
        // 1. g_adjektiv (11 questions)
        // ============================================================
        GrammarQuestion(
            id = "gq_adj_1",
            topicId = "g_adjektiv",
            prompt = "Wir haben eine Wohnung mit ___ Balkon.",
            czechHint = "Máme byt se slunným balkonem. (der Balkon, Dativ)",
            options = listOf("sonnigem", "sonnigen", "sonniger", "sonniges"),
            correctIndex = 0,
            explanationCz = "Po „mit“ je Dativ. „der Balkon“ je mužský rod → mit dem → koncovka -em (sonnigem)."
        ),
        GrammarQuestion(
            id = "gq_adj_2",
            topicId = "g_adjektiv",
            prompt = "In ___ Zimmer fühle ich mich wohl.",
            czechHint = "Ve světlém pokoji se cítím dobře. (das Zimmer, Dativ)",
            options = listOf("hellem", "hellen", "helles", "heller"),
            correctIndex = 0,
            explanationCz = "„das Zimmer“ je střední rod, na otázku Wo? je Dativ → in dem → koncovka -em (hellem)."
        ),
        GrammarQuestion(
            id = "gq_adj_3",
            topicId = "g_adjektiv",
            prompt = "Die Wohnung hat ___ Küche.",
            czechHint = "Byt má novou kuchyň. (die Küche, Akkusativ)",
            options = listOf("neue", "neuer", "neuen", "neues"),
            correctIndex = 0,
            explanationCz = "„die Küche“ (ženský rod) má ve 4. pádě člen „die“ → koncovka -e (neue Küche)."
        ),
        GrammarQuestion(
            id = "gq_adj_4",
            topicId = "g_adjektiv",
            prompt = "Das Haus hat ___ Fenster.",
            czechHint = "Dům má stará okna. (die Fenster – Plural, Akkusativ)",
            options = listOf("alte", "alten", "alter", "altem"),
            correctIndex = 0,
            explanationCz = "V množném čísle bez členu má Akkusativ koncovku podle „die“ → -e (alte Fenster)."
        ),
        GrammarQuestion(
            id = "gq_adj_5",
            topicId = "g_adjektiv",
            prompt = "Wir suchen einen Raum mit ___ Möbeln.",
            czechHint = "Hledáme místnost s moderním nábytkem. (die Möbel – Plural, Dativ)",
            options = listOf("modernen", "moderne", "modernem", "moderner"),
            correctIndex = 0,
            explanationCz = "V Dativu množného čísla má určitý člen tvar „den“ → koncovka -en (mit modernen Möbeln)."
        ),
        GrammarQuestion(
            id = "gq_adj_6",
            topicId = "g_adjektiv",
            prompt = "___ Wohnzimmer ist sehr wichtig für uns.",
            czechHint = "Velký obývací pokoj je pro nás velmi důležitý. (das Wohnzimmer, Nominativ)",
            options = listOf("Großes", "Großer", "Große", "Großen"),
            correctIndex = 0,
            explanationCz = "„das Wohnzimmer“ je střední rod v 1. pádě (das → -es): Großes Wohnzimmer."
        ),
        GrammarQuestion(
            id = "gq_adj_7",
            topicId = "g_adjektiv",
            prompt = "Ich wünsche mir ___ Flur mit Garderobe.",
            czechHint = "Přeji si světlou chodbu s věšákem. (der Flur, Akkusativ)",
            options = listOf("hellen", "heller", "hellem", "helles"),
            correctIndex = 0,
            explanationCz = "„der Flur“ je mužský rod; po „wünschen“ je Akkusativ (den → -en): hellen Flur."
        ),
        GrammarQuestion(
            id = "gq_adj_8",
            topicId = "g_adjektiv",
            prompt = "Die Wohnung liegt in einer ruhigen Gegend mit ___ Lage.",
            czechHint = "Byt leží v klidné čtvrti s centrální polohou. (die Lage, Dativ)",
            options = listOf("zentraler", "zentrale", "zentralem", "zentralen"),
            correctIndex = 0,
            explanationCz = "„die Lage“ (ženský rod) po „mit“ v Dativu → mit der → koncovka -er (mit zentraler Lage)."
        ),
        GrammarQuestion(
            id = "gq_adj_9",
            topicId = "g_adjektiv",
            prompt = "___ Balkon wäre perfekt!",
            czechHint = "Slunný balkon by byl perfektní! (der Balkon, Nominativ)",
            options = listOf("Sonniger", "Sonnigen", "Sonnigem", "Sonniges"),
            correctIndex = 0,
            explanationCz = "„der Balkon“ je mužský rod v 1. pádě bez členu (der → -er): Sonniger Balkon."
        ),
        GrammarQuestion(
            id = "gq_adj_10",
            topicId = "g_adjektiv",
            prompt = "In einer Wohnung mit ___ Heizung ist es warm.",
            czechHint = "V bytě s ústředním topením je teplo. (die Heizung, Dativ)",
            options = listOf("zentraler", "zentrale", "zentralen", "zentralem"),
            correctIndex = 0,
            explanationCz = "„die Heizung“ je ženský rod; po „mit“ v Dativu (der → -er): mit zentraler Heizung."
        ),
        GrammarQuestion(
            id = "gq_adj_11",
            topicId = "g_adjektiv",
            prompt = "Für die Party brauchen wir ___ Brot und guten Käse.",
            czechHint = "Na párty potřebujeme čerstvý chléb a dobrý sýr. (das Brot, Akkusativ)",
            options = listOf("frisches", "frischer", "frischem", "frische"),
            correctIndex = 0,
            explanationCz = "„das Brot“ je střední rod ve 4. pádě (das → -es): frisches Brot."
        ),

        // ============================================================
        // 2. g_wechsel_bedeutung (10 questions)
        // ============================================================
        GrammarQuestion(
            id = "gq_wb_1",
            topicId = "g_wechsel_bedeutung",
            prompt = "Das Bild hängt ___ der Wand.",
            czechHint = "Obraz visí na stěně (svislá plocha).",
            options = listOf("an", "auf", "über", "in"),
            correctIndex = 0,
            explanationCz = "Na svislou plochu (stěna, okno, tabule) se v němčině vždy používá předložka „an“."
        ),
        GrammarQuestion(
            id = "gq_wb_2",
            topicId = "g_wechsel_bedeutung",
            prompt = "Die Lampe steht ___ dem Esstisch.",
            czechHint = "Lampa stojí na jídelním stole (vodorovná plocha).",
            options = listOf("auf", "an", "über", "unter"),
            correctIndex = 0,
            explanationCz = "Na vodorovnou plochu s dotykem (stůl, podlaha) patří „auf“."
        ),
        GrammarQuestion(
            id = "gq_wb_3",
            topicId = "g_wechsel_bedeutung",
            prompt = "Die Hängelampe hängt ___ dem Esstisch.",
            czechHint = "Závěsná lampa visí nad jídelním stolem (bez dotyku).",
            options = listOf("über", "auf", "an", "unter"),
            correctIndex = 0,
            explanationCz = "Nad něčím bez dotyku vyjadřuje předložka „über“."
        ),
        GrammarQuestion(
            id = "gq_wb_4",
            topicId = "g_wechsel_bedeutung",
            prompt = "Der Couchtisch steht ___ dem Sofa und dem Sessel.",
            czechHint = "Konferenční stolek stojí mezi pohovkou a křeslem.",
            options = listOf("zwischen", "neben", "hinter", "vor"),
            correctIndex = 0,
            explanationCz = "Poloha mezi dvěma objekty je „zwischen“."
        ),
        GrammarQuestion(
            id = "gq_wb_5",
            topicId = "g_wechsel_bedeutung",
            prompt = "Die Schuhe stehen ___ dem Bett.",
            czechHint = "Boty stojí pod postelí.",
            options = listOf("unter", "über", "hinter", "auf"),
            correctIndex = 0,
            explanationCz = "„Pod“ znamená „unter“."
        ),
        GrammarQuestion(
            id = "gq_wb_6",
            topicId = "g_wechsel_bedeutung",
            prompt = "Der Teppich liegt ___ dem Sofa.",
            czechHint = "Koberec leží před pohovkou.",
            options = listOf("vor", "hinter", "in", "an"),
            correctIndex = 0,
            explanationCz = "„Před“ znamená „vor“."
        ),
        GrammarQuestion(
            id = "gq_wb_7",
            topicId = "g_wechsel_bedeutung",
            prompt = "Die Grünpflanze steht ___ der Ecke.",
            czechHint = "Pokojová rostlina stojí v rohu.",
            options = listOf("in", "auf", "an", "neben"),
            correctIndex = 0,
            explanationCz = "Ustálená vazba „v rohu“ je „in der Ecke“."
        ),
        GrammarQuestion(
            id = "gq_wb_8",
            topicId = "g_wechsel_bedeutung",
            prompt = "Der Stuhl steht ___ dem Schrank.",
            czechHint = "Židle stojí vedle skříně.",
            options = listOf("neben", "zwischen", "unter", "über"),
            correctIndex = 0,
            explanationCz = "„Vedle“ znamená „neben“."
        ),
        GrammarQuestion(
            id = "gq_wb_9",
            topicId = "g_wechsel_bedeutung",
            prompt = "Das Regal steht ___ der Tür.",
            czechHint = "Regál stojí za dveřmi.",
            options = listOf("hinter", "vor", "in", "auf"),
            correctIndex = 0,
            explanationCz = "„Za“ znamená „hinter“."
        ),
        GrammarQuestion(
            id = "gq_wb_10",
            topicId = "g_wechsel_bedeutung",
            prompt = "Die Blumen stehen ___ der Fensterbank.",
            czechHint = "Květiny stojí na okenním parapetu.",
            options = listOf("auf", "an", "in", "unter"),
            correctIndex = 0,
            explanationCz = "Parapet (die Fensterbank) je vodorovná plocha → „auf der Fensterbank“."
        ),

        // ============================================================
        // 3. g_wechsel_kasus (11 questions)
        // ============================================================
        GrammarQuestion(
            id = "gq_wk_1",
            topicId = "g_wechsel_kasus",
            prompt = "Ich stelle die Gläser auf ___ Tisch.",
            czechHint = "Postavím sklenice na stůl. (Wohin? – der Tisch)",
            options = listOf("den", "dem", "der", "des"),
            correctIndex = 0,
            explanationCz = "Sloveso „stellen“ znamená pohyb (Wohin?) → Akkusativ → der Tisch se mění na „den Tisch“."
        ),
        GrammarQuestion(
            id = "gq_wk_2",
            topicId = "g_wechsel_kasus",
            prompt = "Die Gläser stehen auf ___ Tisch.",
            czechHint = "Sklenice stojí na stole. (Wo? – der Tisch)",
            options = listOf("dem", "den", "der", "das"),
            correctIndex = 0,
            explanationCz = "Sloveso „stehen“ vyjadřuje klidovou pozici (Wo?) → Dativ → „auf dem Tisch“."
        ),
        GrammarQuestion(
            id = "gq_wk_3",
            topicId = "g_wechsel_kasus",
            prompt = "Christian steckt das Handy ___ Hosentasche.",
            czechHint = "Christian strká mobil do kapsy. (Wohin? – die Hosentasche)",
            options = listOf("in die", "in der", "im", "ins"),
            correctIndex = 0,
            explanationCz = "Wohin steckt Christian das Handy? Pohyb → Akkusativ ženského rodu → „in die Hosentasche“."
        ),
        GrammarQuestion(
            id = "gq_wk_4",
            topicId = "g_wechsel_kasus",
            prompt = "Das Handy steckt ___ Hosentasche.",
            czechHint = "Mobil vězí v kapse. (Wo? – die Hosentasche)",
            options = listOf("in der", "in die", "im", "ins"),
            correctIndex = 0,
            explanationCz = "Wo steckt das Handy? Pozice → Dativ ženského rodu → „in der Hosentasche“."
        ),
        GrammarQuestion(
            id = "gq_wk_5",
            topicId = "g_wechsel_kasus",
            prompt = "Wir hängen das Bild ___ Wand.",
            czechHint = "Pověsíme obraz na zeď. (Wohin? – die Wand)",
            options = listOf("an die", "an der", "auf die", "auf der"),
            correctIndex = 0,
            explanationCz = "Zeď je svislá plocha (an) + pohyb Wohin? (Akkusativ) → „an die Wand“."
        ),
        GrammarQuestion(
            id = "gq_wk_6",
            topicId = "g_wechsel_kasus",
            prompt = "Ich lege den Teppich ___ Bett.",
            czechHint = "Položím koberec před postel. (Wohin? – das Bett)",
            options = listOf("vor das", "vor dem", "vor der", "vor den"),
            correctIndex = 0,
            explanationCz = "Pohyb (legen → Wohin?) + střední rod „das Bett“ → Akkusativ „vor das (vors) Bett“."
        ),
        GrammarQuestion(
            id = "gq_wk_7",
            topicId = "g_wechsel_kasus",
            prompt = "Der Teppich liegt ___ Bett.",
            czechHint = "Koberec leží před postelí. (Wo? – das Bett)",
            options = listOf("vor dem", "vor das", "vor den", "vor der"),
            correctIndex = 0,
            explanationCz = "Pozice (liegen → Wo?) + střední rod „das Bett“ → Dativ „vor dem (vorm) Bett“."
        ),
        GrammarQuestion(
            id = "gq_wk_8",
            topicId = "g_wechsel_kasus",
            prompt = "Wir gehen heute Abend ___ Kino.",
            czechHint = "Dnes večer jdeme do kina. (in + das → stažený tvar)",
            options = listOf("ins", "im", "ans", "am"),
            correctIndex = 0,
            explanationCz = "Wohin? (pohyb do kina) = in + das → „ins Kino“."
        ),
        GrammarQuestion(
            id = "gq_wk_9",
            topicId = "g_wechsel_kasus",
            prompt = "Der Sessel steht ___ Wohnzimmer.",
            czechHint = "Křeslo stojí v obývacím pokoji. (in + dem → stažený tvar)",
            options = listOf("im", "ins", "am", "ans"),
            correctIndex = 0,
            explanationCz = "Wo? (pozice v pokoji) = in + dem → „im Wohnzimmer“."
        ),
        GrammarQuestion(
            id = "gq_wk_10",
            topicId = "g_wechsel_kasus",
            prompt = "Sie stellt die Pflanze zwischen ___ Stühle.",
            czechHint = "Postaví rostlinu mezi židle. (Wohin? – die Stühle, Plural)",
            options = listOf("die", "den", "dem", "der"),
            correctIndex = 0,
            explanationCz = "Pohyb (stellen → Wohin?) v množném čísle = Akkusativ → „zwischen die Stühle“."
        ),
        GrammarQuestion(
            id = "gq_wk_11",
            topicId = "g_wechsel_kasus",
            prompt = "Die Pflanze steht zwischen ___ Stühlen.",
            czechHint = "Rostlina stojí mezi židlemi. (Wo? – Plural)",
            options = listOf("den", "die", "dem", "der"),
            correctIndex = 0,
            explanationCz = "Pozice (stehen → Wo?) v množném čísle = Dativ → „zwischen den Stühlen“."
        ),

        // ============================================================
        // 4. g_perfekt_pos (10 questions)
        // ============================================================
        GrammarQuestion(
            id = "gq_pp_1",
            topicId = "g_perfekt_pos",
            prompt = "Ich habe die Lampe auf den Tisch ___.",
            czechHint = "Postavil jsem lampu na stůl. (stellen)",
            options = listOf("gestellt", "gestanden", "gelegt", "gesteckt"),
            correctIndex = 0,
            explanationCz = "„stellen“ je sloveso pohybu (Wohin?) a je pravidelné → hat gestellt."
        ),
        GrammarQuestion(
            id = "gq_pp_2",
            topicId = "g_perfekt_pos",
            prompt = "Die Lampe hat lange auf dem Tisch ___.",
            czechHint = "Lampa dlouho stála na stole. (stehen)",
            options = listOf("gestanden", "gestellt", "gelegen", "gesessen"),
            correctIndex = 0,
            explanationCz = "„stehen“ je sloveso klidové polohy (Wo?) a je nepravidelné → hat gestanden."
        ),
        GrammarQuestion(
            id = "gq_pp_3",
            topicId = "g_perfekt_pos",
            prompt = "Sie hat das Buch in das Regal ___.",
            czechHint = "Položila knihu do regálu. (legen)",
            options = listOf("gelegt", "gelegen", "gestellt", "gehangen"),
            correctIndex = 0,
            explanationCz = "„legen“ (položit, pohyb) tvoří Perfektum pravidelně → hat gelegt."
        ),
        GrammarQuestion(
            id = "gq_pp_4",
            topicId = "g_perfekt_pos",
            prompt = "Das Buch hat auf dem Sofa ___.",
            czechHint = "Kniha ležela na pohovce. (liegen)",
            options = listOf("gelegen", "gelegt", "gestanden", "gesessen"),
            correctIndex = 0,
            explanationCz = "„liegen“ (ležet, poloha) tvoří Perfektum nepravidelně → hat gelegen."
        ),
        GrammarQuestion(
            id = "gq_pp_5",
            topicId = "g_perfekt_pos",
            prompt = "Wir haben das Bild an die Wand ___.",
            czechHint = "Pověsili jsme obraz na stěnu. (hängen – pohyb)",
            options = listOf("gehängt", "gehangen", "gestellt", "gesetzt"),
            correctIndex = 0,
            explanationCz = "Pokud „hängen“ vyjadřuje pohyb (pověsit, an die Wand), je pravidelné → hat gehängt."
        ),
        GrammarQuestion(
            id = "gq_pp_6",
            topicId = "g_perfekt_pos",
            prompt = "Das Bild hat früher über dem Bett ___.",
            czechHint = "Obraz dříve visel nad postelí. (hängen – poloha)",
            options = listOf("gehangen", "gehängt", "gelegen", "gestanden"),
            correctIndex = 0,
            explanationCz = "Pokud „hängen“ vyjadřuje polohu (viset, über dem Bett), je nepravidelné → hat gehangen."
        ),
        GrammarQuestion(
            id = "gq_pp_7",
            topicId = "g_perfekt_pos",
            prompt = "Er hat das Kind auf den Stuhl ___.",
            czechHint = "Posadil dítě na židli. (setzen)",
            options = listOf("gesetzt", "gesessen", "gestellt", "gelegt"),
            correctIndex = 0,
            explanationCz = "„setzen“ (posadit, pohyb) je pravidelné → hat gesetzt."
        ),
        GrammarQuestion(
            id = "gq_pp_8",
            topicId = "g_perfekt_pos",
            prompt = "Die Gäste haben den ganzen Abend im Garten ___.",
            czechHint = "Hosté seděli celý večer na zahradě. (sitzen)",
            options = listOf("gesessen", "gesetzt", "gestanden", "gelegen"),
            correctIndex = 0,
            explanationCz = "„sitzen“ (sedět, poloha) je nepravidelné → hat gesessen."
        ),
        GrammarQuestion(
            id = "gq_pp_9",
            topicId = "g_perfekt_pos",
            prompt = "Der Schlüssel hat die ganze Zeit in meiner Tasche ___.",
            czechHint = "Klíč vězel celou dobu v mé tašce. (stecken – výjimka!)",
            options = listOf("gesteckt", "gestocken", "gestanden", "gelegen"),
            correctIndex = 0,
            explanationCz = "Pozor na výjimku: „stecken“ má i ve významu polohy (vězet) pravidelné Perfektum → hat gesteckt!"
        ),
        GrammarQuestion(
            id = "gq_pp_10",
            topicId = "g_perfekt_pos",
            prompt = "Wo hat der Kleiderschrank vor dem Umräumen ___?",
            czechHint = "Kde stála šatní skříň před přestavěním?",
            options = listOf("gestanden", "gestellt", "gehangen", "gesessen"),
            correctIndex = 0,
            explanationCz = "Otázka „Wo?“ se pojí se slovesem polohy „stehen“ → hat gestanden."
        ),

        // ============================================================
        // 5. g_pronomen (11 questions)
        // ============================================================
        GrammarQuestion(
            id = "gq_pr_1",
            topicId = "g_pronomen",
            prompt = "Ich danke ___ herzlich für das Geschenk.",
            czechHint = "Srdečně ti děkuji za dárek. (du → Dativ)",
            options = listOf("dir", "dich", "du", "ihr"),
            correctIndex = 0,
            explanationCz = "Sloveso „danken“ se pojí s Dativem; 3. pád od „du“ je „dir“."
        ),
        GrammarQuestion(
            id = "gq_pr_2",
            topicId = "g_pronomen",
            prompt = "Wir laden ___ zur Abschiedsfeier ein.",
            czechHint = "Zveme ho na rozlučkovou oslavu. (er → Akkusativ)",
            options = listOf("ihn", "ihm", "er", "ihr"),
            correctIndex = 0,
            explanationCz = "Sloveso „einladen“ vyžaduje Akkusativ (koho?); 4. pád od „er“ je „ihn“."
        ),
        GrammarQuestion(
            id = "gq_pr_3",
            topicId = "g_pronomen",
            prompt = "Das neue Sofa gefällt ___ sehr gut.",
            czechHint = "Nová pohovka se jí velmi líbí. (sie – ona → Dativ)",
            options = listOf("ihr", "sie", "ihm", "ihnen"),
            correctIndex = 0,
            explanationCz = "„gefallen“ + Dativ; 3. pád od „sie“ (ona) je „ihr“."
        ),
        GrammarQuestion(
            id = "gq_pr_4",
            topicId = "g_pronomen",
            prompt = "Ich möchte ___ herzlich zur Beförderung gratulieren.",
            czechHint = "Chtěl bych Vám srdečně pogratulovat k povýšení. (Sie – vykání → Dativ)",
            options = listOf("Ihnen", "Sie", "ihnen", "euch"),
            correctIndex = 0,
            explanationCz = "„gratulieren“ + Dativ; 3. pád od vykání „Sie“ je „Ihnen“ (s velkým I)."
        ),
        GrammarQuestion(
            id = "gq_pr_5",
            topicId = "g_pronomen",
            prompt = "Könnt ihr ___ beim Aufbau helfen?",
            czechHint = "Můžete nám pomoci se stavbou? (wir → Dativ)",
            options = listOf("uns", "wir", "euch", "ihnen"),
            correctIndex = 0,
            explanationCz = "„helfen“ + Dativ; 3. pád od „wir“ je „uns“."
        ),
        GrammarQuestion(
            id = "gq_pr_6",
            topicId = "g_pronomen",
            prompt = "Die Kollegen sind neu. Wir helfen ___ gern.",
            czechHint = "Kolegové jsou noví. Rádi jim pomůžeme. (sie – oni → Dativ)",
            options = listOf("ihnen", "sie", "ihr", "Ihnen"),
            correctIndex = 0,
            explanationCz = "3. pád od „sie“ (oni, množné číslo) je „ihnen“ (s malým i)."
        ),
        GrammarQuestion(
            id = "gq_pr_7",
            topicId = "g_pronomen",
            prompt = "Der Kuchen schmeckt ___ wunderbar!",
            czechHint = "Ten koláč mi báječně chutná! (ich → Dativ)",
            options = listOf("mir", "mich", "ich", "dir"),
            correctIndex = 0,
            explanationCz = "„schmecken“ + Dativ; 3. pád od „ich“ je „mir“."
        ),
        GrammarQuestion(
            id = "gq_pr_8",
            topicId = "g_pronomen",
            prompt = "Wann besuchen wir ___ in der neuen Wohnung?",
            czechHint = "Kdy vás navštívíme v novém bytě? (ihr → Akkusativ)",
            options = listOf("euch", "ihr", "uns", "ihnen"),
            correctIndex = 0,
            explanationCz = "„besuchen“ + Akkusativ; 4. pád od „ihr“ (vy) je „euch“."
        ),
        GrammarQuestion(
            id = "gq_pr_9",
            topicId = "g_pronomen",
            prompt = "Frank sucht sein Buch. Hast du ___ gesehen?",
            czechHint = "Frank hledá svou knihu (das Buch). Viděl jsi ji? (es → Akkusativ)",
            options = listOf("es", "ihm", "ihn", "sie"),
            correctIndex = 0,
            explanationCz = "„das Buch“ je středního rodu → zájmeno „es“ má ve 4. pádě stejný tvar „es“."
        ),
        GrammarQuestion(
            id = "gq_pr_10",
            topicId = "g_pronomen",
            prompt = "Der Chef fragt nach ___. (du)",
            czechHint = "Šéf se ptá po tobě. (fragen nach + Dativ)",
            options = listOf("dir", "dich", "du", "dein"),
            correctIndex = 0,
            explanationCz = "Vazba „fragen nach“ vyžaduje Dativ → 3. pád od „du“ je „dir“."
        ),
        GrammarQuestion(
            id = "gq_pr_11",
            topicId = "g_pronomen",
            prompt = "Darf ich ___ meinen Kollegen vorstellen?",
            czechHint = "Smím ti představit svého kolegu? (du → Dativ)",
            options = listOf("dir", "dich", "ihm", "ihn"),
            correctIndex = 0,
            explanationCz = "Představit někomu (komu? → Dativ) někoho (Akkusativ): Darf ich dir (Dat.) meinen Kollegen (Akk.) vorstellen?"
        ),

        // ============================================================
        // 6. g_nomen_dativ (10 questions)
        // ============================================================
        GrammarQuestion(
            id = "gq_nd_1",
            topicId = "g_nomen_dativ",
            prompt = "Ich spreche mit ___ Vermieter.",
            czechHint = "Mluvím s pronajímatelem. (der Vermieter, určitý člen)",
            options = listOf("dem", "den", "der", "des"),
            correctIndex = 0,
            explanationCz = "Po předložce „mit“ následuje vždy Dativ. Mužský rod (der Vermieter) → „mit dem Vermieter“."
        ),
        GrammarQuestion(
            id = "gq_nd_2",
            topicId = "g_nomen_dativ",
            prompt = "Wir feiern mit ___ Kollegin.",
            czechHint = "Slavíme s kolegyní. (die Kollegin, určitý člen)",
            options = listOf("der", "die", "dem", "den"),
            correctIndex = 0,
            explanationCz = "Ženský rod (die Kollegin) má v Dativu tvar „der“ → „mit der Kollegin“."
        ),
        GrammarQuestion(
            id = "gq_nd_3",
            topicId = "g_nomen_dativ",
            prompt = "Sie arbeitet gut mit ___ Team zusammen.",
            czechHint = "Dobře spolupracuje s jedním týmem. (das Team, neurčitý člen)",
            options = listOf("einem", "einen", "einer", "eins"),
            correctIndex = 0,
            explanationCz = "Střední rod (das Team) má v Dativu neurčitý člen „einem“ → „mit einem Team“."
        ),
        GrammarQuestion(
            id = "gq_nd_4",
            topicId = "g_nomen_dativ",
            prompt = "Ich habe das Fest mit ___ Freunden geplant.",
            czechHint = "Naplánoval jsem oslavu se svými přáteli. (Plural)",
            options = listOf("meinen", "meinem", "meiner", "meine"),
            correctIndex = 0,
            explanationCz = "V Dativu množného čísla má přivlastňovací zájmeno koncovku -en (meinen) a podstatné jméno dostane -n (Freunden)."
        ),
        GrammarQuestion(
            id = "gq_nd_5",
            topicId = "g_nomen_dativ",
            prompt = "Er wohnt bei ___ Frau in einem Einfamilienhaus.",
            czechHint = "Bydlí se svou ženou v rodinném domě. (die Frau)",
            options = listOf("seiner", "seinem", "seinen", "seine"),
            correctIndex = 0,
            explanationCz = "Ženský rod (die Frau) v Dativu → „bei seiner Frau“."
        ),
        GrammarQuestion(
            id = "gq_nd_6",
            topicId = "g_nomen_dativ",
            prompt = "Der Chef dankt ___ Mitarbeitern für die Überstunden.",
            czechHint = "Šéf děkuje zaměstnancům za přesčasy. (Plural, určitý člen)",
            options = listOf("den", "die", "dem", "der"),
            correctIndex = 0,
            explanationCz = "„danken“ + Dativ; množné číslo v Dativu má člen „den“ a koncovku -n → „den Mitarbeitern“."
        ),
        GrammarQuestion(
            id = "gq_nd_7",
            topicId = "g_nomen_dativ",
            prompt = "Ich spreche mit ___ Makler, ich suche allein.",
            czechHint = "Nemluvím s žádným makléřem, hledám sám. (der Makler, zápor)",
            options = listOf("keinem", "keinen", "keiner", "keine"),
            correctIndex = 0,
            explanationCz = "Mužský rod (der Makler) v Dativu se záporným členem → „mit keinem Makler“."
        ),
        GrammarQuestion(
            id = "gq_nd_8",
            topicId = "g_nomen_dativ",
            prompt = "Wir gratulieren ___ Nachbarin zum Geburtstag.",
            czechHint = "Blahopřejeme naší sousedce k narozeninám. (die Nachbarin)",
            options = listOf("unserer", "unserem", "unseren", "unsere"),
            correctIndex = 0,
            explanationCz = "„gratulieren“ + Dativ; ženský rod → „unserer Nachbarin“."
        ),
        GrammarQuestion(
            id = "gq_nd_9",
            topicId = "g_nomen_dativ",
            prompt = "Der Partyservice liefert mit ___ eigenen Bus.",
            czechHint = "Catering dodává s vlastním autobusem. (der Bus, neurčitý člen)",
            options = listOf("einem", "einen", "einer", "ein"),
            correctIndex = 0,
            explanationCz = "Po „mit“ v Dativu mužského rodu → „einem“."
        ),
        GrammarQuestion(
            id = "gq_nd_10",
            topicId = "g_nomen_dativ",
            prompt = "Mit ___ Kollegen gehe ich heute ins Café.",
            czechHint = "S žádnými kolegy dnes nejdu do kavárny. (Plural, zápor)",
            options = listOf("keinen", "keinem", "keiner", "keine"),
            correctIndex = 0,
            explanationCz = "Množné číslo v Dativu se záporným členem má tvar „keinen“ → „mit keinen Kollegen“."
        ),

        // ============================================================
        // 7. g_akk_dat_satz (10 questions)
        // ============================================================
        GrammarQuestion(
            id = "gq_ads_1",
            topicId = "g_akk_dat_satz",
            prompt = "Vyber správný slovosled (Nomen + Nomen):",
            czechHint = "Řidič dává zákazníkovi fakturu.",
            options = listOf(
                "Der Fahrer gibt dem Kunden die Rechnung.",
                "Der Fahrer gibt die Rechnung dem Kunden.",
                "Der Fahrer gibt den Kunden der Rechnung.",
                "Dem Kunden gibt die Rechnung der Fahrer."
            ),
            correctIndex = 0,
            explanationCz = "Jsou-li oba předměty podstatná jména (Nomen + Nomen), stojí nejdříve Dativ (dem Kunden) a potom Akkusativ (die Rechnung)."
        ),
        GrammarQuestion(
            id = "gq_ads_2",
            topicId = "g_akk_dat_satz",
            prompt = "Vyber správný slovosled (Pronomen + Pronomen):",
            czechHint = "Řidič ji (fakturu) dává jemu (zákazníkovi).",
            options = listOf(
                "Der Fahrer gibt sie ihm.",
                "Der Fahrer gibt ihm sie.",
                "Der Fahrer gibt sie ihn.",
                "Der Fahrer gibt es ihm."
            ),
            correctIndex = 0,
            explanationCz = "Jsou-li oba předměty osobní zájmena (Pronomen + Pronomen), stojí nejdříve Akkusativ (sie) a potom Dativ (ihm)."
        ),
        GrammarQuestion(
            id = "gq_ads_3",
            topicId = "g_akk_dat_satz",
            prompt = "Vyber správný slovosled (Pronomen + Nomen):",
            czechHint = "Řidič ji (fakturu) dává zákazníkovi.",
            options = listOf(
                "Der Fahrer gibt sie dem Kunden.",
                "Der Fahrer gibt dem Kunden sie.",
                "Der Fahrer gibt ihr dem Kunden.",
                "Der Fahrer gibt den Kunden sie."
            ),
            correctIndex = 0,
            explanationCz = "V kombinaci zájmeno + podstatné jméno stojí vždy nejdříve zájmeno (sie) a potom podstatné jméno (dem Kunden)."
        ),
        GrammarQuestion(
            id = "gq_ads_4",
            topicId = "g_akk_dat_satz",
            prompt = "Vyber správný slovosled (Pronomen + Nomen):",
            czechHint = "Řidič mu dává fakturu.",
            options = listOf(
                "Der Fahrer gibt ihm die Rechnung.",
                "Der Fahrer gibt die Rechnung ihm.",
                "Der Fahrer gibt ihn die Rechnung.",
                "Der Fahrer gibt sie die Rechnung."
            ),
            correctIndex = 0,
            explanationCz = "Zájmeno (ihm – jemu, Dativ) má přednost před podstatným jménem (die Rechnung, Akkusativ)."
        ),
        GrammarQuestion(
            id = "gq_ads_5",
            topicId = "g_akk_dat_satz",
            prompt = "Doplň větu: Wir schenken ___ Blumenstrauß.",
            czechHint = "Darujeme kolegyni kytici. (die Kollegin + der Blumenstrauß)",
            options = listOf(
                "der Kollegin einen",
                "einen der Kollegin",
                "die Kollegin einem",
                "der Kollegin einem"
            ),
            correctIndex = 0,
            explanationCz = "Nomen + Nomen → nejdříve Dativ (der Kollegin), potom Akkusativ (einen Blumenstrauß)."
        ),
        GrammarQuestion(
            id = "gq_ads_6",
            topicId = "g_akk_dat_satz",
            prompt = "Nahraď obě podstatná jména zájmeny: Wir schenken der Kollegin das Buch.",
            czechHint = "Darujeme jí ho (knihu – das Buch).",
            options = listOf(
                "Wir schenken es ihr.",
                "Wir schenken ihr es.",
                "Wir schenken sie ihr.",
                "Wir schenken es sie."
            ),
            correctIndex = 0,
            explanationCz = "Pronomen + Pronomen → nejdříve Akkusativ (es = das Buch), potom Dativ (ihr = der Kollegin)."
        ),
        GrammarQuestion(
            id = "gq_ads_7",
            topicId = "g_akk_dat_satz",
            prompt = "Vyber správnou větu:",
            czechHint = "Přinesu ti dárek. (du + das Geschenk)",
            options = listOf(
                "Ich bringe dir das Geschenk.",
                "Ich bringe das Geschenk dir.",
                "Ich bringe dich das Geschenk.",
                "Ich bringe dem Geschenk dir."
            ),
            correctIndex = 0,
            explanationCz = "Zájmeno (dir) stojí před podstatným jménem (das Geschenk)."
        ),
        GrammarQuestion(
            id = "gq_ads_8",
            topicId = "g_akk_dat_satz",
            prompt = "Vyber správnou větu:",
            czechHint = "Vysvětlí jim ten půdorys. (der Grundriss + sie Pl.)",
            options = listOf(
                "Er erklärt ihnen den Grundriss.",
                "Er erklärt den Grundriss ihnen.",
                "Er erklärt sie den Grundriss.",
                "Er erklärt ihnen dem Grundriss."
            ),
            correctIndex = 0,
            explanationCz = "Zájmeno v Dativu (ihnen) stojí před podstatným jménem v Akkusativu (den Grundriss)."
        ),
        GrammarQuestion(
            id = "gq_ads_9",
            topicId = "g_akk_dat_satz",
            prompt = "Nahraď „den Gutschein“ zájmenem: Ich gebe meinem Freund den Gutschein.",
            czechHint = "Dávám ho (poukaz) svému kamarádovi.",
            options = listOf(
                "Ich gebe ihn meinem Freund.",
                "Ich gebe meinem Freund ihn.",
                "Ich gebe ihm meinem Freund.",
                "Ich gebe es meinem Freund."
            ),
            correctIndex = 0,
            explanationCz = "„den Gutschein“ → zájmeno „ihn“ (Akk.) stojí před podstatným jménem „meinem Freund“ (Dat.)."
        ),
        GrammarQuestion(
            id = "gq_ads_10",
            topicId = "g_akk_dat_satz",
            prompt = "Vyber správnou větu:",
            czechHint = "Pronajímatel pošle nájemníkům smlouvu. (Nomen + Nomen)",
            options = listOf(
                "Der Vermieter schickt den Mietern den Vertrag.",
                "Der Vermieter schickt den Vertrag den Mietern.",
                "Der Vermieter schickt die Mieter dem Vertrag.",
                "Der Vermieter schickt dem Vertrag den Mietern."
            ),
            correctIndex = 0,
            explanationCz = "U dvou podstatných jmen jde Dativ (den Mietern) před Akkusativ (den Vertrag)."
        ),

        // ============================================================
        // 8. g_verben_dativ (11 questions)
        // ============================================================
        GrammarQuestion(
            id = "gq_vd_1",
            topicId = "g_verben_dativ",
            prompt = "Die Bierbänke ___ der Firma Lorenz.",
            czechHint = "Pivní lavice patří firmě Lorenz.",
            options = listOf("gehören", "gefallen", "schmecken", "danken"),
            correctIndex = 0,
            explanationCz = "„gehören“ znamená patřit (někomu – Dativ)."
        ),
        GrammarQuestion(
            id = "gq_vd_2",
            topicId = "g_verben_dativ",
            prompt = "Der Kartoffelsalat ___ den Gästen.",
            czechHint = "Bramborový salát hostům chutná.",
            options = listOf("schmeckt", "passt", "gehört", "hilft"),
            correctIndex = 0,
            explanationCz = "U jídla a pití používáme „schmecken + Dativ“ (chutnat někomu)."
        ),
        GrammarQuestion(
            id = "gq_vd_3",
            topicId = "g_verben_dativ",
            prompt = "Die Party ___ den Gästen sehr gut.",
            czechHint = "Párty se hostům velmi líbí.",
            options = listOf("gefällt", "schmeckt", "dankt", "gratuliert"),
            correctIndex = 0,
            explanationCz = "„gefallen + Dativ“ = líbit se (3. os. j. č. od gefallen má přehlásku: gefällt)."
        ),
        GrammarQuestion(
            id = "gq_vd_4",
            topicId = "g_verben_dativ",
            prompt = "Frank möchte ___ helfen.",
            czechHint = "Frank chce pomoci své ženě. (die Frau)",
            options = listOf("seiner Frau", "seine Frau", "seinem Frau", "seinen Frau"),
            correctIndex = 0,
            explanationCz = "„helfen“ se pojí s Dativem → ženský rod „die Frau“ → „seiner Frau“."
        ),
        GrammarQuestion(
            id = "gq_vd_5",
            topicId = "g_verben_dativ",
            prompt = "Das Sommerkleid ___ Manuela.",
            czechHint = "Letní šaty Manuele padnou / hodí se.",
            options = listOf("passt", "schmeckt", "dankt", "gehört"),
            correctIndex = 0,
            explanationCz = "U oblečení nebo termínu používáme „passen + Dativ“ (padnout, hodit se)."
        ),
        GrammarQuestion(
            id = "gq_vd_6",
            topicId = "g_verben_dativ",
            prompt = "Manuela ___ ihren Kollegen.",
            czechHint = "Manuela děkuje svým kolegům.",
            options = listOf("dankt", "gratuliert", "hilft", "gefällt"),
            correctIndex = 0,
            explanationCz = "„danken + Dativ“ = děkovat někomu."
        ),
        GrammarQuestion(
            id = "gq_vd_7",
            topicId = "g_verben_dativ",
            prompt = "Ihre Kollegen haben ___ gratuliert.",
            czechHint = "Její kolegové jí pogratulovali. (sie – ona)",
            options = listOf("ihr", "sie", "ihnen", "ihm"),
            correctIndex = 0,
            explanationCz = "„gratulieren“ vyžaduje Dativ → 3. pád od „sie“ (ona) je „ihr“."
        ),
        GrammarQuestion(
            id = "gq_vd_8",
            topicId = "g_verben_dativ",
            prompt = "Der Garten gehört ___.",
            czechHint = "Ta zahrada patří nám. (wir)",
            options = listOf("uns", "wir", "euch", "ihnen"),
            correctIndex = 0,
            explanationCz = "„gehören“ + Dativ; 3. pád od „wir“ je „uns“."
        ),
        GrammarQuestion(
            id = "gq_vd_9",
            topicId = "g_verben_dativ",
            prompt = "Které z těchto sloves se NEPOJÍ s Dativem?",
            czechHint = "Najdi sloveso, které chce 4. pád (Akkusativ).",
            options = listOf("einladen", "danken", "helfen", "gehören"),
            correctIndex = 0,
            explanationCz = "„einladen“ (pozvat koho?) se pojí s Akkusativem (Ich lade dich ein). Ostatní tři chtějí Dativ."
        ),
        GrammarQuestion(
            id = "gq_vd_10",
            topicId = "g_verben_dativ",
            prompt = "Die Idee ___ mir nicht.",
            czechHint = "Ten nápad se mi nelíbí.",
            options = listOf("gefällt", "gefallt", "schmeckt", "passt"),
            correctIndex = 0,
            explanationCz = "Správný tvar 3. os. j. č. od „gefallen“ je „gefällt“ (s přehláskou ä)."
        ),
        GrammarQuestion(
            id = "gq_vd_11",
            topicId = "g_verben_dativ",
            prompt = "Passt ___ der Termin am Freitag?",
            czechHint = "Hodí se Vám ten páteční termín? (Sie – vykání)",
            options = listOf("Ihnen", "Sie", "euch", "dir"),
            correctIndex = 0,
            explanationCz = "„passen“ vyžaduje Dativ → vykání ve 3. pádě je „Ihnen“."
        )
    )

    val questionsByTopic: Map<String, List<GrammarQuestion>> = questions.groupBy { it.topicId }
}
