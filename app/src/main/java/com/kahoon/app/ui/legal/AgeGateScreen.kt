package com.kahoon.app.ui.legal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kahoon.app.R

private val GateInk = Color(0xFF120B1C)
private val GateBody = Color(0xFFE4DFF1)
private val GatePrivacy = Color(0xFFE3D3FF)

/**
 * One-time age confirmation, shown before the catalogue is reachable.
 * Deliberately simple: no pre-ticked boxes, no "skip" trap, and the decline path exits the app
 * instead of nagging. The answer is stored locally in DataStore.
 *
 * The look is a cinematic poster mosaic under a layered scrim, matching Kahoon's liquid-glass identity.
 */
@Composable
fun AgeGateScreen(onConfirm: () -> Unit, onExit: () -> Unit) {
    var showPrivacy by remember { mutableStateOf(false) }
    val legalRes = legalResources()

    Box(Modifier.fillMaxSize().background(Color(0xFF0A0810))) {
        PosterMosaic(Modifier.matchParentSize())
        GateScrim(Modifier.matchParentSize())

        Column(
            Modifier
                .align(Alignment.Center)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 26.dp, vertical = 34.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Kahoon",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFC9BDF0))),
                ),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.mine_age_before),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                color = Color(0xFFE7C9FF),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.mine_age_body),
                style = MaterialTheme.typography.bodyMedium,
                color = GateBody,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = GateInk),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                Text(
                    stringResource(R.string.mine_age_confirm),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
            OutlinedButton(
                onClick = onExit,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(percent = 50),
                border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            ) {
                Text(
                    stringResource(R.string.mine_age_exit),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
            }
            TextButton(onClick = { showPrivacy = true }) {
                Text(stringResource(R.string.mine_age_read_privacy), color = GatePrivacy)
            }
        }
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text(stringResource(R.string.mine_close)) } },
            title = { Text(stringResource(R.string.mine_privacy_policy)) },
            text = {
                LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(LegalText.privacy(legalRes).split("\n\n")) { paragraph ->
                        Text(
                            paragraph,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
            },
        )
    }
}

/** Three poster columns filling the screen; a new first page of the age gate always opens at the top. */
@Composable
private fun PosterMosaic(modifier: Modifier) {
    val posters = listOf(
        R.drawable.agegate_1, R.drawable.agegate_2, R.drawable.agegate_3,
        R.drawable.agegate_4, R.drawable.agegate_5, R.drawable.agegate_6,
        R.drawable.agegate_7, R.drawable.agegate_8, R.drawable.agegate_9,
    )
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(3) { col ->
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                repeat(4) { rowIndex ->
                    val poster = posters[(col * 4 + rowIndex) % posters.size]
                    Image(
                        painter = painterResource(poster),
                        contentDescription = null,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }
    }
}

/** Radial vignette plus top/bottom fades so the text always stays readable over the poster grid. */
@Composable
private fun GateScrim(modifier: Modifier) {
    Box(
        modifier
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xE008060C),
                        0.26f to Color(0x0008060C),
                        0.62f to Color(0x0008060C),
                        1.0f to Color(0xF708060C),
                    ),
                ),
            )
            .background(
                Brush.radialGradient(listOf(Color(0x5908060C), Color(0xA608060C))),
            ),
    )
}