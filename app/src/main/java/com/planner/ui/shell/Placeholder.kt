package com.planner.ui.shell

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.GroupBox

/** Temporary content for tabs whose feature arrives in a later phase. */
@Composable
fun PlaceholderScreen(title: String, icon: ImageVector, heading: String, body: String) {
    ScreenWindow(title = title, icon = icon) {
        Column(Modifier.padding(16.dp)) {
            GroupBox(heading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(icon, contentDescription = null, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(body, style = AeroTheme.typography.body.copy(color = AeroTheme.colors.textSecondary))
                }
            }
        }
    }
}
