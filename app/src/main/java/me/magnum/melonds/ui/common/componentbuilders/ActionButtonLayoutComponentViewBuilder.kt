package me.magnum.melonds.ui.common.componentbuilders

import android.content.Context
import android.view.View
import me.magnum.melonds.domain.model.layout.LayoutComponent
import me.magnum.melonds.ui.common.LayoutComponentViewBuilder
import me.magnum.melonds.ui.emulator.input.view.ActionButtonView
import me.magnum.melonds.utils.getLayoutComponentName

class ActionButtonLayoutComponentViewBuilder(
    private val component: LayoutComponent,
) : LayoutComponentViewBuilder() {

    override fun build(context: Context): View {
        val label = when (component) {
            LayoutComponent.BUTTON_A -> "A"
            LayoutComponent.BUTTON_B -> "B"
            LayoutComponent.BUTTON_X -> "X"
            LayoutComponent.BUTTON_Y -> "Y"
            else -> error("Unsupported action button component: $component")
        }
        return ActionButtonView(context, label = label).apply {
            contentDescription = context.getString(getLayoutComponentName(component))
        }
    }

    override fun getAspectRatio() = 1f
}
