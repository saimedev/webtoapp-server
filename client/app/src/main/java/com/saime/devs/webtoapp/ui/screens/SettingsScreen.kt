package com.saime.devs.webtoapp.ui.screens

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.saime.devs.webtoapp.BuildConfig
import com.saime.devs.webtoapp.ui.SettingsViewModel
import com.saime.devs.webtoapp.ui.theme.Danger
import com.saime.devs.webtoapp.ui.theme.Success
import com.saime.devs.webtoapp.ui.theme.Surface1
import com.saime.devs.webtoapp.ui.theme.TextDim

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: SettingsViewModel, onBack: () -> Unit) {
    val s by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().background(com.saime.devs.webtoapp.ui.theme.W2A.c.bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        ScreenHeader(stringResource(com.saime.devs.webtoapp.R.string.build_server), { vm.save(); onBack() })
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { CompositionLocalProvider(LocalOnCard provides true) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Surface1).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Build server", fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = com.saime.devs.webtoapp.ui.theme.Ink)
                OutlinedTextField(
                    value = s.serverUrl,
                    onValueChange = { v -> vm.edit { it.copy(serverUrl = v) } },
                    label = { Text("Server URL") },
                    placeholder = { Text("http://192.168.1.10:3000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    shape = RoundedCornerShape(16.dp), colors = w2aFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip("Emulator", false, { vm.edit { it.copy(serverUrl = "http://10.0.2.2:3000") } })
                    PillChip("PC on Wi-Fi…", false, { vm.edit { it.copy(serverUrl = "http://192.168.1.") } })
                }
                Text(
                    "On a real phone use your PC's LAN IP (run ipconfig on the PC and look for IPv4 Address), e.g. http://192.168.1.10:3000. " +
                        "Phone and PC must be on the same Wi-Fi, and Windows Firewall must allow port 3000.",
                    color = TextDim, style = MaterialTheme.typography.bodyMedium,
                )
            }

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Surface1).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Access", fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = com.saime.devs.webtoapp.ui.theme.Ink)
                Text("By default this phone registers itself and gets its own private token. Fill these only if your server asks for them.",
                    color = TextDim, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = s.apiKey, onValueChange = { v -> vm.edit { it.copy(apiKey = v) } },
                    label = { Text("Admin API key (optional)") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(16.dp), colors = w2aFieldColors(), modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = s.registrationSecret, onValueChange = { v -> vm.edit { it.copy(registrationSecret = v) } },
                    label = { Text("Registration secret (optional)") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(16.dp), colors = w2aFieldColors(), modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = vm::resetToken) { Text("Forget this phone's token", fontWeight = FontWeight.ExtraBold) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(if (s.saved) "Saved" else "Save", vm::save, Modifier.weight(1f))
                PrimaryButton("Test connection", vm::test, Modifier.weight(1f), loading = s.testing)
            }

            s.health?.let { h ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = Success)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Connected to ${h.name ?: "server"} ${h.version ?: ""}", color = Success)
                        Text(
                            "Workers: ${h.workers ?: 1} · Active builds: ${h.activeBuilds ?: 0} · " +
                                "Android SDK: ${if (h.androidHomeConfigured == true) "set" else "missing"} · JDK: ${if (h.javaHomeConfigured == true) "set" else "PATH"}",
                            color = TextDim, style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            s.error?.let { Text(it, color = Danger) }

            Text("WebToApp Builder ${BuildConfig.VERSION_NAME}", color = TextDim, style = MaterialTheme.typography.bodyMedium)
        } }
    }
}
