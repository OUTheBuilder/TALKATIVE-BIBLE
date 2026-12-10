package com.outhebuilder.talkativebible

import java.util.Calendar

enum class MysterySet {
    JOYFUL,
    LUMINOUS,
    SORROWFUL,
    GLORIOUS
}

data class RosaryMystery(
    val number: Int,
    val title: String,
    val meditation: String
)

data class DailyRosaryPlan(
    val dayName: String,
    val mysterySet: MysterySet,
    val setTitle: String,
    val mysteries: List<RosaryMystery>,
    val fullScript: String,
    val summaryText: String
)

object DailyRosaryProvider {

    fun mysterySetForDay(dayOfWeek: Int): MysterySet = when (dayOfWeek) {
        Calendar.MONDAY, Calendar.SATURDAY -> MysterySet.JOYFUL
        Calendar.THURSDAY -> MysterySet.LUMINOUS
        Calendar.TUESDAY, Calendar.FRIDAY -> MysterySet.SORROWFUL
        else -> MysterySet.GLORIOUS // Sunday and Wednesday
    }

    fun getTodayRosary(
        language: String,
        calendar: Calendar = Calendar.getInstance()
    ): DailyRosaryPlan {
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val mysterySet = mysterySetForDay(dayOfWeek)
        val dayName = dayLabel(dayOfWeek, language)
        val setTitle = mysterySetTitle(mysterySet, language)
        val mysteries = mysteriesForSet(mysterySet, language)
        val fullScript = buildFullScript(dayName, setTitle, mysteries, language)
        val summaryText = buildSummaryText(dayName, setTitle, mysteries, language)

        return DailyRosaryPlan(
            dayName = dayName,
            mysterySet = mysterySet,
            setTitle = setTitle,
            mysteries = mysteries,
            fullScript = fullScript,
            summaryText = summaryText
        )
    }

    private fun dayLabel(dayOfWeek: Int, language: String): String = when (language) {
        "Tagalog" -> when (dayOfWeek) {
            Calendar.SUNDAY -> "Linggo"
            Calendar.MONDAY -> "Lunes"
            Calendar.TUESDAY -> "Martes"
            Calendar.WEDNESDAY -> "Miyerkules"
            Calendar.THURSDAY -> "Huwebes"
            Calendar.FRIDAY -> "Biyernes"
            else -> "Sabado"
        }
        "Cebuano" -> when (dayOfWeek) {
            Calendar.SUNDAY -> "Domingo"
            Calendar.MONDAY -> "Lunes"
            Calendar.TUESDAY -> "Martes"
            Calendar.WEDNESDAY -> "Miyerkules"
            Calendar.THURSDAY -> "Huwebes"
            Calendar.FRIDAY -> "Biyernes"
            else -> "Sabado"
        }
        "Latin" -> when (dayOfWeek) {
            Calendar.SUNDAY -> "Dies Dominica"
            Calendar.MONDAY -> "Feria Secunda"
            Calendar.TUESDAY -> "Feria Tertia"
            Calendar.WEDNESDAY -> "Feria Quarta"
            Calendar.THURSDAY -> "Feria Quinta"
            Calendar.FRIDAY -> "Feria Sexta"
            else -> "Sabbatum"
        }
        else -> when (dayOfWeek) {
            Calendar.SUNDAY -> "Sunday"
            Calendar.MONDAY -> "Monday"
            Calendar.TUESDAY -> "Tuesday"
            Calendar.WEDNESDAY -> "Wednesday"
            Calendar.THURSDAY -> "Thursday"
            Calendar.FRIDAY -> "Friday"
            else -> "Saturday"
        }
    }

