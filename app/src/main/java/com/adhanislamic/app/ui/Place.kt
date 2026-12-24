package com.adhanislamic.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.adhanislamic.app.R
import com.adhanislamic.app.data.Language
import com.adhanislamic.app.data.Settings
import com.adhanislamic.app.location.LocationFinder
import com.adhanislamic.core.Wilaya
import com.adhanislamic.core.Wilayas
import java.text.Normalizer
import kotlinx.coroutines.launch

/** Choix du lieu : position du téléphone ou liste des wilayas. */
@Composable
fun PlacePicker(settings: Settings, change: ChangeSettings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searching by remember { mutableStateOf(false) }
    var problem by rememberSaveable { mutableStateOf<Int?>(null) }
    var listOpen by rememberSaveable { mutableStateOf(false) }

    fun locate() {
        scope.launch {
            searching = true
            problem = null
            val place = LocationFinder(context).find()
            searching = false
            if (place == null) {
                problem = R.string.position_failed
            } else {
                change { it.copy(place = place, wilayaCode = null) }
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) locate() else problem = R.string.position_denied
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(settings.placeName(), style = MaterialTheme.typography.headlineSmall)
        Button(
            onClick = {
                val asked = Manifest.permission.ACCESS_COARSE_LOCATION
                val granted = ContextCompat.checkSelfPermission(context, asked) ==
                    PackageManager.PERMISSION_GRANTED
                if (granted) locate() else permission.launch(asked)
            },
            enabled = !searching,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(if (searching) R.string.locating else R.string.use_position)) }
        OutlinedButton(onClick = { listOpen = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.choose_wilaya))
        }
        Help(stringResource(problem ?: R.string.welcome_place_help))
    }

    if (listOpen) {
        WilayaDialog(
            settings.language,
            onDismiss = { listOpen = false },
            onSelect = { wilaya ->
                listOpen = false
                problem = null
                change { it.copy(place = wilaya.place, wilayaCode = wilaya.code) }
            },
        )
    }
}

@Composable
private fun WilayaDialog(language: Language, onDismiss: () -> Unit, onSelect: (Wilaya) -> Unit) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            WilayaList(language, onDismiss, onSelect)
        }
    }
}

@Composable
fun WilayaList(language: Language, onDismiss: () -> Unit, onSelect: (Wilaya) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = remember(query) { searchWilayas(query) }
    Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
        TextButton(onDismiss) { Text(stringResource(R.string.close)) }
        OutlinedTextField(
            query,
            { query = it },
            Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.search_wilaya)) },
            singleLine = true,
        )
        if (matches.isEmpty()) {
            Text(stringResource(R.string.no_wilaya), Modifier.padding(vertical = 16.dp))
        }
        LazyColumn(Modifier.padding(top = 8.dp)) {
            items(matches, key = { it.code }) { wilaya ->
                val name = if (language == Language.ARABIC) wilaya.arabic else wilaya.french
                Text(
                    "${wilaya.code}.  $name",
                    Modifier.fillMaxWidth().clickable { onSelect(wilaya) }.padding(vertical = 14.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

/** Accepte « bejaia » pour « Béjaïa » et « ادرار » pour « أدرار ». */
fun searchWilayas(query: String): List<Wilaya> {
    val wanted = query.simplified()
    if (wanted.isEmpty()) return Wilayas.all
    wanted.toIntOrNull()?.let { code -> return Wilayas.all.filter { it.code == code } }
    return Wilayas.all.filter { wanted in it.french.simplified() || wanted in it.arabic.simplified() }
}

private fun String.simplified(): String = Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "")
    .replace(Regex("['’ -]+"), " ")
