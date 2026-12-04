package com.example.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun SearchPill(
  showMicAction: Boolean,
  onSearchClick: () -> Unit,
  onMicClick: () -> Unit,
  modifier: Modifier = Modifier,
  showLensAction: Boolean = true,
  onLensClick: () -> Unit = {},
) {
  Surface(
    modifier = modifier.fillMaxWidth().height(54.dp).testTag("home_search_pill"),
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
    tonalElevation = 4.dp,
    shadowElevation = 2.dp,
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(28.dp))
          .clickable(onClick = onSearchClick)
          .padding(start = 16.dp, end = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PixelThemedSearchEmblem(modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
          text = stringResource(R.string.home_search_hint),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (showMicAction) {
          IconButton(
            onClick = onMicClick,
            modifier = Modifier.size(48.dp).testTag("search_pill_mic_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Mic,
              contentDescription = stringResource(R.string.cd_voice_search),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (showLensAction) {
          IconButton(
            onClick = onLensClick,
            modifier = Modifier.size(48.dp).testTag("search_pill_lens_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.CenterFocusStrong,
              contentDescription = stringResource(R.string.cd_lens_search),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PixelThemedSearchEmblem(modifier: Modifier = Modifier) {
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  val tertiary = MaterialTheme.colorScheme.tertiary
  val accent = MaterialTheme.colorScheme.error

  Canvas(modifier = modifier) {
    val strokeWidth = size.minDimension * 0.18f
    val inset = strokeWidth / 2f
    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
    val topLeft = Offset(inset, inset)

    drawArc(
      color = primary,
      startAngle = -40f,
      sweepAngle = 105f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )
    drawArc(
      color = secondary,
      startAngle = 70f,
      sweepAngle = 95f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )
    drawArc(
      color = tertiary,
      startAngle = 170f,
      sweepAngle = 95f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )
    drawArc(
      color = accent,
      startAngle = 270f,
      sweepAngle = 45f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )
    drawLine(
      color = primary,
      start = Offset(size.width * 0.54f, size.height * 0.50f),
      end = Offset(size.width * 0.88f, size.height * 0.50f),
      strokeWidth = strokeWidth,
      cap = StrokeCap.Round,
    )
  }
}