    private fun mysterySetTitle(set: MysterySet, language: String): String = when (language) {
        "Tagalog" -> when (set) {
            MysterySet.JOYFUL -> "Mga Misteryo ng Tuwa"
            MysterySet.LUMINOUS -> "Mga Misteryo ng Liwanag"
            MysterySet.SORROWFUL -> "Mga Misteryo ng Hapis"
            MysterySet.GLORIOUS -> "Mga Misteryo ng Luwalhati"
        }
        "Cebuano" -> when (set) {
            MysterySet.JOYFUL -> "Mga Misteryo sa Kalipay"
            MysterySet.LUMINOUS -> "Mga Misteryo sa Kahayag"
            MysterySet.SORROWFUL -> "Mga Misteryo sa Kasakit"
            MysterySet.GLORIOUS -> "Mga Misteryo sa Himaya"
        }
        "Latin" -> when (set) {
            MysterySet.JOYFUL -> "Mysteria Gaudiosa"
            MysterySet.LUMINOUS -> "Mysteria Luminosa"
            MysterySet.SORROWFUL -> "Mysteria Dolorosa"
            MysterySet.GLORIOUS -> "Mysteria Gloriosa"
        }
        else -> when (set) {
            MysterySet.JOYFUL -> "The Joyful Mysteries"
            MysterySet.LUMINOUS -> "The Luminous Mysteries"
            MysterySet.SORROWFUL -> "The Sorrowful Mysteries"
            MysterySet.GLORIOUS -> "The Glorious Mysteries"
        }
    }

