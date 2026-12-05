package com.eeseka.nimbat.core.design_system.components.navigation

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Lucide
import com.eeseka.nimbat.core.design_system.components.buttons.NimbatIconButton
import com.eeseka.nimbat.core.design_system.components.textfields.NimbatText
import com.eeseka.nimbat.core.design_system.theme.NimbatTheme
import com.mohamedrejeb.calf.ui.ExperimentalCalfUiApi
import com.mohamedrejeb.calf.ui.navigation.AdaptiveTopBar
import com.mohamedrejeb.calf.ui.navigation.UIKitUIBarButtonItem
import com.mohamedrejeb.calf.ui.uikit.UIKitImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class NimbatIosBarButtonItem(
    val title: String? = null,
    val sfSymbol: String? = null,
    val enabled: Boolean = true,
    val onClick: () -> Unit = {}
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalCalfUiApi::class)
@Composable
fun NimbatTopAppBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    iosLeadingItems: ImmutableList<NimbatIosBarButtonItem> = persistentListOf(),
    iosTrailingItems: ImmutableList<NimbatIosBarButtonItem> = persistentListOf(),
) {
    val mappedLeading = remember(iosLeadingItems) { iosLeadingItems.toUIKitItems() }
    val mappedTrailing = remember(iosTrailingItems) { iosTrailingItems.toUIKitItems() }

    // Workaround for Calf (0.14.0): on iOS, AdaptiveTopBar measures the native bar's height once,
    // stops after a few steady frames, and never measures again. After a rotation the content keeps
    // the old orientation's top padding — a big gap in landscape, or content under the bar in portrait.
    // Keying on the window size rebuilds the bar on rotation so it measures again.
    // Remove this key (and this comment) once Calf re-measures on its own: https://github.com/MohamedRejeb/Calf/issues/548
    key(LocalWindowInfo.current.containerSize) {
        AdaptiveTopBar(
            title = {
                title?.let { NimbatText(text = it) }
            },
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = containerColor,
                titleContentColor = contentColor,
                navigationIconContentColor = contentColor,
                actionIconContentColor = contentColor
            ),
            iosTitle = title.orEmpty(),
            iosLeadingItems = mappedLeading,
            iosTrailingItems = mappedTrailing,
        )
    }
}

private fun List<NimbatIosBarButtonItem>.toUIKitItems(): List<UIKitUIBarButtonItem> =
    map { it.toUIKitItem() }

private fun NimbatIosBarButtonItem.toUIKitItem(): UIKitUIBarButtonItem {
    val image = sfSymbol?.let { UIKitImage.SystemName(it) }

    return when {
        image != null -> UIKitUIBarButtonItem.image(
            image = image,
            enabled = enabled,
            onClick = onClick
        )

        title != null -> UIKitUIBarButtonItem.title(
            title = title,
            enabled = enabled,
            onClick = onClick
        )

        else -> UIKitUIBarButtonItem.flexibleSpace()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@PreviewLightDark
@Composable
private fun NimbatTopAppBarPreview() {
    NimbatTheme {
        NimbatTopAppBar(
            title = "Home",
            navigationIcon = {
                NimbatIconButton(onClick = {}) {
                    Icon(
                        imageVector = Lucide.ChevronLeft,
                        contentDescription = null
                    )
                }
            },
            actions = {
                NimbatIconButton(onClick = {}) {
                    Icon(
                        imageVector = Lucide.EllipsisVertical,
                        contentDescription = null
                    )
                }
            },
            iosLeadingItems = persistentListOf(
                NimbatIosBarButtonItem(sfSymbol = "chevron.left", onClick = {})
            ),
            iosTrailingItems = persistentListOf(
                NimbatIosBarButtonItem(sfSymbol = "ellipsis.circle", onClick = {})
            )
        )
    }
}
