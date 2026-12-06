package com.dragule.outbreakcommand.ui

/** Static copy for the help and science screens. Kept in one place so it is easy to review. */
object Texts {
    const val APP_NAME: String = "Outbreak Command"

    const val TAGLINE: String =
        "You are the county veterinarian. Highly pathogenic avian influenza has just been confirmed " +
            "on a poultry farm in the densest poultry area of your county. Every turn is one week. " +
            "Decide what to cull, within the capacity you have, and see what your decisions cost."

    val HOW_TO_PLAY: List<Pair<String, String>> = listOf(
        "The map" to
            "Each dot is a commercial poultry farm. The shaded disc is the poultry-dense area " +
            "(about 3.9 farms per km2); outside it farms are sparse (about 0.5 per km2). Grey farms look " +
            "healthy to you, but some of them are already infected and you cannot see it. Red farms have " +
            "reported mortality and are confirmed. Black farms have been culled. Brown farms were never " +
            "culled and their flocks died out.",
        "What you decide each week" to
            "Cull detected farms: yes or no. Pre-emptive ring: cull every farm within 1, 3 or 5 km of a " +
            "detected farm, nearest first. Weekly culling capacity: how many farms your teams can " +
            "depopulate in a week. Detected farms are always culled first; rings use whatever capacity " +
            "is left and are finished in later weeks if needed.",
        "Timing" to
            "A farm infected today becomes infectious after 2 days and reports mortality on day 6. " +
            "Culling you order is carried out at the start of the week; infections keep spreading during " +
            "the week. A farm that is never culled stops being infectious after 21 days, when the flock " +
            "has died out.",
        "Winning" to
            "There is no score, only consequences. The debrief compares your decisions with five fixed " +
            "strategies replayed on exactly the same outbreak and the same random draws, on two " +
            "measures: farms infected, and farms lost (infected or culled without being infected). " +
            "Decide for yourself which measure matters more, and why.",
        "Difficulty" to
            "Early, standard or late recognition changes how long the virus spread silently before the " +
            "first farm was confirmed. The default outbreak (seed 22) was chosen because it shows the " +
            "trade-offs clearly; New outbreak draws a fresh seed.",
    )

    val SCIENCE: List<Pair<String, String>> = listOf(
        "The model" to
            "Farms are the individual units. Every day, each uninfected farm j receives a force of " +
            "infection equal to the sum, over all infectious farms i, of the transmission kernel " +
            "h(d_ij), where d_ij is the distance between the farms. The daily probability of infection " +
            "is 1 - exp(-force). This is the farm-level spatial transmission model that Boender and " +
            "colleagues fitted to the 2003 H7N7 epidemic in the Netherlands (5,360 commercial farms, 241 infected).",
        "The transmission kernel (from the paper)" to
            "h(r) = h0 / (1 + (r / r0)^alpha), a three-parameter logistic form estimated by maximum " +
            "likelihood. The paper reports a transmission rate of 2.1e-3 per day right next to an infected " +
            "farm, 1.6e-3 per day at 1 km and 6.1e-5 per day at 10 km; over a 7.5-day infectious period " +
            "these give infection probabilities of about 0.016, 0.012 and 4.6e-4. The app uses h0 = 0.0021, " +
            "r0 = 1.77 km and alpha = 2.03, back-calculated from those three rates (the paper's Table 1 " +
            "gives the fitted values directly).",
        "Timing (from the paper)" to
            "The authors assumed farms were infected 6 days before mortality first increased, were latent " +
            "for 2 days, and were infectious until culled. The mean infectious period of the 241 infected " +
            "farms was 7.47 days (95% CI 7.2-7.8).",
        "Densities and rings (from the paper)" to
            "The critical farm density for epidemic spread was 2.9 farms per km2. The high-risk area had " +
            "about 3.8 farms per km2, the rest of the country about 0.5. Ring culling within 1 km did not " +
            "make high-risk farms low-risk; 3 km left more than 100 high-risk farms; 5 km was fully " +
            "effective but implies culling more than 300 farms per infected farm at 4 farms per km2 - " +
            "in an established epidemic, most of the roughly 900 farms of the high-risk area.",
        "Assumptions that are not from the paper" to
            "The county is synthetic: 400 farms in a 5.7 km disc (3.9 per km2) and 150 scattered farms " +
            "(0.5 per km2). The outbreak is recognised 7, 14 or 21 days after the index infection. A farm " +
            "never culled stops transmitting after 21 days. Weekly culling capacity of 20, 50, 120 or " +
            "unlimited farms is a stand-in for teams and rendering capacity. Culling is executed once a " +
            "week, detected farms first, then ring farms nearest-first. No vaccination, no restocking, no " +
            "farm-size effects. The movement-ban-only baseline is the paper's kernel without culling: the " +
            "kernel was estimated during an epidemic in which a movement ban was in place.",
        "Why the counterfactuals are fair" to
            "All strategies are replayed with the same seed and the same pre-generated random draw for every " +
            "farm and day (common random numbers). Differences between strategies therefore come from the " +
            "decisions, not from luck.",
        "Reference" to
            "Boender GJ, Hagenaars TJ, Bouma A, Nodelijk G, Elbers ARW, de Jong MCM, van Boven M. Risk maps " +
            "for the spread of highly pathogenic avian influenza in poultry. PLoS Computational Biology " +
            "2007;3(4):e71. doi:10.1371/journal.pcbi.0030071 (open access).",
    )
}
