# The science behind Outbreak Command

This document separates what the app takes from the published model from what it assumes. Items marked **[paper]** are taken from Boender et al. (2007) and were checked against the open-access full text; items marked **[assumption]** are choices made for the game and are labelled as such in the app; items marked **[app]** describe how the code implements either.

Reference: Boender GJ, Hagenaars TJ, Bouma A, Nodelijk G, Elbers ARW, de Jong MCM, van Boven M. Risk maps for the spread of highly pathogenic avian influenza in poultry. *PLoS Computational Biology* 2007;3(4):e71. https://doi.org/10.1371/journal.pcbi.0030071 (open access; PubMed PMID 17447838, PMC1853123).

Outbreak Command is a teaching simulation on an invented map. It is not a forecasting tool and must not be used to plan a real response.

## 1. Model structure

**[paper]** Farms are the individual units; they differ only by location and infection status. An infected farm i infects an uninfected farm j with probability 1 − exp(−h(d_ij) · T_i), where T_i is the infectious period of farm i, d_ij the Euclidean distance between the farms, and h the transmission kernel: the infection hazard per day that one infectious farm poses to a susceptible farm at that distance.

**[app]** The app integrates the model in daily steps. On each day, a susceptible farm j receives the force of infection λ_j = Σ_i h(d_ij) over all currently infectious farms i, and is infected with probability 1 − exp(−λ_j). (`Simulator.stepDay`)

## 2. Transmission kernel

**[paper]** The kernel is a three-parameter logistic function of distance with parameters h0, r0 and α, estimated by maximum likelihood from the 2003 H7N7 epidemic in the Netherlands (5,360 commercial farms, 241 infected, 78 days). The Results section gives the kernel as 2.1 × 10⁻³ per day in the direct neighbourhood of an infected farm and 1.6 × 10⁻³ per day at 1 km, and the corresponding infection probabilities as about 0.016, 0.012 and 4.6 × 10⁻⁴ at 0, 1 and 10 km for an infectious period of 7.5 days. The baseline hazard h0 of the default analysis is reported as 0.0020 per day.

A note on the 10 km value: the full text prints the rate at 10 km as 6.1 × 10⁻³ per day. That cannot be right for a kernel that decreases with distance, and it does not match the probability given in the same sentence; 4.6 × 10⁻⁴ over 7.5 days corresponds to 6.1 × 10⁻⁵ per day, which is the value used here.

**[app]** `Kernel.BOENDER_2007 = Kernel(h0PerDay = 0.0021, r0Km = 1.774, alpha = 2.029)` with h(r) = h0 / (1 + (r / r0)^α). The three constants were calculated so that h(0) = 2.1 × 10⁻³, h(1 km) = 1.6 × 10⁻³ and h(10 km) = 6.1 × 10⁻⁵ per day. The fitted parameters and their confidence intervals are in the paper's Table 1, which is published as an image and was not transcribed for this project. `KernelTest` pins the kernel to the three rates within 2% and to the three probabilities within 5%.

## 3. Timing

**[paper]** Farms were assumed to be infected 6 days before the day on which mortality first increased, to be latent for 2 days, and to be infectious from then until culling. The mean infectious period of the 241 infected farms was 7.47 days (95% CI 7.2–7.8). For the reproduction numbers the authors used a gamma-distributed infectious period with that mean and shape parameter 11.1.

**[app]** `SimParams.latentDays = 2`, `detectionDay = 6`. A detected farm is culled at the start of the next weekly turn, if the policy says so and capacity allows. With unlimited capacity a culled farm is therefore infectious for 5 to 11 days (up to 13 for the first cases, which are found before the outbreak is recognised) and for 8.0 days on average in the default outbreak, against 7.47 in the paper.

**[assumption]** `recognitionDay` (7, 14 or 21; default 14): the day on which the outbreak is recognised and play begins. The paper notes that during the first week of the 2003 epidemic "the detection of infected farms was still imperfect and slow". At the default setting the silent period produces a median of 2 detected farms and 3 hidden infections at the start of play (seeds 1–40); the default outbreak starts with 1 detected farm and 2 hidden infections.

**[assumption]** `uncontrolledInfectiousDays = 21`: a farm that is never culled stops being infectious 21 days after infection, when the flock has died out. This only matters for the "movement ban only" comparison and when capacity is exhausted. Without it, the no-culling baseline would keep every infected farm infectious for ever.

## 4. Farm densities

**[paper]** For the fitted kernel the critical farm density in a spatially homogeneous population is 2.9 farms/km². The two areas classified as high-risk (913 farms) have about 3.8 farms/km²; the remainder of the country (4,447 farms) about 0.5 farms/km².

