package com.aircargo.mobile.ui.gallery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aircargo.mobile.R
import com.aircargo.mobile.ui.components.AppTopBar
import com.aircargo.mobile.ui.components.BusinessStatus
import com.aircargo.mobile.ui.components.CapacityBar
import com.aircargo.mobile.ui.components.ConfirmSheet
import com.aircargo.mobile.ui.components.EmptyState
import com.aircargo.mobile.ui.components.ErrorState
import com.aircargo.mobile.ui.components.FieldRow
import com.aircargo.mobile.ui.components.LoadingState
import com.aircargo.mobile.ui.components.NumericField
import com.aircargo.mobile.ui.components.OfflineBanner
import com.aircargo.mobile.ui.components.SectionCard
import com.aircargo.mobile.ui.components.SelectField
import com.aircargo.mobile.ui.components.SignaturePad
import com.aircargo.mobile.ui.components.StatusCatalog
import com.aircargo.mobile.ui.components.StatusChip
import com.aircargo.mobile.ui.components.StepIndicator
import com.aircargo.mobile.ui.components.SyncBadge
import com.aircargo.mobile.ui.components.syncStatusFor
import com.aircargo.mobile.ui.theme.AirCargoTheme
import com.aircargo.mobile.ui.theme.AirCargoTones
import com.aircargo.mobile.ui.theme.AirCargoTypeScale
import com.aircargo.mobile.ui.theme.Contrast
import com.aircargo.mobile.ui.theme.Dimens
import com.aircargo.mobile.ui.theme.LocalAirCargoDark
import java.util.Locale

/**
 * Galería del design system (solo build de debug).
 *
 * Se abre con su propio icono en el lanzador o por adb:
 *   adb shell am start -n com.aircargo.mobile/.ui.gallery.GalleryActivity
 *
 * Muestra los 15 componentes y la matriz completa de estados de negocio en
 * claro y oscuro, y calcula en vivo el contraste WCAG de cada par texto/fondo:
 * es la evidencia del DoD de F02, sin depender de mirar píxeles a ojo.
 */
class GalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DesignSystemGallery() }
    }
}

