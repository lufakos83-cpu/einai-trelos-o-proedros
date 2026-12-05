package gr.algominds.proedros.logic

class Achievement(val id: String, val title: String, val desc: String)

/** Επιτεύγματα που μένουν από καριέρα σε καριέρα. */
object Achievements {
    val all = listOf(
        Achievement("first_fix", "Πρώτο κόλπο", "Στήσε τον πρώτο σου αγώνα."),
        Achievement("bribes10", "Φάκελοι παντού", "Δώσε 10 φακέλους σε διαιτητές ή χειριστές VAR."),
        Achievement("sapakis", "Ο θρύλος του Σαπάκη", "Ο Σαπάκης σκοράρει. Ναι, ο Σαπάκης."),
        Achievement("beat_big", "Ο Δαβίδ", "Νίκησε μια από τις μεγάλες ομάδες."),
        Achievement("thrash", "Σφαγή στον κάμπο", "Κέρδισε με διαφορά 5 γκολ ή περισσότερα."),
        Achievement("euro_win", "Ευρωπαϊκή βραδιά", "Πάρε νίκη σε ευρωπαϊκό αγώνα."),
        Achievement("cup", "Κυπελλούχος", "Σήκωσε το κύπελλο."),
        Achievement("title", "Πρωταθλητής", "Πάρε το πρωτάθλημα."),
        Achievement("euro_trophy", "Η Ευρώπη υποκλίνεται", "Κατάκτησε ευρωπαϊκό τρόπαιο."),
        Achievement("stadium", "Πουθενά Αρίνα VIP", "Αναβάθμισε το γήπεδο στο τέρμα."),
        Achievement("shark", "Καφές με τον Τοκογλύφο", "Δανείσου από τον Τοκογλύφο."),
        Achievement("acquitted", "Αθώος!", "Βγες αθώος από το δικαστήριο."),
        Achievement("abandoned", "Εισβολή", "Άσε τους οπαδούς να διακόψουν αγώνα."),
        Achievement("rich", "Κροίσος του κάμπου", "Φτάσε τα 10.000.000 € στο ταμείο."),
        Achievement("alliance", "Όλοι εναντίον μου", "Προκάλεσε τη μεγάλη συμμαχία."),
        Achievement("veteran", "Βετεράνος", "Φτάσε στην 6η σεζόν."),
        Achievement("restructure", "Αναδιάρθρωση", "Γλίτωσε τον υποβιβασμό στα χαρτιά."),
        Achievement("tsar", "Τσάρος του ποδοσφαίρου", "Εκλέξου πρόεδρος της ομοσπονδίας."),
    )

    /** Επιστρέφει όσα ξεκλειδώθηκαν τώρα, με βάση την κατάσταση και τα γεγονότα της καριέρας. */
    fun check(c: Career, unlocked: Set<String>, gameOver: GameOver? = null): List<Achievement> {
        val got = mutableSetOf<String>()
        if (c.totalFixes >= 1) got += "first_fix"
        if (c.totalBribes >= 10) got += "bribes10"
        if (c.cups >= 1) got += "cup"
        if (c.titles >= 1) got += "title"
        if (c.stadium >= 4) got += "stadium"
        if (c.sharkLeft > 0) got += "shark"
        if (c.money >= 10_000_000) got += "rich"
        if (c.alliance) got += "alliance"
        if (c.season >= 6) got += "veteran"
        if (c.relegations >= 1) got += "restructure"
        if (gameOver?.good == true || c.fedPresident) got += "tsar"
        for (e in c.events) if (all.any { it.id == e }) got += e
        c.events.clear()
        return all.filter { it.id in got && it.id !in unlocked }
    }
}
