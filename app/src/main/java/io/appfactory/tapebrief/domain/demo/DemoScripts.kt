package io.appfactory.tapebrief.domain.demo

import io.appfactory.tapebrief.domain.model.TapeKind

data class DemoLine(val offsetMs: Long, val durationMs: Long, val text: String)

data class DemoBookmark(val positionMs: Long, val label: String)

data class DemoScript(
    val key: String,
    val title: String,
    val kind: TapeKind,
    val durationMs: Long,
    val lines: List<DemoLine>,
    val bookmarks: List<DemoBookmark>,
)

object DemoScripts {
    val lecture: DemoScript = DemoScript(
        key = "demo-lecture",
        title = "ECON 101 · Week 6: Elasticity & Market Structures",
        kind = TapeKind.LECTURE,
        durationMs = 210_000L,
        lines = listOf(
            DemoLine(
                offsetMs = 1_500L,
                durationMs = 4_200L,
                text = "Good morning everyone, today we are covering elasticity and market structures.",
            ),
            DemoLine(
                offsetMs = 6_400L,
                durationMs = 5_700L,
                text = "Opportunity cost is defined as the value of the next best alternative you give up.",
            ),
            DemoLine(
                offsetMs = 12_900L,
                durationMs = 6_500L,
                text = "When you spend five dollars on iced coffee, you give up whatever else " +
                    "that money could buy.",
            ),
            DemoLine(
                offsetMs = 21_800L,
                durationMs = 2_700L,
                text = "Let's talk about price elasticity of demand.",
            ),
            DemoLine(
                offsetMs = 25_100L,
                durationMs = 6_100L,
                text = "Price elasticity of demand refers to how much the quantity demanded changes " +
                    "when the price changes.",
            ),
            DemoLine(
                offsetMs = 31_900L,
                durationMs = 6_500L,
                text = "If a cafe raises latte prices twenty percent, many students switch to tea, " +
                    "making coffee demand elastic.",
            ),
            DemoLine(
                offsetMs = 39_200L,
                durationMs = 5_700L,
                text = "Compare that to gasoline, where commuters still fill their tanks even after " +
                    "sharp price increases.",
            ),
            DemoLine(
                offsetMs = 47_400L,
                durationMs = 5_700L,
                text = "For patients needing daily insulin, demand is deeply inelastic because there " +
                    "is no safe substitute.",
            ),
            DemoLine(
                offsetMs = 53_800L,
                durationMs = 5_700L,
                text = "We use percentage changes in the formula so comparing coffee cups and cars " +
                    "stays consistent.",
            ),
            DemoLine(
                offsetMs = 60_300L,
                durationMs = 5_300L,
                text = "When demand is inelastic, raising prices increases total revenue because " +
                    "very few buyers leave.",
            ),
            DemoLine(
                offsetMs = 66_300L,
                durationMs = 4_900L,
                text = "When demand is elastic, raising prices drives customers away and total " +
                    "revenue falls.",
            ),
            DemoLine(
                offsetMs = 71_900L,
                durationMs = 6_100L,
                text = "Taxes on inelastic goods like gasoline mostly fall on consumers because " +
                    "buyers cannot easily cut back.",
            ),
            DemoLine(
                offsetMs = 80_600L,
                durationMs = 3_800L,
                text = "Moving on to market structures, there are four main types.",
            ),
            DemoLine(
                offsetMs = 85_000L,
                durationMs = 4_600L,
                text = "Perfect competition features many small sellers offering identical goods, " +
                    "like wheat farmers.",
            ),
            DemoLine(
                offsetMs = 90_400L,
                durationMs = 5_300L,
                text = "Monopolistic competition includes restaurants and coffee shops that " +
                    "differentiate through branding and menu variety.",
            ),
            DemoLine(
                offsetMs = 96_400L,
                durationMs = 5_700L,
                text = "An oligopoly is dominated by a few large firms, such as airlines or " +
                    "wireless carriers.",
            ),
            DemoLine(
                offsetMs = 104_400L,
                durationMs = 5_300L,
                text = "A market with a single seller and no close substitutes is called a monopoly.",
            ),
            DemoLine(
                offsetMs = 110_500L,
                durationMs = 5_300L,
                text = "Local water utilities are natural monopolies because duplicate pipes under " +
                    "every street waste resources.",
            ),
            DemoLine(
                offsetMs = 116_500L,
                durationMs = 6_500L,
                text = "Unlike competitive firms, a monopolist faces the entire market demand curve " +
                    "and lowers price to sell more.",
            ),
            DemoLine(
                offsetMs = 123_800L,
                durationMs = 4_200L,
                text = "Marginal revenue means the extra revenue from selling one more unit.",
            ),
            DemoLine(
                offsetMs = 130_700L,
                durationMs = 4_600L,
                text = "Every firm maximizes profit by producing until marginal revenue equals " +
                    "marginal cost.",
            ),
            DemoLine(
                offsetMs = 136_100L,
                durationMs = 5_300L,
                text = "Because monopolies restrict output above marginal cost, society suffers " +
                    "deadweight loss from missed trades.",
            ),
            DemoLine(
                offsetMs = 142_100L,
                durationMs = 4_600L,
                text = "Regulators watch mergers closely so single firms cannot abuse unchecked " +
                    "pricing power.",
            ),
            DemoLine(
                offsetMs = 147_400L,
                durationMs = 5_700L,
                text = "In Friday's discussion section, teaching assistants will walk through " +
                    "elasticity graphs and monopoly charts.",
            ),
            DemoLine(
                offsetMs = 156_000L,
                durationMs = 2_700L,
                text = "Finally, let's talk about the midterm exam.",
            ),
            DemoLine(
                offsetMs = 159_400L,
                durationMs = 6_800L,
                text = "The midterm counts for thirty percent of your final grade, and it will be " +
                    "graded on a curve.",
            ),
            DemoLine(
                offsetMs = 167_000L,
                durationMs = 3_800L,
                text = "Office hours before the midterm are Tuesday and Thursday afternoon.",
            ),
            DemoLine(
                offsetMs = 171_500L,
                durationMs = 5_300L,
                text = "Problem set four is due next Friday. Please read chapter seven before " +
                    "Thursday's class.",
            ),
            DemoLine(
                offsetMs = 177_600L,
                durationMs = 5_300L,
                text = "Remember to submit your essay outline by March 14th. Have a great " +
                    "afternoon everyone.",
            ),
        ),
        bookmarks = listOf(
            DemoBookmark(positionMs = 21_800L, label = "Price Elasticity"),
            DemoBookmark(positionMs = 80_600L, label = "Market Structures"),
            DemoBookmark(positionMs = 156_000L, label = "Midterm & Deadlines"),
        ),
    )