@Composable
fun DesignSystemGallery() {
    var dark by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var numeric by remember { mutableStateOf("1 250".replace(" ", "")) }
    var signatureEmpty by remember { mutableStateOf(true) }

    AirCargoTheme(darkTheme = dark) {
        val sampleSites = listOf("SDQ · Santo Domingo", "STI · Santiago", "MIA · Miami")
        var site by remember { mutableStateOf(sampleSites.first()) }

        Scaffold(
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.gallery_title),
                    subtitle = stringResource(R.string.gallery_subtitle),
                    isOffline = true,
                    actions = {
                        Text(
                            text = if (dark) "Oscuro" else "Claro",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = Dimens.space8),
                        )
                        Switch(checked = dark, onCheckedChange = { dark = it })
                    },
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(padding)
                    .padding(horizontal = Dimens.screenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.space16),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = Dimens.space16),
            ) {
                item { OfflineBanner() }

                item {
                    SectionCard(title = "Tokens de color") {
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                            Swatch("primary", MaterialTheme.colorScheme.primary)
                            Swatch("secondary", MaterialTheme.colorScheme.secondary)
                            Swatch("tertiary", MaterialTheme.colorScheme.tertiary)
                            Swatch("error", MaterialTheme.colorScheme.error)
                            Swatch("surface", MaterialTheme.colorScheme.surface)
                        }
                    }
                }

                item {
                    SectionCard(title = "Tipografía") {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                            Text("headlineSmall · 22/30", style = MaterialTheme.typography.headlineSmall)
                            Text("titleMedium · 16/22", style = MaterialTheme.typography.titleMedium)
                            Text("bodyLarge · 16/24", style = MaterialTheme.typography.bodyLarge)
                            Text("bodyMedium · 14/20", style = MaterialTheme.typography.bodyMedium)
                            Text("labelMedium · 12/16", style = MaterialTheme.typography.labelMedium)
                            Text("dataLarge · 24/30", style = AirCargoTypeScale.dataLarge)
                            Text("dataMedium · 15/20", style = AirCargoTypeScale.dataMedium)
                        }
                    }
                }

                item {
                    SectionCard(title = "AppTopBar", subtitle = "Se muestra arriba de esta galería") {
                        Text(
                            "Título + subtítulo + acción + marca de offline",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                item {
                    SectionCard(title = "SectionCard / FieldRow") {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                            FieldRow("MAWB", "406-05912981", emphasized = true)
                            FieldRow("Piezas", "12 de 14", supporting = "2 pendientes de recibir")
                            FieldRow("Vuelo", "UPS 0403 · SDQ → MIA")
                        }
                    }
                }

                item {
                    SectionCard(title = "NumericField / SelectField") {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.fieldGap)) {
                            NumericField(
                                label = "Peso bruto",
                                value = numeric,
                                onValueChange = { numeric = it },
                                unit = "lb",
                            )
                            NumericField(
                                label = "Tara",
                                value = "140",
                                onValueChange = {},
                                unit = "lb",
                                supportingText = "Tomada de la configuración de la aerolínea",
                            )
                            SelectField(
                                label = "Sitio",
                                options = sampleSites,
                                selected = site,
                                onSelect = { site = it },
                                optionLabel = { it },
                            )
                        }
                    }
                }

                item {
                    SectionCard(title = "CapacityBar") {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                            CapacityBar("Volumen ULD", used = 6f, total = 10f, unit = "m³")
                            CapacityBar("Payload del vuelo", used = 92f, total = 100f, unit = "k lb")
                            CapacityBar("Piezas", used = 12f, total = 10f, unit = "pcs")
                        }
                    }
                }

                item {
                    SectionCard(title = "StepIndicator") {
                        StepIndicator(
                            steps = listOf("ULD", "Sello", "MAWB", "Cerrar"),
                            currentIndex = 2,
                        )
                    }
                }

                item {
                    SectionCard(title = "SyncBadge") {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                            SyncBadge(status = syncStatusFor(3, 0, 0, 0), count = 3)
                            SyncBadge(status = syncStatusFor(0, 1, 0, 0), count = 1)
                            SyncBadge(status = syncStatusFor(0, 0, 2, 0), count = 2)
                            SyncBadge(status = syncStatusFor(0, 0, 0, 1), count = 1)
                            SyncBadge(status = BusinessStatus.SYNC_SYNCED, count = 0)
                        }
                    }
                }

                item {
                    SectionCard(title = "StatusChip · familias") {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                            StatusFamilyRow("ULD", com.aircargo.mobile.ui.components.StatusFamily.ULD)
                            StatusFamilyRow("MAWB", com.aircargo.mobile.ui.components.StatusFamily.MAWB)
                            StatusFamilyRow("Recibo", com.aircargo.mobile.ui.components.StatusFamily.RECEIPT)
                            StatusFamilyRow("Cola", com.aircargo.mobile.ui.components.StatusFamily.SYNC)
                        }
                    }
                }

                item {
                    SectionCard(
                        title = "Contraste AA medido",
                        subtitle = "Ratio real por par texto/fondo del tono de cada estado",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                            AirCargoTones.let { tones ->
                                listOf(
                                    "Neutral" to tones.Neutral,
                                    "Positive" to tones.Positive,
                                    "Warning" to tones.Warning,
                                    "Info" to tones.Info,
                                    "Accent" to tones.Accent,
                                    "Critical" to tones.Critical,
                                ).forEach { (name, tone) ->
                                    ContrastRow(name, tone)
                                }
                            }
                        }
                    }
                }

                item {
                    SectionCard(title = "EmptyState / LoadingState / ErrorState") {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space16)) {
                            EmptyState(
                                title = "Sin ULDs en este vuelo",
                                description = "Arma el primero desde el escáner o el formulario.",
                            )
                            LoadingState("Consultando el vuelo…", detail = "GET /api/flights/list")
                            ErrorState(
                                title = "No se pudo cargar",
                                message = "Timeout al contactar el gateway.",
                                retryLabel = "Reintentar",
                                onRetry = {},
                            )
                        }
                    }
                }

                item {
                    SectionCard(title = "SignaturePad (esqueleto)") {
                        SignaturePad(
                            label = "Firma del muelle",
                            onSignedChange = { signatureEmpty = !it },
                        )
                        Text(
                            text = if (signatureEmpty) "vacío" else "firmado",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }

                item {
                    SectionCard(title = "ConfirmSheet") {
                        Button(onClick = { showConfirm = true }) { Text("Abrir hoja de confirmación") }
                    }
                }

                item { Box(Modifier.height(Dimens.space24)) }
            }
        }

        ConfirmSheet(
            visible = showConfirm,
            title = "Cerrar el vuelo 0403",
            message = "Los ULDs se liberarán al pool y el manifiesto quedará bloqueado.",
            confirmLabel = "Cerrar vuelo",
            onConfirm = { showConfirm = false },
            onDismiss = { showConfirm = false },
            destructive = true,
        )
    }
}

@Composable
private fun StatusFamilyRow(label: String, family: com.aircargo.mobile.ui.components.StatusFamily) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            StatusCatalog.byFamily(family).forEach { status ->
                StatusChip(status = status, compact = true)
            }
        }
    }
}

@Composable
private fun ContrastRow(name: String, tone: com.aircargo.mobile.ui.theme.StatusTone) {
    val dark = LocalAirCargoDark.current
    val ratio = Contrast.ratio(tone.contentFor(dark), tone.containerFor(dark))
    val passes = ratio >= Contrast.AA_NORMAL
    Surface(color = tone.containerFor(dark), shape = MaterialTheme.shapes.small) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.space8, vertical = Dimens.space4),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, style = MaterialTheme.typography.labelMedium, color = tone.contentFor(dark))
            Text(
                text = String.format(Locale.US, "%.2f:1 %s", ratio, if (passes) "AA ✓" else "falla"),
                style = AirCargoTypeScale.dataMedium,
                color = tone.contentFor(dark),
            )
        }
    }
}

@Composable
private fun Swatch(label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(color, CircleShape),
        )
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
