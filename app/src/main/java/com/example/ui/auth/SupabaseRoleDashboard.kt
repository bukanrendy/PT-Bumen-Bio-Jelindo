package com.example.ui.auth

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.AppRole
import com.example.data.DEFAULT_LAT
import com.example.data.DEFAULT_LNG
import com.example.data.SupabaseSession
import com.example.data.fetchCurrentLocation
import com.example.data.hasLocationPermission
import com.example.data.reverseGeocodeAddress
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.BumenCard
import com.example.ui.components.LivePickupMap
import com.example.ui.components.MapPin
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError
import kotlinx.coroutines.launch

@Composable
fun SupabaseRoleDashboardScreen(
    session: SupabaseSession,
    onLinkGoogleCloud: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var lat by remember { mutableDoubleStateOf(DEFAULT_LAT) }
    var lng by remember { mutableDoubleStateOf(DEFAULT_LNG) }
    var resolvedAddress by remember { mutableStateOf("Ketuk peta atau tombol GPS untuk menentukan lokasi.") }

    fun refreshGps() {
        scope.launch {
            fetchCurrentLocation(context)?.let { pt ->
                lat = pt.lat
                lng = pt.lng
                resolvedAddress = reverseGeocodeAddress(context, pt.lat, pt.lng)
                    ?: "Koordinat GPS aktif (${String.format("%.4f, %.4f", pt.lat, pt.lng)})"
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) refreshGps()
    }

    LaunchedEffect(Unit) {
        if (context.hasLocationPermission()) refreshGps()
    }

    val roleHeading = when (session.role) {
        AppRole.CUSTOMER -> "Dashboard Pelanggan"
        AppRole.DRIVER -> "Dashboard Driver"
        AppRole.ADMIN -> "Dashboard Admin"
    }
    val roleSummary = when (session.role) {
        AppRole.CUSTOMER -> "Ketuk Google Maps untuk menaruh pin penjemputan minyak jelantah dan cek harga otomatis."
        AppRole.DRIVER -> "Pantau posisi armada secara real-time, navigasi ke titik jemput, dan input hasil timbangan."
        AppRole.ADMIN -> "Pantau seluruh armada aktif, verifikasi penimbangan, dan kelola harga global Bumen Bio Jelindo."
    }

    Scaffold(
        topBar = {
            BrandHeaderBar(
                role = session.role,
                trailing = {
                    IconButton(onClick = onSignOut, modifier = Modifier.testTag("supabase_sign_out_button")) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, "Keluar Supabase", tint = StatusError)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                com.example.ui.components.BumenPromoBannerCard(
                    title = roleHeading,
                    subtitle = "${session.displayName} · ${session.email}",
                    ctaLabel = "GPS Aktif",
                    onCtaClick = {
                        if (context.hasLocationPermission()) refreshGps()
                        else permLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                )
            }

            item {
                BumenCard(borderColor = BioGreen) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CloudDone, null, tint = BioGreen)
                            Spacer(Modifier.width(8.dp))
                            Text("Sesi Supabase Aktif", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(roleSummary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                LivePickupMap(
                    centerLat = lat,
                    centerLng = lng,
                    pins = listOf(
                        MapPin(
                            id = "sb_pin",
                            label = if (session.role == AppRole.DRIVER) "Posisi Driver" else "Titik Jemput",
                            lat = lat,
                            lng = lng,
                            type = if (session.role == AppRole.DRIVER) MapPin.PinType.DRIVER else MapPin.PinType.CUSTOMER
                        )
                    ),
                    height = 240.dp,
                    onRecenter = {
                        if (context.hasLocationPermission()) refreshGps()
                        else permLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onMapClick = { tappedLat, tappedLng ->
                        lat = tappedLat
                        lng = tappedLng
                        scope.launch {
                            resolvedAddress = reverseGeocodeAddress(context, tappedLat, tappedLng)
                                ?: "Pin di ${String.format("%.5f, %.5f", tappedLat, tappedLng)}"
                        }
                    }
                )
            }

            item {
                BumenCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, null, tint = BioGreen)
                            Spacer(Modifier.width(6.dp))
                            Text("Lokasi Terpilih Otomatis", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(resolvedAddress, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            String.format("Koordinat: %.5f, %.5f", lat, lng),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                color = BrandNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (AppConfig.isMapsConfigured) BioGreenLight else OilGoldLight
                ) {
                    Text(
                        text = if (AppConfig.isMapsConfigured) {
                            "Google Maps SDK aktif menggunakan MAPS_API_KEY dari Secrets."
                        } else {
                            "Tambahkan MAPS_API_KEY di panel Secrets AI Studio untuk mengaktifkan peta interaktif Google Maps penuh."
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (AppConfig.isMapsConfigured) BioGreen else OilGoldDeep
                        )
                    )
                }
            }

            item {
                com.example.ui.components.EmeraldArrowPillButton(
                    text = "Buka Order Real-Time",
                    fillWidth = true,
                    onClick = onLinkGoogleCloud,
                    modifier = Modifier.testTag("link_google_cloud_button")
                )
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, StatusError)
                ) {
                    Text("Keluar Sesi Supabase", color = StatusError)
                }
            }
        }
    }
}