    val meeting: DemoScript = DemoScript(
        key = "demo-meeting",
        title = "Product Sync · Beta Launch Readiness",
        kind = TapeKind.MEETING,
        durationMs = 160_000L,
        lines = listOf(
            DemoLine(
                offsetMs = 1_200L,
                durationMs = 4_200L,
                text = "Thanks everyone for joining our product sync on beta launch readiness.",
            ),
            DemoLine(
                offsetMs = 6_100L,
                durationMs = 6_800L,
                text = "First, let's look at the launch checklist. Most onboarding screens are " +
                    "signed off, though two items remain open.",
            ),
            DemoLine(
                offsetMs = 13_600L,
                durationMs = 6_800L,
                text = "Priya will send the updated launch checklist by tomorrow. That gives QA " +
                    "time to verify every release gate.",
            ),
            DemoLine(
                offsetMs = 22_700L,
                durationMs = 4_600L,
                text = "Before engineering updates, let's review customer feedback from our early " +
                    "access cohort.",
            ),
            DemoLine(
                offsetMs = 28_000L,
                durationMs = 6_500L,
                text = "Users loved the offline recording speed, but several testers found the " +
                    "export sheet confusing on smaller phones.",
            ),
            DemoLine(
                offsetMs = 35_200L,
                durationMs = 7_200L,
                text = "Priya, can you simplify those export labels after this call? Two testers " +
                    "filed tickets asking where transcripts are saved.",
            ),
            DemoLine(
                offsetMs = 44_900L,
                durationMs = 4_600L,
                text = "The next item is the crash backlog from the last beta build.",
            ),
            DemoLine(
                offsetMs = 50_100L,
                durationMs = 6_800L,
                text = "We saw three recurring crashes on Android 14 devices during background " +
                    "resume, and login failed for four testers.",
            ),
            DemoLine(
                offsetMs = 57_600L,
                durationMs = 8_000L,
                text = "Marcus, can you fix the login crash before Wednesday? That blocker needs a " +
                    "clean patch before we cut release candidate two.",
            ),
            DemoLine(
                offsetMs = 66_300L,
                durationMs = 7_200L,
                text = "Marcus also flagged a memory spike during long audio imports, which we " +
                    "can profile right after the login fix.",
            ),
            DemoLine(
                offsetMs = 75_700L,
                durationMs = 4_600L,
                text = "Now let's review the budget and hosting cost projections for launch month.",
            ),
            DemoLine(
                offsetMs = 81_000L,
                durationMs = 6_500L,
                text = "Our cloud transcription fallback costs jumped eighteen percent in testing " +
                    "because longer lectures hit the fallback queue.",
            ),
            DemoLine(
                offsetMs = 88_200L,
                durationMs = 6_500L,
                text = "We should keep local inference as the default so server expenses stay " +
                    "predictable once downloads scale up.",
            ),
            DemoLine(
                offsetMs = 95_400L,
                durationMs = 5_300L,
                text = "Dana needs to confirm the marketing budget with finance by end of the week.",
            ),
            DemoLine(
                offsetMs = 101_400L,
                durationMs = 6_100L,
                text = "Once Dana gets finance sign-off, we can lock the creator outreach spend " +
                    "and press kit timeline.",
            ),
            DemoLine(
                offsetMs = 110_200L,
                durationMs = 6_500L,
                text = "Given the login bug and the export feedback, shipping this Friday feels " +
                    "too risky for our reputation.",
            ),
            DemoLine(
                offsetMs = 117_400L,
                durationMs = 7_200L,
                text = "Early beta testers expect rough edges, yet a broken sign-in screen would " +
                    "hurt our store ratings on day one.",
            ),
            DemoLine(
                offsetMs = 125_300L,
                durationMs = 4_900L,
                text = "We agreed to delay the public beta by one week to protect quality.",
            ),
            DemoLine(
                offsetMs = 130_900L,
                durationMs = 6_100L,
                text = "That extra week lets Marcus verify the crash fix and lets Priya polish " +
                    "the mobile export flow.",
            ),
            DemoLine(
                offsetMs = 139_600L,
                durationMs = 6_800L,
                text = "To wrap up, the key decision is a one week delay and a hard freeze on " +
                    "new features.",
            ),
            DemoLine(
                offsetMs = 147_100L,
                durationMs = 5_300L,
                text = "Let's reconvene Thursday morning to check the release candidate and sign " +
                    "off on launch.",
            ),
        ),
        bookmarks = listOf(
            DemoBookmark(positionMs = 6_100L, label = "Launch Checklist"),
            DemoBookmark(positionMs = 44_900L, label = "Crash Backlog"),
            DemoBookmark(positionMs = 125_300L, label = "Beta Delay Decision"),
        ),
    )

