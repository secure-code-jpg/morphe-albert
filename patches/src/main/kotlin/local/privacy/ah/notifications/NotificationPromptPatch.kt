package local.privacy.ah.notifications

import app.morphe.patcher.patch.*
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OffsetInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import local.privacy.ah.uiCompatibility
import local.privacy.ah.verifyUiTarget

val notificationPromptPatch = patch(
    name = "Suppress new-customer push onboarding (experimental)",
    description = "Skips the native automatic new-customer push onboarding decision. Other permission prompts and banners are not covered. Does not change notification permission or Firebase Messaging.",
    default = false,
) {
    compatibleWith(uiCompatibility)
    execute {
        document("AndroidManifest.xml").use { it.verifyUiTarget() }
        val candidates = mutableClassDefBy("La1z;").methods.filter { method ->
            method.name == "a3" &&
                method.parameterTypes.joinToString("") == "Lc2z;Lsx6;" &&
                method.returnType == "Ljava/lang/Object;" && method.accessFlags == 17 &&
                method.implementation?.let { impl ->
                    val ins = impl.instructions.toList()
                    if (impl.registerCount != 14 || ins.size != 126 ||
                        ins.sumOf { it.codeUnits } != 254) {
                        false
                    } else {
                        val rule = (ins[62] as? ReferenceInstruction)?.reference as? FieldReference
                        val premium = (ins[86] as? ReferenceInstruction)?.reference as? FieldReference
                        val bool = (ins[73] as? ReferenceInstruction)?.reference as? MethodReference
                        ins.take(75).sumOf { it.codeUnits } == 150 &&
                            ins[62].opcode == Opcode.SGET_OBJECT &&
                            rule?.definingClass == "Li2z;" &&
                            rule.name == "ShouldShowNewCustomerPushOnboarding" &&
                            rule.type == "Li2z;" &&
                            ins[73].opcode == Opcode.INVOKE_VIRTUAL &&
                            bool?.definingClass == "Ljava/lang/Boolean;" &&
                            bool.name == "booleanValue" && bool.returnType == "Z" &&
                            bool.parameterTypes.isEmpty() &&
                            ins[74].opcode == Opcode.MOVE_RESULT &&
                            (ins[74] as? OneRegisterInstruction)?.registerA == 13 &&
                            ins[75].opcode == Opcode.IF_EQZ &&
                            (ins[75] as? OneRegisterInstruction)?.registerA == 13 &&
                            (ins[75] as? OffsetInstruction)?.codeOffset == 5 &&
                            ins[86].opcode == Opcode.SGET_OBJECT &&
                            premium?.definingClass == "Li2z;" &&
                            premium.name == "ShouldShowPremiumOnboarding" &&
                            premium.type == "Li2z;"
                    }
                } == true
        }
        if (candidates.size != 1)
            throw PatchException("New-customer onboarding decision changed")

        // Override an onboarding eligibility decision, NOT an Android
        // permission result. Both initial and coroutine-resume paths
        // converge at Boolean.booleanValue before this branch.
        // The original false path and subsequent premium decision remain.
        candidates.single().addInstructions(75, "const/4 v13, 0x0")
    }
}
