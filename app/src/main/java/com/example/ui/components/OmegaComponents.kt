package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import com.example.ui.theme.OmegaCardBorder
import com.example.ui.theme.OmegaSurface
import com.example.ui.theme.OmegaTealDark
import com.example.ui.theme.OmegaTealSoft
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.ui.theme.PaymentPaidBg
import com.example.ui.theme.PaymentPaidText
import com.example.ui.theme.PaymentPartialBg
import com.example.ui.theme.PaymentPartialText
import com.example.ui.theme.PaymentUnpaidBg
import com.example.ui.theme.PaymentUnpaidText
import com.example.ui.theme.StatusPickedUpBg
import com.example.ui.theme.StatusPickedUpText
import com.example.ui.theme.StatusProcessingBg
import com.example.ui.theme.StatusProcessingText
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.StatusReadyText
import com.example.ui.theme.StatusReceivedBg
import com.example.ui.theme.StatusReceivedText

@Composable
fun OrderStatusPill(status: OrderStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        OrderStatus.RECEIVED -> StatusReceivedBg to StatusReceivedText
        OrderStatus.PROCESSING -> StatusProcessingBg to StatusProcessingText
        OrderStatus.READY -> StatusReadyBg to StatusReadyText
        OrderStatus.PICKED_UP -> StatusPickedUpBg to StatusPickedUpText
    }
    StatusBadge(text = status.label, backgroundColor = bg, textColor = fg, modifier = modifier)
}

@Composable
fun PaymentStatusPill(status: PaymentStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        PaymentStatus.UNPAID -> PaymentUnpaidBg to PaymentUnpaidText
        PaymentStatus.PARTIAL -> PaymentPartialBg to PaymentPartialText
        PaymentStatus.PAID -> PaymentPaidBg to PaymentPaidText
    }
    StatusBadge(text = status.label, backgroundColor = bg, textColor = fg, modifier = modifier)
}

@Composable
fun StatusBadge(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
fun SummaryMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    containerColor: Color = OmegaTealSoft,
    valueColor: Color = OmegaTextPrimary,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = OmegaTealDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun OutlinedOmegaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val cardModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(16.dp),
        color = OmegaSurface,
        border = BorderStroke(1.dp, OmegaCardBorder),
    ) {
        content()
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    OutlinedOmegaCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OmegaTextSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(36.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = OmegaTextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = OmegaTextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
