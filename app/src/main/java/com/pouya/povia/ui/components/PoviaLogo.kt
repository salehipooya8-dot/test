
package com.pouya.povia.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pouya.povia.R

@Composable
fun PoviaLogo(
    modifier: Modifier = Modifier,
    size: Dp = 190.dp,
    active: Boolean = false
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.povia_emblem),
            contentDescription = "POVIA Logo",
            modifier = Modifier.size(size)
        )
    }
}
