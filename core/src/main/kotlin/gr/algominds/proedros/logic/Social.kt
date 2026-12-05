package gr.algominds.proedros.logic

/** Αναρτήσεις στα social media μετά τον αγώνα. */
object Social {
    fun posts(c: Career, us: Int, them: Int, scorers: List<String>): List<Post> {
        val r = c.rnd
        val o = c.opp()
        val win = us > them; val draw = us == them
        val s = c.setup
        fun pick(vararg x: String) = x[r.nextInt(x.size)]
        fun likes(base: Int) = base + r.nextInt(base / 2 + 1)
        val list = mutableListOf<Post>()
        val fan = listOf("@panthiras_kampou", "@kyanerythros_4ever", "@giagia_tou_volidaki", "@traktér_tis_kerkidas", "@ano_psarokostena_ultras").random(r)
        list += Post(fan, when {
            scorers.contains("Φ. Σαπάκης") -> "ΣΑΠΑΚΗΣ!!! Έκλαψα. Ο παππούς μου σηκώθηκε από την πολυθρόνα μετά από 3 χρόνια"
            win -> Texts.fanWin[r.nextInt(Texts.fanWin.size)].replace("{scorer}", scorers.firstOrNull() ?: "Βολιδάκης")
            draw -> Texts.fanDraw[r.nextInt(Texts.fanDraw.size)]
            else -> Texts.fanLoss[r.nextInt(Texts.fanLoss.size)]
        }, likes(800))
        list += Post("@${if (o.foreign) "euro_fan" else "rival_" + o.short.take(4).lowercase()}", when {
            win && s.refBought -> "Ο διαιτητής φορούσε κυανέρυθρο εσώρουχο. Το είδαμε όλοι."
            win -> pick("Ήττα από ομάδα που προπονείται σε χωράφι. Δεν έχω λόγια.", "Ας χαρούν. Του χρόνου θα είναι στη Γ' Εθνική.")
            draw -> "Ούτε στο χωριό τους δεν μπορούν να κερδίσουν"
            else -> pick("Πουθεναϊκός: όνομα και πράμα", "Είδα καλύτερο ποδόσφαιρο σε πανηγύρι.")
        }, likes(400))
        list += Post("@athlitikos_reporter", when {
            c.heat >= 60 -> "Πληροφορίες μου λένε ότι η εισαγγελία έχει στα χέρια της «ενδιαφέρον υλικό» για ομάδα του κάμπου. Περισσότερα σύντομα."
            s.leak -> "Αποκλειστικό: τηλεφωνήματα πριν από τον αγώνα που «δεν εξηγούνται». Θα επανέλθω."
            r.nextFloat() < 0.5f -> Texts.reporter[r.nextInt(Texts.reporter.size)]
            win -> "Ο Πουθεναϊκός κερδίζει και ο πρόεδρος μοιράζει κεράσματα στη μικτή ζώνη. Πρωτοφανείς εικόνες."
            else -> "Θύελλα στην Άνω Ψαροκόστενα. Ακούγεται ότι ο πρόεδρος ετοιμάζει «σαρωτικές αλλαγές». Πάλι."
        }, likes(300))
        if (r.nextFloat() < 0.6f) list += Post("@${c.squad.random(r).name.substringAfter(' ').lowercase()}_official", when {
            win -> "Μεγάλη νίκη! Ευχαριστώ τον Θεό, την οικογένειά μου και τον πρόεδρο που πλήρωσε τα πριμ"
            else -> "Θα σηκωθούμε! Πάντα μαζί! (Ο μισθός του μήνα πότε μπαίνει;)"
        }, likes(200))
        return list
    }
}
