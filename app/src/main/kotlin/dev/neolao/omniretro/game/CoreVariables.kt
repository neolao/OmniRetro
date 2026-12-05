package dev.neolao.omniretro.game

import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.Variable
import dev.neolao.omniretro.options.CoreOption
import dev.neolao.omniretro.options.parseOption

/** The variables to give the core before it starts: the values that differ from its defaults. */
fun startVariables(changed: Map<String, String>): Array<Variable> =
    changed.map { (key, value) -> Variable(key, value, "") }.toTypedArray()

/** The options the running core declares. */
fun declaredOptions(view: GLRetroView): List<CoreOption> {
    val options = mutableListOf<CoreOption>()
    for (variable in view.getVariables()) {
        val key = variable.key
        val value = variable.value
        if (key != null && value != null) {
            options.add(parseOption(key, value, variable.description.orEmpty()))
        }
    }
    return options
}

/** Changes one option of the running core; the core decides whether it takes effect without a restart. */
fun changeOption(
    view: GLRetroView,
    key: String,
    value: String,
) = view.updateVariables(Variable(key, value, ""))