**[app, assumption on geometry]** A synthetic 20 × 20 km county: 400 farms uniformly inside a disc of radius 5.7 km (3.9 farms/km²) and 150 farms uniformly outside it (0.5 farms/km²), from a seeded generator. The index case is drawn from the farms within 60% of the cluster radius. `CountyTest` checks both densities and that a 5 km ring around a central farm holds 250–350 farms (paper: π × 25 × 4 ≈ 314 at 4 farms/km²).

## 5. Interventions

**[paper]** The paper evaluates pre-emptive ring culling at 1, 3 and 5 km in the best case, in which the whole ring is culled before any farm in it transmits. With 1 km most high-risk farms remain high-risk; with 3 km more than 100 farms are still high-risk; 5 km is fully effective but implies culling more than 300 farms per infected farm at 4 farms/km², that is, most of the 913 farms of the high-risk area once the infection has spread there. The paper leaves open whether culling reduces the total number of animals that die, by infection or culling, compared with a movement ban and biosecurity alone.

**[app]** Two interventions: culling detected farms, and a pre-emptive ring of 1, 3 or 5 km around every farm ever detected.

**[assumption]** A weekly culling capacity of 20, 50, 120 or effectively unlimited farms, executed at the start of each week: detected farms first (earliest detection first), then ring farms nearest to a detected farm first. Rings persist until completed. The unlimited setting reproduces the paper's best case. The "movement ban only" comparison is the paper's kernel with no culling at all: the kernel was estimated during an epidemic in which a movement ban and biosecurity measures were in place, so a world without any intervention is not something the paper can describe.

**[app]** The debrief reports two measures per strategy: farms ever infected, and farms lost (infected, or culled without being infected). This makes the paper's open question visible: with a weekly capacity and a 6-day detection delay, ring culling lowers infections but usually costs more farms in total, and under limited capacity a 5 km ring behaves exactly like a 3 km ring.

## 6. The risk map

**[paper]** The paper's central quantity is the local reproduction number R_i: the expected number of farms that farm i infects when it is infected early in an epidemic. Farms with R_i > 1 are high-risk, and a map of them is the risk map. Ring culling is evaluated by setting the kernel of the infected farm to zero within the culling radius.

**[app]** `RiskMap` computes R_i = Σ_{j≠i} [1 − (1 + h(d_ij) · T / c)^(−c)] with T = 7.47 days and c = 11.1. This is the expectation of the paper's infection probability 1 − exp(−h · T_i) over a gamma-distributed infectious period with mean T and shape c. With a ring, farms within the ring radius of farm i are left out of the sum.

Results for the default county (seed 22), all farms present (`RiskMapTest`):

| Ring culled at once | High-risk farms (R > 1) | Highest R | Mean R in the dense area | Mean R of scattered farms |
|---|---|---|---|---|
| none | 373 (all in the dense area) | 1.54 | 1.26 | 0.49 |
| 1 km | 267 | 1.41 | 1.10 | 0.47 |
| 3 km | 0 | 0.77 | 0.58 | 0.36 |
| 5 km | 0 | 0.32 | 0.28 | 0.25 |

The pattern for no culling, 1 km and 5 km is the paper's. The 3 km result differs: in the Dutch farm data more than 100 farms remained high-risk, here none does, because the dense area of this county (400 farms in a 5.7 km disc) is much smaller than the 913-farm area analysed in the paper.

**[assumption]** During play the map is recomputed over the farms that still look healthy to the player: detected, culled and died-out farms are left out, hidden infections are counted like healthy farms. The map therefore shrinks as the outbreak is fought, without revealing hidden infections. This dynamic reading is an addition of this app.

## 7. Common random numbers

**[app]** One uniform draw per (day, farm) is generated from the seed before play starts (`RandomField`). All comparison strategies are replayed against the same draws, a standard variance-reduction technique in simulation, so the comparison isolates the effect of the decisions.

## 8. What the app does not model

No vaccination, no restocking, no farm-size or farm-type effects, no change of the kernel over time, no long-distance jumps by trade (the kernel is purely distance-based, as in the paper), no imperfect detection other than the fixed 6-day delay, and no economics beyond counting farms.

## 9. The default outbreak (seed 22, standard recognition, capacity 50 farms per week)

These numbers are reproduced by the shared tests (`SimulatorTest`, `PolicyTest`, `InterpretationTest`):

| Strategy | Infected | Culled without infection | Lost | Weeks |
|---|---|---|---|---|
| Movement ban only, no culling | 465 | 0 | 465 | 17 (burns out) |
| Cull detected farms only | 218 | 0 | 218 | 15 |
| Cull detected + 1 km ring | 65 | 306 | 371 | 9 |
| Cull detected + 3 km ring | 13 | 237 | 250 | 5 |
| Cull detected + 5 km ring | 13 | 237 | 250 | 5 (identical to 3 km: capacity-bound) |
| Cull detected + 5 km ring, unlimited capacity | 3 | 286 | 289 | 1 |