    private fun mysteriesForSet(set: MysterySet, language: String): List<RosaryMystery> =
        when (language) {
            "Tagalog" -> when (set) {
                MysterySet.JOYFUL -> listOf(
                    RosaryMystery(1, "Ang Pagbati ng Anghel sa Mahal na Birhen", "Ipinahayag ni Gabriel na maglilihi si Maria sa kapangyarihan ng Espiritu Santo."),
                    RosaryMystery(2, "Ang Pagdalaw ni Maria kay Santa Isabel", "Nagpuri ang Diyos sa pamamagitan ni Maria at Isabel sa pagdating ng Panginoon."),
                    RosaryMystery(3, "Ang Pagsilang ng Panginoong Hesukristo", "Isinilang si Hesus sa sabsaban sa Betlehem upang maging ilaw at kapayapaan ng mundo."),
                    RosaryMystery(4, "Ang Paghahain kay Hesus sa Templo", "Inialay nina Maria at Jose ang sanggol na Hesus sa Diyos Ama sa templo."),
                    RosaryMystery(5, "Ang Pagkatagpo kay Hesus sa Templo", "Natagpuan si Hesus na nakikinig at nagtatanong sa gitna ng mga guro sa templo.")
                )
                MysterySet.LUMINOUS -> listOf(
                    RosaryMystery(1, "Ang Pagbibinyag kay Hesus sa Ilog Jordan", "Pinagtibay ng Ama na si Hesus ang minamahal na Anak sa pagbaba ng Espiritu Santo."),
                    RosaryMystery(2, "Ang Pagpapakilala ni Hesus sa Kasalan sa Cana", "Sa pamamagitan ni Maria, ginawang alak ang tubig at pinanampalatayanan ng mga alagad si Hesus."),
                    RosaryMystery(3, "Ang Pagpapahayag ng Kaharian ng Diyos", "Tinawag tayo ni Hesus sa pagsisisi, pagbabago ng buhay, at pagtanggap sa awa ng Diyos."),
                    RosaryMystery(4, "Ang Pagbabagong-Anyo ni Hesus sa Bundok", "Nagniningning si Hesus habang hinihikayat tayong makinig at sumunod sa Kanya."),
                    RosaryMystery(5, "Ang Pagtatatag ng Banal na Eukaristiya", "Ibinigay ni Hesus ang Kanyang Sarili bilang Tinapay ng Buhay sa Huling Hapunan.")
                )
                MysterySet.SORROWFUL -> listOf(
                    RosaryMystery(1, "Ang Pananalangin ng Panginoon sa Halamanan", "Nag-alay si Hesus ng matapat na pagsunod sa Ama sa gitna ng matinding paghihirap."),
                    RosaryMystery(2, "Ang Paghampas kay Hesus na Nakagapos sa Haligi", "Tiniis ni Hesus ang sugat at sakit para sa ating kagalingan at pagtubos."),
                    RosaryMystery(3, "Ang Pagpuputong ng Koronang Tinik", "Tinanggap ni Hesus ang pangungutya at korona ng tinik bilang Hari ng Kapayapaan."),
                    RosaryMystery(4, "Ang Pagpapasan ng Krus", "Pasan ni Hesus ang mabigat na krus patungong Kalbaryo nang may pag-ibig para sa atin."),
                    RosaryMystery(5, "Ang Pagkapako at Pagkamatay sa Krus", "Ibinigay ni Hesus ang Kanyang buhay sa krus at ipinagkatiwala si Maria bilang ating Ina.")
                )
                MysterySet.GLORIOUS -> listOf(
                    RosaryMystery(1, "Ang Muling Pagkabuhay ng Panginoon", "Nagtagumpay si Hesus laban sa kasalanan at kamatayan upang bigyan tayo ng bagong buhay."),
                    RosaryMystery(2, "Ang Pag-akyat ni Hesus sa Langit", "Umakyat si Hesus sa langit at ipinangakong lagi Siyang kasama natin."),
                    RosaryMystery(3, "Ang Pagbaba ng Espiritu Santo", "Pinuspos ng Espiritu Santo ang mga apostol at ang Mahal na Birhen upang maging matapang na saksi."),
                    RosaryMystery(4, "Ang Pag-aakyat sa Langit sa Mahal na Birhen", "Tinanggap si Maria sa langit, kaluluwa at katawan, bilang tanda ng ating pag-asa."),
                    RosaryMystery(5, "Ang Pagpuputong ng Korona kay Maria", "Kinoronahan si Maria bilang Reyna ng Langit at Lupa at tagapamagitan natin.")
                )
            }
            "Cebuano" -> when (set) {
                MysterySet.JOYFUL -> listOf(
                    RosaryMystery(1, "Ang Pagpanamkon ni Maria sa Anak sa Dios", "Gipahibalo sa anghel nga manamkon si Maria pinaagi sa Espiritu Santo."),
                    RosaryMystery(2, "Ang Pagduaw ni Maria kang Santa Isabel", "Gidayeg sa duha ka babaye ang Dios sa dakong kalipay ug pagtuo."),
                    RosaryMystery(3, "Ang Pagkatawo ni Hesus sa Belen", "Natawo ang Manluluwas sa pasungan aron magdala og kalinaw ug kahayag."),
                    RosaryMystery(4, "Ang Paghalad kang Hesus didto sa Templo", "Gihalad nila ni Maria ug Jose ang batang Hesus ngadto sa Amahan."),
                    RosaryMystery(5, "Ang Pagkaplag kang Hesus sa Templo", "Nakaplagan si Hesus nga nagtudlo ug nakigsulti sa mga magtutudlo sa balaod.")
                )
                MysterySet.LUMINOUS -> listOf(
                    RosaryMystery(1, "Ang Pagbunyag kang Hesus sa Suba sa Jordan", "Gipadayag sa Amahan ang iyang pinalanggang Anak samtang mikunsad ang Espiritu."),
                    RosaryMystery(2, "Ang Kasal sa Cana", "Sa pagpangamuyo ni Maria, gihimo ni Hesus ang tubig nga bino ug gipalig-on ang pagtuo."),
                    RosaryMystery(3, "Ang Pagsangyaw sa Gingharian sa Dios", "Gidapit kita ni Hesus sa paghinulsol, pagpasaylo, ug pagsunod sa kamatuoran."),
                    RosaryMystery(4, "Ang Pagkausab sa Dagway ni Hesus", "Misidlak ang himaya ni Hesus sa bukid aron palig-onon ang atong paglaom."),
                    RosaryMystery(5, "Ang Pagtukod sa Santos nga Eyukaristiya", "Gihatag ni Hesus ang iyang kaugalingon isip kalan-on sa kinabuhi alang kanato.")
                )
                MysterySet.SORROWFUL -> listOf(
                    RosaryMystery(1, "Ang Pag-ampo ni Hesus sa Tanaman sa Getsemani", "Nag-ampo si Hesus uban ang bug-os nga pagtugyan sa kabubut-on sa Amahan."),
                    RosaryMystery(2, "Ang Paghampak kang Hesus nga Gigapos sa Haligi", "Giantos ni Hesus ang kasakit aron ayohon ang atong mga sala ug kaluyahon."),
                    RosaryMystery(3, "Ang Pagpurongpurong kang Hesus og mga Tunok", "Gidawat ni Hesus ang mga tunok ug pagbiaybiay uban ang pailob ug gugma."),
                    RosaryMystery(4, "Ang Pagpas-an ni Hesus sa Krus", "Gipas-an ni Hesus ang krus padulong sa Kalbaryo alang sa atong kaluwasan."),
                    RosaryMystery(5, "Ang Paglansang ug Pagkamatay ni Hesus sa Krus", "Gihalad ni Hesus ang iyang kinabuhi sa krus ug gihatag si Maria isip atong Inahan.")
                )
                MysterySet.GLORIOUS -> listOf(
                    RosaryMystery(1, "Ang Pagkabanhaw ni Hesus", "Nabanhaw si Hesus gikan sa mga minatay ug naghatag kanato og bag-ong kinabuhi."),
                    RosaryMystery(2, "Ang Pagkayab ni Hesus ngadto sa Langit", "Mikayab si Hesus ngadto sa tuo sa Amahan ug nag-andam og dapit alang kanato."),
                    RosaryMystery(3, "Ang Pagkunsad sa Espiritu Santo", "Mikunsad ang Espiritu Santo kang Maria ug sa mga apostol aron lig-onon sila."),
                    RosaryMystery(4, "Ang Pagpasaka kang Maria ngadto sa Langit", "Gipasaka si Maria sa langit, lawas ug kalag, isip bunga sa pagtuo."),
                    RosaryMystery(5, "Ang Pagpurongpurong kang Maria sa Langit", "Gikoronahan si Maria isip Rayna sa Langit ug Yuta ug tigpataliwala nato.")
                )
            }
            "Latin" -> when (set) {
                MysterySet.JOYFUL -> listOf(
                    RosaryMystery(1, "Annuntiatio Beatae Mariae Virginis", "Angelus Dominus nuntiavit Mariae et concepit de Spiritu Sancto."),
                    RosaryMystery(2, "Visitatio Beatae Mariae Virginis ad Elisabeth", "Maria Elisabetham salutavit et Dominum magnificavit."),
                    RosaryMystery(3, "Nativitas Domini Nostri Iesu Christi", "Filius Dei in Bethlehem natus est pro salute mundi."),
                    RosaryMystery(4, "Praesentatio Iesu in Templo", "Puer Iesus in templo Domino praesentatus est."),
                    RosaryMystery(5, "Inventio Iesu in Templo", "Iesus in templo inter magistros inventus est.")
                )
                MysterySet.LUMINOUS -> listOf(
                    RosaryMystery(1, "Baptismus apud Iordanem", "Iesus in Iordane baptizatur et vox Patris auditur."),
                    RosaryMystery(2, "Autorevelatio ad Nuptias Canenses", "Iesus aquam in vinum mutat intercedente Maria."),
                    RosaryMystery(3, "Regni Dei Proclamatio et ad Paenitentiam Invitatio", "Iesus regnum Dei praedicat et ad conversionem vocat."),
                    RosaryMystery(4, "Transfiguratio Domini", "Iesus in monte transfiguratur et gloria eius apparet."),
                    RosaryMystery(5, "Eucharistiae Institutio", "Iesus in Cena Domini Eucharistiam instituit.")
                )
                MysterySet.SORROWFUL -> listOf(
                    RosaryMystery(1, "Oratio et Agonia Iesu in Horto", "Iesus in horto Gethsemani pro nobis orat et sudat sanguine."),
                    RosaryMystery(2, "Flagellatio Domini Nostri Iesu Christi", "Iesus flagellis caeditur pro nostris iniquitatibus."),
                    RosaryMystery(3, "Coronatio Spinea", "Iesus spinis coronatur et illuditur."),
                    RosaryMystery(4, "Baiulatio Crucis", "Iesus crucem portat usque ad Calvariam."),
                    RosaryMystery(5, "Crucifixio et Mors Domini Nostri Iesu Christi", "Iesus in cruce moritur pro nostra redemptione.")
                )
                MysterySet.GLORIOUS -> listOf(
                    RosaryMystery(1, "Resurrectio Domini Nostri Iesu Christi", "Christus a mortuis resurrexit in gloria."),
                    RosaryMystery(2, "Ascensio Domini in Caelum", "Iesus in caelum ascendit ad dexteram Patris."),
                    RosaryMystery(3, "Descensus Spiritus Sancti", "Spiritus Sanctus super Apostolos et Mariam descendit."),
                    RosaryMystery(4, "Assumptio Beatae Mariae Virginis in Caelum", "Beata Virgo Maria corpore et anima in caelum assumpta est."),
                    RosaryMystery(5, "Coronatio Beatae Mariae Virginis", "Maria Regina caeli et terrae coronatur.")
                )
            }
            else -> when (set) {
                MysterySet.JOYFUL -> listOf(
                    RosaryMystery(1, "The Annunciation", "The angel Gabriel announces to Mary that she will conceive the Son of God by the power of the Holy Spirit."),
                    RosaryMystery(2, "The Visitation", "Mary visits her cousin Elizabeth, and both rejoice in God's faithfulness and grace."),
                    RosaryMystery(3, "The Nativity", "Jesus is born in Bethlehem, bringing peace, humility, and light to the world."),
                    RosaryMystery(4, "The Presentation in the Temple", "Mary and Joseph present the child Jesus to the Lord in fulfillment of the law."),
                    RosaryMystery(5, "The Finding of Jesus in the Temple", "Mary and Joseph find the young Jesus teaching and listening among the elders in the temple.")
                )
                MysterySet.LUMINOUS -> listOf(
                    RosaryMystery(1, "The Baptism in the Jordan", "Jesus is baptized by John, and the Father proclaims His beloved Son as the Spirit descends."),
                    RosaryMystery(2, "The Wedding at Cana", "At Mary's intercession, Jesus turns water into wine and reveals His glory to His disciples."),
                    RosaryMystery(3, "The Proclamation of the Kingdom", "Jesus calls us to repentance, mercy, and trust in the Kingdom of God."),
                    RosaryMystery(4, "The Transfiguration", "Jesus is transfigured on the mountain, strengthening our faith and hope in His glory."),
                    RosaryMystery(5, "The Institution of the Eucharist", "At the Last Supper, Jesus gives Himself as the Bread of Life for the world.")
                )
                MysterySet.SORROWFUL -> listOf(
                    RosaryMystery(1, "The Agony in the Garden", "Jesus prays in Gethsemane, surrendering completely to the Father's will."),
                    RosaryMystery(2, "The Scourging at the Pillar", "Jesus endures physical suffering for our healing and redemption."),
                    RosaryMystery(3, "The Crowning with Thorns", "Jesus accepts mockery and a crown of thorns with patience and love."),
                    RosaryMystery(4, "The Carrying of the Cross", "Jesus carries His cross along the road to Calvary for our salvation."),
                    RosaryMystery(5, "The Crucifixion and Death", "Jesus dies on the cross out of love for us and gives us Mary as our Mother.")
                )
                MysterySet.GLORIOUS -> listOf(
                    RosaryMystery(1, "The Resurrection", "Jesus rises from the dead, conquering sin and death and opening the way to eternal life."),
                    RosaryMystery(2, "The Ascension", "Jesus ascends into heaven to the right hand of the Father and remains with us always."),
                    RosaryMystery(3, "The Descent of the Holy Spirit", "The Holy Spirit descends upon Mary and the apostles at Pentecost with courage and wisdom."),
                    RosaryMystery(4, "The Assumption of Mary", "Mary is taken body and soul into heavenly glory as a sign of hope for all believers."),
                    RosaryMystery(5, "The Coronation of Mary", "Mary is crowned Queen of Heaven and Earth and intercedes for us before her Son.")
                )
            }
        }

