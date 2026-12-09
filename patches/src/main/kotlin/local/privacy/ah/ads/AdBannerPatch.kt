package local.privacy.ah.ads

import app.morphe.patcher.patch.*
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions

val removeAdvertisingBannersPatch = patch(
    name = "Remove advertising banners",
    description = "Suppresses four dedicated AH native advertisement query variants using the original empty-success result. Other placements may remain.",
    default = false,
) {
    compatibleWith(adCompatibility)
    execute {
        document("AndroidManifest.xml").use { it.verifyAdManifest() }
        verifyAdResultTypes(classDefBy("Lu1b;"), classDefBy("Lr7b;"))

        // The original no-slots branch returns the same empty success result.
        val caller = classDefBy("Leie;").methods.filter {
            it.matchesAdMethod("y", "Ljava/lang/Object;", "Ljava/lang/Object;", 17, 18, 748) &&
                it.hasAdString("Advertisement request skipped, no slots available")
        }
        if (caller.size != 1) throw PatchException("Advertisement no-slots path changed")

        // Verify the GraphQL operation names independently of the obfuscated owners.
        val queries = listOf(
            "Lxre;" to "GetNonPersonalizedAdvertisementV3",
            "Lsre;" to "GetNonPersonalizedAdvertisementV2",
            "Lxte;" to "GetPersonalizedAdvertisementV3",
            "Lste;" to "GetPersonalizedAdvertisementV2",
        )
        for ((owner, operation) in queries) {
            if (classDefBy(owner).methods.count {
                it.matchesAdMethod("name", "", "Ljava/lang/String;", 17, 1, 3) &&
                    it.hasAdString(operation)
            } != 1) throw PatchException("Advertisement query changed: " + operation)
        }

        val methods = mutableClassDefBy("Lbi10;").methods
        val anonymous = methods.filter {
            it.matchesAdMethod("s", "Lpt;Ljava/util/ArrayList;Ljava/util/LinkedHashMap;ZLsx6;",
                "Ljava/lang/Object;", 17, 22, 311) &&
                it.callsAdMethod("Lxre;", "<init>", "Ljava/util/ArrayList;Lrt;Lb5m;Ljava/util/List;", "V") &&
                it.callsAdMethod("Lsre;", "<init>", "Ljava/util/ArrayList;Lrt;Lb5m;Ljava/util/List;", "V")
        }
        val personalized = methods.filter {
            it.matchesAdMethod("u", "Lpt;Ljava/lang/String;Ljava/util/LinkedHashMap;Ljava/util/ArrayList;ZLsx6;",
                "Ljava/lang/Object;", 17, 24, 366) &&
                it.callsAdMethod("Lxte;", "<init>", "Ljava/util/ArrayList;Lrt;Ljava/lang/String;Lb5m;Ljava/util/List;", "V") &&
                it.callsAdMethod("Lste;", "<init>", "Ljava/util/ArrayList;Lrt;Ljava/lang/String;Lb5m;Ljava/util/List;", "V")
        }
        if (anonymous.size != 1 || personalized.size != 1)
            throw PatchException("Missing or ambiguous advertisement request target")

        // Resolve both methods before mutating either one. Never change the shared HTTP client.
        (anonymous + personalized).forEach { it.addInstructions(0, emptyAdSuccess) }
    }
}
