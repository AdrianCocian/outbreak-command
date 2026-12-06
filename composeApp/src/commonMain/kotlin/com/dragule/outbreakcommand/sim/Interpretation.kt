package com.dragule.outbreakcommand.sim

/**
 * Rule-based, plain-language reading of the debrief comparison.
 * Every number comes from the runs; nothing is estimated or generated.
 */
object Interpretation {
    fun lines(yours: Summary, counterfactuals: List<Summary>): List<String> {
        val lines = ArrayList<String>()
        lines += yourRun(yours)

        val fewestInfected = counterfactuals.minByOrNull { it.farmsEverInfected }
        val fewestLost = counterfactuals.minByOrNull { it.farmsLost }
        if (fewestInfected != null && fewestLost != null) {
            lines += bestStrategies(fewestInfected, fewestLost)
        }

        val none = counterfactuals.firstOrNull { it.label == Policy.MOVEMENT_BAN_ONLY.label }
        if (none != null) {
            lines += withoutCulling(none)
        }

        val detectedOnly = counterfactuals.firstOrNull { it.label == Policy.cullDetectedOnly(1).label }
        val ring1 = counterfactuals.firstOrNull { it.label == Policy.ring(1.0, 1).label }
        val ring3 = counterfactuals.firstOrNull { it.label == Policy.ring(3.0, 1).label }
        val ring5 = counterfactuals.firstOrNull { it.label == Policy.ring(5.0, 1).label }

        if (detectedOnly != null && ring1 != null && isOneKilometreParadox(detectedOnly, ring1)) {
            lines += "The 1 km ring reduced infections compared with culling detected farms only, but lost more " +
                "farms in total. Boender and colleagues found that 1 km rings leave most high-risk farms " +
                "high-risk: too small to bring their local reproduction number below 1, yet not free."
        }

        if (ring3 != null && ring5 != null) {
            lines += wideRings(ring3, ring5)
        }

        lines += "Try the same outbreak again with a different capacity or a different ring, then read the " +
            "science screen for what comes from the paper and what is an assumption of this app."
        return lines
    }

    private fun yourRun(yours: Summary): String {
        val ending = when {
            yours.contained -> "and the outbreak ended."
            else -> "and the outbreak was still active when you stopped."
        }
        return "Your decisions: ${count(yours.farmsEverInfected, "farm was", "farms were")} infected and " +
            "${count(yours.farmsLost, "was", "were")} lost in total (${yours.farmsCulledUninfected} culled without " +
            "being infected), over ${count(yours.weeks, "week", "weeks")}, $ending"
    }

    private fun bestStrategies(fewestInfected: Summary, fewestLost: Summary): String {
        val tail = if (fewestInfected.label != fewestLost.label) {
            " They are not the same strategy: fewer infections were bought with more pre-emptive culling. " +
                "Which measure should a county veterinarian minimise, and who decides?"
        } else {
            ""
        }
        return "Among the fixed strategies at your capacity, the fewest infections came from " +
            "\"${fewestInfected.label}\" (${fewestInfected.farmsEverInfected} infected) and the fewest farms lost " +
            "from \"${fewestLost.label}\" (${fewestLost.farmsLost} lost).$tail"
    }

    private fun withoutCulling(none: Summary): String {
        val ending = if (none.contained) {
            "before the epidemic burnt out after ${count(none.weeks, "week", "weeks")}"
        } else {
            "and the epidemic would still be running after ${count(none.weeks, "week", "weeks")}"
        }
        return "Without any culling, ${count(none.farmsEverInfected, "farm", "farms")} would have been infected " +
            "$ending: the " +
            "poultry-dense area is above the critical farm density, so the virus keeps spreading until most " +
            "farms there have been infected."
    }

    private fun isOneKilometreParadox(detectedOnly: Summary, ring1: Summary): Boolean =
        ring1.farmsEverInfected < detectedOnly.farmsEverInfected && ring1.farmsLost > detectedOnly.farmsLost

    private fun wideRings(ring3: Summary, ring5: Summary): String =
        if (ring3.farmsLost == ring5.farmsLost && ring3.farmsEverInfected == ring5.farmsEverInfected) {
            "At your capacity the 3 km and 5 km rings gave identical results: the teams never got past 3 km " +
                "before the next detections took priority. The ring you declare is not the ring you can cull."
        } else {
            "With your capacity the 5 km ring differed from the 3 km ring: ${ring5.farmsEverInfected} versus " +
                "${ring3.farmsEverInfected} infected, ${ring5.farmsLost} versus ${ring3.farmsLost} lost."
        }

    /** "1 week", "3 weeks": the number followed by the singular or the plural form. */
    private fun count(number: Int, singular: String, plural: String): String =
        "$number ${if (number == 1) singular else plural}"
}
