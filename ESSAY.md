# Essay

**Background.** 
I am a veterinarian and a PhD student in veterinary parasitology at the Faculty of Veterinary Medicine, USAMV Cluj-Napoca, Romania, working on disease surveillance and transmission modelling. I program mainly in Python for research. My aim is to let veterinary students feel the trade-off a county veterinarian faces when the virus is ahead of the culling teams, which regulations and case histories alone rarely convey.

**Idea.**
Outbreak Command is an avian-influenza outbreak-response simulator in which you are that veterinarian. It runs the farm-level spatial transmission model that Boender and colleagues fitted to the 2003 H7N7 epidemic in the Netherlands (PLoS Computational Biology, 2007). Each turn is a week: you decide whether to cull detected farms and whether to add a 1, 3 or 5 km pre-emptive ring, within a weekly culling capacity. You cannot see which farms are already infected. A risk map shows every farm's local reproduction number, the paper's central quantity, and redraws as you cull. The debrief reveals the hidden infections and replays five fixed strategies on the same outbreak with the same random draws. There is no score: the lesson is that fewest infections and fewest farms lost are different strategies, and that the ring you declare is not the ring you can cull.

**Technology.**
Kotlin Multiplatform and Compose Multiplatform, for Android and desktop from one source tree: 98% of the application code is in commonMain, with no expect/actual. The simulation, game state, Material 3 screens and Canvas-drawn map are shared; only the two entry points are platform code. Forty shared tests pin the model to the paper and the documentation. CI builds both targets, runs ktlint and plays the game on an Android emulator. I built it with heavy AI assistance: Claude Code wrote most of the code at my request.