    private fun buildSummaryText(
        dayName: String,
        setTitle: String,
        mysteries: List<RosaryMystery>,
        language: String
    ): String {
        val header = when (language) {
            "Tagalog" -> "Pang-araw-araw na Santo Rosaryo ($dayName) — $setTitle"
            "Cebuano" -> "Adlaw-adlaw nga Santos nga Rosaryo ($dayName) — $setTitle"
            "Latin" -> "Rosarium Quotidianum ($dayName) — $setTitle"
            else -> "Daily Rosary ($dayName) — $setTitle"
        }
        val lines = mysteries.joinToString("\n") { "${it.number}. ${it.title}: ${it.meditation}" }
        return "$header\n\n$lines"
    }

    private fun buildFullScript(
        dayName: String,
        setTitle: String,
        mysteries: List<RosaryMystery>,
        language: String
    ): String = when (language) {
        "Tagalog" -> {
            val sb = StringBuilder()
            sb.append("Santo Rosaryo para sa $dayName. $setTitle. ")
            sb.append("Sa ngalan ng Ama, at ng Anak, at ng Espiritu Santo. Amen. ")
            sb.append("Sumasampalataya ako sa Diyos Amang makapangyarihan sa lahat... ")
            sb.append("Ama namin, sumasalangit Ka... Tatlong Aba Ginoong Maria para sa pagdaragdag ng pananampalataya, pag-asa, at pag-ibig, at Luwalhati sa Ama. ")
            mysteries.forEach { m ->
                sb.append("Ika-${m.number} na misteryo: ${m.title}. ${m.meditation} ")
                sb.append("Ama namin. Sampung Aba Ginoong Maria. Luwalhati sa Ama. O Hesus ko, patawarin Mo ang aming mga sala... ")
            }
            sb.append("Aba Po Santa Mariang Reyna... Amen.")
            sb.toString()
        }
        "Cebuano" -> {
            val sb = StringBuilder()
            sb.append("Santos nga Rosaryo alang sa $dayName. $setTitle. ")
            sb.append("Sa ngalan sa Amahan, ug sa Anak, ug sa Espiritu Santo. Amen. ")
            sb.append("Nagatoo ako sa Dios nga Amahan... ")
            sb.append("Amahan namo nga anaa sa mga langit... Tulo ka Maghimaya ka Maria alang sa pagtuo, paglaom, ug gugma, ug Himaya sa Amahan. ")
            mysteries.forEach { m ->
                sb.append("Ika-${m.number} nga misteryo: ${m.title}. ${m.meditation} ")
                sb.append("Amahan namo. Napulo ka Maghimaya ka Maria. Himaya sa Amahan. O Hesus ko, pasayloa kami sa among mga sala... ")
            }
            sb.append("Maghimaya ka Rayna... Amen.")
            sb.toString()
        }
        "Latin" -> {
            val sb = StringBuilder()
            sb.append("Rosarium Sanctum pro $dayName. $setTitle. ")
            sb.append("In nomine Patris, et Filii, et Spiritus Sancti. Amen. ")
            sb.append("Credo in Deum Patrem omnipotentem... ")
            sb.append("Pater noster, qui es in caelis... Tres Ave Maria pro fide, spe, et caritate, et Gloria Patri. ")
            mysteries.forEach { m ->
                sb.append("Mysterium ${m.number}: ${m.title}. ${m.meditation} ")
                sb.append("Pater noster. Decem Ave Maria. Gloria Patri. O mi Iesu, dimitte nobis debita nostra... ")
            }
            sb.append("Salve Regina... Amen.")
            sb.toString()
        }
        else -> {
            val sb = StringBuilder()
            sb.append("Daily Rosary for $dayName. $setTitle. ")
            sb.append("In the name of the Father, and of the Son, and of the Holy Spirit. Amen. ")
            sb.append("I believe in God, the Father Almighty, Creator of heaven and earth... ")
            sb.append("Our Father, who art in heaven... Three Hail Marys for an increase in faith, hope, and charity, followed by Glory Be. ")
            mysteries.forEach { m ->
                sb.append("Mystery ${m.number}: ${m.title}. ${m.meditation} ")
                sb.append("Our Father. Ten Hail Marys. Glory Be to the Father. O my Jesus, forgive us our sins... ")
            }
            sb.append("Hail, Holy Queen, Mother of mercy... Amen.")
            sb.toString()
        }
    }
}
