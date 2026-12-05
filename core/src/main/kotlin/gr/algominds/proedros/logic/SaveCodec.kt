package gr.algominds.proedros.logic

/** Αποθήκευση σε κείμενο "κλειδί=τιμή". Αποθηκεύουμε στην αρχή κάθε εβδομάδας. */
object SaveCodec {
    const val VERSION = 4

    fun encode(c: Career): String {
        val sb = StringBuilder()
        fun put(k: String, v: Any) { sb.append(k).append('=').append(v.toString().replace("\n", " ")).append('\n') }
        put("v", VERSION)
        put("pack", "${Teams.real},${Teams.N}")
        put("name", c.name); put("prof", c.profession.name); put("temp", c.temperament.name); put("diff", c.difficulty.name); put("portrait", c.portrait)
        put("money", c.money); put("fans", c.fans); put("heat", c.heat); put("morale", c.morale)
        put("coach", c.coach); put("coachName", c.coachName)
        put("fanPay", c.fanPayCount); put("neg", c.negMonths); put("season", c.season)
        put("week", c.weekIdx); put("wts", c.weeksThisSeason); put("seed", c.seasonSeed)
        put("special", c.specialUsedThisSeason); put("pros", c.prosecutions)
        put("fixes", c.totalFixes); put("bribes", c.totalBribes); put("sold", c.totalSold)
        put("titles", c.titles); put("europe", c.europe); put("cups", c.cups); put("bestEuro", c.bestEuro)
        put("stadium", c.stadium); put("fac", c.fac.joinToString(",")); put("sponsor", c.sponsor.name); put("prep", c.prepBonus); put("preseason", c.preseasonPending)
        put("closed", c.closedDoors); put("ppn", c.pointsPenaltyNext); put("releg", c.relegations); put("red", c.redStreak)
        put("rel", c.relations.joinToString(",")); put("alliance", c.alliance); put("candidate", c.candidate); put("fedpres", c.fedPresident); put("coef", c.coefficient)
        put("shark", "${c.sharkLeft},${c.sharkWeekly},${c.sharkMissed}"); put("bank", "${c.bankLeft},${c.bankWeekly}")
        put("friend", "${c.friendUsed},${c.friendFavorAt}")
        put("cup", "${c.cupAlive},${c.cupNext},${c.cupWonThisSeason}")
        put("legs", "${c.cupLeg},${c.euroLeg}," + listOf(c.cupTie, c.euroTie).joinToString(",") { "${it.opp},${it.firstHome},${it.us},${it.them}" })
        put("sched", 2)
        put("euro", "${c.euroComp.name},${c.euroQual},${c.euroAlive},${c.euroNext},${c.euroPts},${c.euroRank},${c.euroSeasonPts},${c.nextEuro.name},${c.nextEuroQual}")
        c.pendingCourt?.let { put("court", "${it.evidence}|${it.prosecution}|${it.charge}") }
        put("squad", c.squad.joinToString(";") { "${it.name}|${it.pos.name}|${it.rating}|${it.age}|${it.injured}|${it.banned}|${it.goals}|${it.contract}|${it.wageMul}|${it.agentDone}|${it.loanFrom}" })
        if (Teams.real) {
            put("rosters", c.rosters.joinToString("#") { r -> r.joinToString(";") { "${it.name}|${it.pos.name}|${it.rating}|${it.age}|${it.injured}" } })
            put("taken", c.takenForeign.joinToString(";"))
            put("scorers", c.scorerTable.entries.joinToString(";") { "${it.key}|${it.value.first}|${it.value.second}" })
        }
        put("teams", c.teams.joinToString(";") { "${it.strength},${it.pts},${it.w},${it.d},${it.l},${it.gf},${it.ga},${it.form},${it.group}" })
        put("hist", c.history.joinToString(";") { "${it.season}|${it.position}|${it.cup}|${it.euro}|${it.money}" })
        put("mh", c.moneyHist.joinToString(","))
        put("coachx", "${c.coachTrait},${c.coachMood}")
        put("media", "${c.media}")
        put("press", c.pressAsked.joinToString(","))
        put("eut", c.euroTable.joinToString(";") { "${it.id},${it.strength},${it.pts},${it.w},${it.d},${it.l},${it.gf},${it.ga},${it.form}" })
        put("eup", c.euroPlayed.joinToString(","))
        put("eopp", "${c.setup.oppId},${if (c.setup.home) 1 else 0},${c.setup.referee}")
        put("wk", "${c.weekIdx},${c.movesLeft},${c.offerTaken || c.pendingOffer == null}")
        put("setup", encodeSetup(c.setup))
        c.x.encode { k, v -> put(k, v) }
        put("staff", c.staff.encode())
        put("daily", c.daily.encode())
        put("hype", c.hyped.entries.joinToString(";") { "${it.key}|${it.value}" })
        return sb.toString()
    }

