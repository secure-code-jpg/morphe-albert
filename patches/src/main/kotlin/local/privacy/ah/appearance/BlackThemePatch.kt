package local.privacy.ah.appearance

import app.morphe.patcher.patch.*
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import local.privacy.ah.uiCompatibility
import local.privacy.ah.verifyUiTarget

// The app already provides a dark mode. Replace only its verified native
// background getter, rather than recolouring all uses of white or black.
val blackThemePatch = patch(
    name = "AMOLED black native background (experimental)",
    description = "Makes the existing native dark palette background black. Light and system selection remain available. Flutter, WebViews and all surfaces are not covered.",
    default = false,
) {
    compatibleWith(uiCompatibility)
    execute {
        document("AndroidManifest.xml").use { it.verifyUiTarget() }

        val getter = mutableClassDefBy("Le10;").methods.filter { method ->
            method.name == "u" && method.parameterTypes.isEmpty() &&
                method.returnType == "J" && method.accessFlags == 17 &&
                method.implementation?.let { impl ->
                    val ins = impl.instructions.toList()
                    val field = (ins.getOrNull(0) as? ReferenceInstruction)
                        ?.reference as? FieldReference
                    impl.registerCount == 3 && ins.size == 2 &&
                        ins.sumOf { it.codeUnits } == 3 &&
                        ins[0].opcode == Opcode.SGET_WIDE &&
                        (ins[0] as? OneRegisterInstruction)?.registerA == 0 &&
                        field?.definingClass == "Le10;" &&
                        field.name == "p" && field.type == "J" &&
                        ins[1].opcode == Opcode.RETURN_WIDE &&
                        (ins[1] as? OneRegisterInstruction)?.registerA == 0
                } == true
        }
        val packer = classDefBy("Lwx10;").methods.filter { method ->
            method.name == "f" && method.parameterTypes.joinToString("") == "J" &&
                method.returnType == "J" && method.accessFlags == 25 &&
                method.implementation?.let { impl ->
                    impl.registerCount == 3 &&
                        impl.instructions.map { it.opcode } == listOf(
                            Opcode.CONST_16, Opcode.SHL_LONG_2ADDR,
                            Opcode.SGET_OBJECT, Opcode.SGET, Opcode.RETURN_WIDE
                        ) && impl.instructions.sumOf { it.codeUnits } == 8
                } == true
        }
        if (getter.size != 1 || packer.size != 1)
            throw PatchException("Native dark palette or color packer changed")

        // Original getter loads a packed Compose color into v0/v1.
        // Keep the original return and use the app's own ARGB-to-color helper.
        // No new registers, resource changes or edits to light palettes.
        getter.single().addInstructions(1, """
            const-wide v0, 0xff000000L
            invoke-static {v0, v1}, Lwx10;->f(J)J
            move-result-wide v0
        """.trimIndent())
    }
}