    val memo: DemoScript = DemoScript(
        key = "demo-memo",
        title = "Private Memo · Errands",
        kind = TapeKind.MEMO,
        durationMs = 40_000L,
        lines = listOf(
            DemoLine(
                offsetMs = 1_000L,
                durationMs = 4_600L,
                text = "Quick note to self for tomorrow's errands before heading into the office.",
            ),
            DemoLine(
                offsetMs = 6_300L,
                durationMs = 6_100L,
                text = "Remember to call the dentist tomorrow morning. Ask if they have any " +
                    "afternoon openings next Tuesday.",
            ),
            DemoLine(
                offsetMs = 13_100L,
                durationMs = 7_200L,
                text = "I need to buy coffee filters and oat milk. Grab some fresh bananas " +
                    "while I am at the market.",
            ),
            DemoLine(
                offsetMs = 21_000L,
                durationMs = 5_700L,
                text = "Also drop off the winter coat at the dry cleaner on Fourth Street " +
                    "before five.",
            ),
            DemoLine(
                offsetMs = 27_400L,
                durationMs = 4_600L,
                text = "Pick up postage stamps so the rent check goes out on time.",
            ),
            DemoLine(
                offsetMs = 32_700L,
                durationMs = 4_200L,
                text = "That covers everything for tomorrow morning, so set an early alarm.",
            ),
        ),
        bookmarks = listOf(
            DemoBookmark(positionMs = 6_300L, label = "Dentist & Groceries"),
        ),
    )

    val all: List<DemoScript> = listOf(lecture, meeting, memo)

    fun byKey(key: String): DemoScript? = all.firstOrNull { it.key == key }
}
