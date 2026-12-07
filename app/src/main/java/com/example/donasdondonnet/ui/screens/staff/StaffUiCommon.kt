package com.example.donasdondonnet.ui.screens.staff

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.usecase.StaffRuleException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------------------------------------
// Mensajes (Snackbar)
// ---------------------------------------------------------------------------------------------

/**
 * Mensaje para el Snackbar: un texto de strings.xml o uno que ya viene escrito (del repositorio).
 * Un argumento que sea a su vez un [StaffMessage] se traduce antes de formatear (p. ej. el nombre de un estado).
 */
sealed interface StaffMessage {
    data class Res(@param:StringRes val resId: Int, val args: List<Any> = emptyList()) : StaffMessage
    data class Raw(val text: String) : StaffMessage
}

fun StaffMessage.resolve(context: Context): String = when (this) {
    is StaffMessage.Res -> context.getString(
        resId,
        *args.map { arg -> if (arg is StaffMessage) arg.resolve(context) else arg }.toTypedArray(),
    )
    is StaffMessage.Raw -> text
}

/** Traduce los errores de negocio del Bloque 4 a textos de strings.xml. */
fun Throwable.toStaffMessage(): StaffMessage = when (this) {
    is StaffRuleException.OrderAlreadyFinished -> StaffMessage.Res(R.string.staff_error_order_finished)
    is StaffRuleException.DeliveryEvidenceRequired -> StaffMessage.Res(R.string.staff_error_evidence_required)
    is StaffRuleException.EmployeeProfileMissing -> StaffMessage.Res(R.string.staff_error_profile_missing)
    is StaffRuleException.ProductUnavailable -> StaffMessage.Res(R.string.staff_error_product_unavailable)
    is StaffRuleException.OutOfStock -> StaffMessage.Res(R.string.staff_error_out_of_stock)
    is StaffRuleException.MonthlyLimitReached -> StaffMessage.Res(R.string.staff_error_monthly_limit, listOf(limit))
    is StaffRuleException.PermissionDenied -> StaffMessage.Res(R.string.staff_error_permission_denied)
    is StaffRuleException.InvalidProduct,
    is StaffRuleException.InvalidPromotion,
    -> StaffMessage.Res(R.string.staff_error_invalid_form)

    // Los repositorios ya devuelven mensajes en español (p. ej. "Ya reclamaste tu producto gratis de hoy").
    else -> message?.takeIf { it.isNotBlank() }?.let { StaffMessage.Raw(it) }
        ?: StaffMessage.Res(R.string.staff_generic_error)
}

// ---------------------------------------------------------------------------------------------
// Estados de pedido
// ---------------------------------------------------------------------------------------------

@StringRes
fun OrderStatus.labelRes(): Int = when (this) {
    OrderStatus.PENDING -> R.string.staff_status_pending
    OrderStatus.BAKING -> R.string.staff_status_baking
    OrderStatus.READY -> R.string.staff_status_ready
    OrderStatus.ON_THE_WAY -> R.string.staff_status_on_the_way
    OrderStatus.DELIVERED -> R.string.staff_status_delivered
    OrderStatus.CANCELLED -> R.string.staff_status_cancelled
}

@Composable
private fun OrderStatus.badgeColors(): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (this) {
        OrderStatus.PENDING -> scheme.secondaryContainer to scheme.onSecondaryContainer
        OrderStatus.BAKING -> scheme.primaryContainer to scheme.onPrimaryContainer
        OrderStatus.READY, OrderStatus.ON_THE_WAY -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        OrderStatus.DELIVERED -> scheme.surfaceVariant to scheme.onSurfaceVariant
        OrderStatus.CANCELLED -> scheme.errorContainer to scheme.onErrorContainer
    }
}

@Composable
fun StaffStatusBadge(
    status: OrderStatus,
    modifier: Modifier = Modifier,
) {
    val (container, content) = status.badgeColors()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = container,
        contentColor = content,
    ) {
        Text(
            text = stringResource(status.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Etiqueta pequeña tipo píldora (ej. "Stock bajo", "Oculto"). */
@Composable
fun StaffTag(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Componentes de layout
// ---------------------------------------------------------------------------------------------

/** Encabezado de pantalla al estilo de la app (sin TopAppBar, dentro del LazyColumn). */
@Composable
fun StaffScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = actions,
        )
    }
}

/** Tarjeta blanca con borde suave (mismo estilo que el perfil del cliente). */
@Composable
fun StaffCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun StaffSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier,
    )
}

@Composable
fun StaffEmptyState(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
    )
}

/** Foto del producto (Coil) o ícono de dona si no tiene foto. */
@Composable
fun ProductThumbnail(
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.BakeryDining,
                contentDescription = null,
                modifier = Modifier.size(size * 0.45f),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Formatos
// ---------------------------------------------------------------------------------------------

private val mexicoLocale: Locale = Locale.forLanguageTag("es-MX")

/** "$52.00", igual que Menú y Carrito. */
fun formatPrice(amount: Double): String = "$" + String.format(Locale.US, "%.2f", amount)

fun formatTime(millis: Long): String = SimpleDateFormat("HH:mm", mexicoLocale).format(Date(millis))

/** "7 dic, 10:32" */
fun formatShortDateTime(millis: Long): String = SimpleDateFormat("d MMM, HH:mm", mexicoLocale).format(Date(millis))

/** "7 dic 2025" */
fun formatShortDate(millis: Long): String = SimpleDateFormat("d MMM yyyy", mexicoLocale).format(Date(millis))

/** "lunes 7 de diciembre" */
fun formatLongDay(millis: Long): String = SimpleDateFormat("EEEE d 'de' MMMM", mexicoLocale).format(Date(millis))

/** Fecha local "yyyy-MM-dd" (igual que businessDate y claimDate). */
fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
