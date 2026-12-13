package dev.neolao.omniretro.game

import com.swordfish.libretrodroid.Variable
import dev.neolao.omniretro.options.CoreOption
import dev.neolao.omniretro.options.parseOption

/** The variables to give the core before it starts: the values that differ from its defaults. */
fun startVariables(changed: Map<String, String>): Array<Variable> =
    changed.map { (key, value) -> Variable(key, value, "") }.toTypedArray()

/** The options the running core declares. */
suspend fun declaredOptions(core: CoreSession): List<CoreOption> {
    val options = mutableListOf<CoreOption>()
    for (variable in core.variables()) {
        val key = variable.key
        val value = variable.value
        if (key != null && value != null) {
            options.add(parseOption(key, value, variable.description.orEmpty()))
        }
    }
    return options
}

/** Changes one option of the running core; the core decides whether it takes effect without a restart. */
suspend fun changeOption(
    core: CoreSession,
    key: String,
    value: String,
) = core.updateVariable(Variable(key, value, ""))
