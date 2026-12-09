package local.privacy.ah.ads

import app.morphe.patcher.patch.*
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions

val removeSponsoredCategoryPlacementsPatch = patch(
    name = "Remove sponsored category placements",
    description = "Skips dedicated taxonomy advertisement documents containing sponsored product lanes or ad cards. Does not filter normal product search or Bonus offers.",
    default = false,
) {
    compatibleWith(adCompatibility)
    execute {
        document("AndroidManifest.xml").use { it.verifyAdManifest() }
        verifyAdResultTypes(classDefBy("Lu1b;"), classDefBy("Lr7b;"))

        if (classDefBy("Lhys;").methods.count {
            it.matchesAdMethod("name", "", "Ljava/lang/String;", 17, 1, 3) &&
                it.hasAdString("SearchProductCategoryAdvertisement")
        } != 1) throw PatchException("Sponsored category query changed")

        if (classDefBy("Lw5q;").methods.count {
            it.matchesAdMethod("<init>", "Ljava/lang/String;", "V", 65537, 11, 49) &&
                it.callsAdMethod("Lhys;", "<init>", "Ljava/lang/String;Ly4m;", "V")
        } != 1) throw PatchException("Sponsored category request changed")

        if (classDefBy("Liz8;").methods.count {
            it.matchesAdMethod("a", "Lv1b;Ljava/lang/String;", "Ljava/util/List;", 17, 8, 74) &&
                it.hasAdString("Category advertisement request failed for ")
        } != 1) throw PatchException("Sponsored category result mapping changed")

        val target = mutableClassDefBy("Lgz8;").methods.filter {
            it.matchesAdMethod("y", "Ljava/lang/Object;", "Ljava/lang/Object;", 17, 9, 94) &&
                it.callsAdMethod("Lw5q;", "<init>", "Ljava/lang/String;", "V") &&
                it.callsAdMethod("Ll5f;", "b", "Lq5f;Lkotlin/coroutines/Continuation;", "Ljava/lang/Object;")
        }
        if (target.size != 1) throw PatchException("Missing or ambiguous sponsored category target")

        // Dedicated advertisement subrequest only. The caller merges the returned
        // list with ordinary category data; keep the ordinary product request intact.
        target.single().addInstructions(0, emptyAdSuccess)
    }
}