    fun decode(text: String, c: Career): Boolean {
        return try {
            val m = text.lines().filter { it.contains('=') }.associate { it.substringBefore('=') to it.substringAfter('=') }
            if ((m["v"] ?: "0").toInt() != VERSION) return false
            if (m["pack"] != "${Teams.real},${Teams.N}") return false
            fun i(k: String) = m.getValue(k).toInt()
            fun b(k: String) = m.getValue(k).toBoolean()
            c.name = m.getValue("name")
            c.profession = Profession.valueOf(m.getValue("prof"))
            c.temperament = Temperament.valueOf(m.getValue("temp"))
            c.difficulty = m["diff"]?.let { runCatching { Difficulty.valueOf(it) }.getOrNull() } ?: Difficulty.NORMAL
            c.portrait = i("portrait")
            c.money = i("money"); c.fans = i("fans"); c.heat = i("heat"); c.morale = i("morale")
            c.coach = i("coach"); c.coachName = m.getValue("coachName")
            c.fanPayCount = i("fanPay"); c.negMonths = i("neg"); c.season = i("season")
            c.weekIdx = i("week")
            if (m["sched"] == null) { val old = c.scheduleV1().getOrNull(c.weekIdx); if (old != null) c.weekIdx = c.schedule().indexOfFirst { it.kind == old.kind && it.leagueRound == old.leagueRound && it.stage == old.stage }.coerceAtLeast(0) }
            c.weeksThisSeason = i("wts"); c.seasonSeed = i("seed")
            c.specialUsedThisSeason = b("special"); c.prosecutions = i("pros")
            c.totalFixes = i("fixes"); c.totalBribes = i("bribes"); c.totalSold = i("sold")
            c.titles = i("titles"); c.europe = i("europe"); c.cups = i("cups"); c.bestEuro = m.getValue("bestEuro")
            c.stadium = i("stadium"); m["fac"]?.split(",")?.mapNotNull { it.toIntOrNull() }?.forEachIndexed { k, v -> if (k < Facility.N) c.fac[k] = v }; c.sponsor = Sponsor.valueOf(m.getValue("sponsor")); c.prepBonus = i("prep"); c.preseasonPending = b("preseason")
            c.closedDoors = i("closed"); c.pointsPenaltyNext = i("ppn"); c.relegations = i("releg"); c.redStreak = i("red")
            m.getValue("rel").split(',').forEachIndexed { k, v -> c.relations[k] = v.toInt() }
            c.alliance = b("alliance"); c.candidate = b("candidate"); c.fedPresident = m["fedpres"]?.toBoolean() ?: false; c.coefficient = m.getValue("coef").toFloat()
            m.getValue("shark").split(',').let { c.sharkLeft = it[0].toInt(); c.sharkWeekly = it[1].toInt(); c.sharkMissed = it[2].toInt() }
            m.getValue("bank").split(',').let { c.bankLeft = it[0].toInt(); c.bankWeekly = it[1].toInt() }
            m.getValue("friend").split(',').let { c.friendUsed = it[0].toBoolean(); c.friendFavorAt = it[1].toInt() }
            m.getValue("cup").split(',').let { c.cupAlive = it[0].toBoolean(); c.cupNext = it[1].toInt(); c.cupWonThisSeason = it[2].toBoolean() }
            m["legs"]?.split(',')?.let { v -> c.cupLeg = v[0].toInt(); c.euroLeg = v[1].toInt()
                for ((k, t) in listOf(c.cupTie, c.euroTie).withIndex()) if (v.size >= 6 + k * 4) { t.opp = v[2 + k * 4].toInt(); t.firstHome = v[3 + k * 4].toBoolean(); t.us = v[4 + k * 4].toInt(); t.them = v[5 + k * 4].toInt() } }
            m.getValue("euro").split(',').let {
                c.euroComp = EuroComp.valueOf(it[0]); c.euroQual = it[1].toBoolean(); c.euroAlive = it[2].toBoolean(); c.euroNext = it[3].toInt()
                c.euroPts = it[4].toInt(); c.euroRank = it[5].toInt(); c.euroSeasonPts = it[6].toInt(); c.nextEuro = EuroComp.valueOf(it[7]); c.nextEuroQual = it[8].toBoolean()
            }
            c.pendingCourt = m["court"]?.let { val p = it.split('|', limit = 3); CourtCase(p[2], p[0].toInt(), p[1].toBoolean()) }
            c.squad = m.getValue("squad").split(';').map { val p = it.split('|'); Player(p[0], Pos.valueOf(p[1]), p[2].toInt(), p[3].toInt()).also { pl ->
                pl.injured = p.getOrNull(4)?.toInt() ?: 0; pl.banned = p.getOrNull(5)?.toInt() ?: 0; pl.goals = p.getOrNull(6)?.toInt() ?: 0
                pl.contract = p.getOrNull(7)?.toIntOrNull() ?: 2; pl.wageMul = p.getOrNull(8)?.toFloatOrNull() ?: 1f; pl.agentDone = p.getOrNull(9)?.toBoolean() ?: false; pl.loanFrom = p.getOrNull(10)?.toIntOrNull() ?: -1 } }.toMutableList()
            if (Teams.real) {
                c.rosters = m.getValue("rosters").split('#').map { r -> r.split(';').filter { it.isNotEmpty() }.map { val p = it.split('|'); Player(p[0], Pos.valueOf(p[1]), p[2].toInt(), p[3].toInt()).also { pl -> pl.injured = p[4].toInt() } }.toMutableList() }.toMutableList()
                c.takenForeign.clear(); m["taken"]?.split(';')?.filter { it.isNotEmpty() }?.let { c.takenForeign.addAll(it) }
                c.scorerTable.clear(); m["scorers"]?.split(';')?.filter { it.isNotEmpty() }?.forEach { val p = it.split('|'); c.scorerTable[p[0]] = p[1].toInt() to p[2].toInt() }
            }
            m.getValue("teams").split(';').forEachIndexed { k, t ->
                val raw = t.split(',')
                val v = raw.take(7).map { it.toInt() }
                c.teams[k].strength = v[0]; c.teams[k].pts = v[1]; c.teams[k].w = v[2]; c.teams[k].d = v[3]
                c.teams[k].l = v[4]; c.teams[k].gf = v[5]; c.teams[k].ga = v[6]
                c.teams[k].form = raw.getOrElse(7) { "" }
                c.teams[k].group = raw.getOrElse(8) { "0" }.toIntOrNull() ?: 0
            }
            c.history.clear()
            m["hist"]?.takeIf { it.isNotEmpty() }?.split(';')?.forEach { val p = it.split('|'); c.history += SeasonRecord(p[0].toInt(), p[1].toInt(), p[2].toBoolean(), p[3], p[4].toInt()) }
            c.moneyHist.clear()
            m["mh"]?.takeIf { it.isNotEmpty() }?.split(',')?.forEach { c.moneyHist += it.toInt() }
            m["coachx"]?.split(',')?.let { c.coachTrait = it[0].toInt(); c.coachMood = it[1].toInt() }
            c.euroTable.clear()
            m["eut"]?.split(';')?.filter { it.isNotEmpty() }?.forEach { e -> val v = e.split(','); c.euroTable += TeamRec(v[0].toInt(), v[1].toInt()).also { t ->
                t.pts = v[2].toInt(); t.w = v[3].toInt(); t.d = v[4].toInt(); t.l = v[5].toInt(); t.gf = v[6].toInt(); t.ga = v[7].toInt(); t.form = v.getOrElse(8) { "" } } }
            c.euroPlayed.clear(); m["eup"]?.split(',')?.filter { it.isNotEmpty() }?.forEach { c.euroPlayed += it.toInt() }
            m["media"]?.toIntOrNull()?.let { c.media = it }
            c.pressAsked.clear(); m["press"]?.split(',')?.mapNotNull { it.toIntOrNull() }?.forEach { c.pressAsked.addLast(it) }
            c.hyped.clear(); m["hype"]?.split(';')?.filter { it.isNotEmpty() }?.forEach { val v = it.split('|'); c.hyped[v[0]] = v[1].toFloat() }
            c.x.decode(m)
            c.staff.decode(m["staff"])
            c.daily.decode(m["daily"])
            c.startWeek()
            // Αντίπαλος και διαιτητής της εβδομάδας είχαν ήδη κληρωθεί: τους κρατάμε ίδιους (όχι «ξαναφόρτωμα για άλλον διαιτητή»).
            m["eopp"]?.split(',')?.let { v ->
                c.restoreSetup(v.getOrNull(2)?.toInt() ?: c.setup.referee, v[0].toInt(), v[1] == "1")
                c.euroPlayed.clear(); m["eup"]?.split(',')?.filter { it.isNotEmpty() }?.forEach { c.euroPlayed += it.toInt() }
            }
            // Αποθήκευση στη μέση της εβδομάδας: κρατάμε κινήσεις και ό,τι «κανονίστηκε».
            m["wk"]?.split(',')?.let { v -> if (v[0].toInt() == c.weekIdx) {
                c.movesLeft = v[1].toInt()
                if (v.getOrNull(2) == "true") { c.pendingOffer = null; c.offerTaken = true }
                m["setup"]?.let { decodeSetup(it, c.setup) }
            } }
            if (c.transferWindow()) c.openMarket()
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun encodeSetup(s: MatchSetup): String = listOf(
        s.fixedWin, s.fixEaten, s.fixDeferred, s.sold, s.soldDraw, s.refBought, s.oppBoughtRef, s.refReported, s.varBought, s.leak,
        s.winBonus, s.travel.name, s.ticketPrice, s.hungover, s.askedFix, s.askedRef, s.askedVar, s.friendFavor, s.forcedName, s.forcedMode,
        s.askedForce, s.grass, s.hotel, s.pressWar, s.thirdParty, s.thirdRival, s.foreignRef, s.ballboys, s.crowdSignal, s.lights,
        s.plan, s.scouted, s.psy, s.blessed,
    ).joinToString("|")

    private fun decodeSetup(t: String, s: MatchSetup) {
        val v = t.split('|'); if (v.size < 30) return
        fun b(i: Int) = v[i].toBoolean()
        s.fixedWin = b(0); s.fixEaten = b(1); s.fixDeferred = v[2].toInt(); s.sold = b(3); s.soldDraw = b(4); s.refBought = b(5)
        s.oppBoughtRef = b(6); s.refReported = b(7); s.varBought = b(8); s.leak = b(9); s.winBonus = v[10].toInt()
        s.travel = Travel.valueOf(v[11]); s.ticketPrice = v[12].toInt(); s.hungover = b(13); s.askedFix = b(14); s.askedRef = b(15)
        s.askedVar = b(16); s.friendFavor = b(17); s.forcedName = v[18]; s.forcedMode = v[19].toInt(); s.askedForce = b(20)
        s.grass = v[21].toInt(); s.hotel = b(22); s.pressWar = b(23); s.thirdParty = v[24].toInt(); s.thirdRival = v[25].toInt()
        s.foreignRef = b(26); s.ballboys = b(27); s.crowdSignal = b(28); s.lights = b(29)
        if (v.size >= 34) { s.plan = v[30].toInt(); s.scouted = b(31); s.psy = v[32].toInt(); s.blessed = b(33) }
    }
}
