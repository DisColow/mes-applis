package com.discolow.jeveux.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.discolow.jeveux.data.Backup
import com.discolow.jeveux.data.NotABackup
import com.discolow.jeveux.data.WrongPassword
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.repo
import com.discolow.jeveux.ui.LockState
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Export chiffré à la demande, et restauration. Rien ne part tout seul : c'est toi qui choisis où ranger le fichier. */
@Composable
fun BackupSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Pair<Boolean, Uri>?>(null) } // (export ?, fichier)
    var message by remember { mutableStateOf<String?>(null) }

    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) pending = true to uri
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pending = false to uri
    }

    SectionTitle("Sauvegarde")
    Hint(
        "Un fichier chiffré avec un mot de passe que toi seul connais. Range-le où tu veux (carte SD, ordi, cloud) : " +
            "sans le mot de passe, personne ne peut le lire. Pratique pour changer de téléphone."
    )
    SoftButton("Exporter une sauvegarde chiffrée") {
        LockState.pickingFile = true
        create.launch("je-veux-${LocalDate.ofEpochDay(Days.today())}.jvx")
    }
    SoftButton("Restaurer une sauvegarde") {
        LockState.pickingFile = true
        open.launch(arrayOf("*/*"))
    }
    message?.let { Banner(it, com.discolow.jeveux.ui.theme.Jv.TurquoiseLight) }

    pending?.let { (export, uri) ->
        PasswordDialog(
            export = export,
            onDismiss = { pending = null },
        ) { pw ->
            pending = null
            message = if (export) "Chiffrement en cours…" else "Lecture en cours…"
            scope.launch {
                message = try {
                    if (export) {
                        context.repo.exportBackup(uri, pw)
                        "Sauvegarde enregistrée. Garde bien le mot de passe : on ne peut pas le retrouver."
                    } else {
                        val d = context.repo.importBackup(uri, pw)
                        "Sauvegarde restaurée : ${d.days.size} jours, ${d.ilFauts.size} « il faut », ${d.firsts.size} premières fois."
                    }
                } catch (e: WrongPassword) {
                    e.message
                } catch (e: NotABackup) {
                    e.message
                } catch (e: Exception) {
                    "Ça n'a pas marché (${e.javaClass.simpleName}). Rien n'a été modifié."
                } finally {
                    pw.fill(' ')
                }
            }
        }
    }
}

@Composable
private fun PasswordDialog(export: Boolean, onDismiss: () -> Unit, onDone: (CharArray) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (export) "Choisis un mot de passe" else "Mot de passe de la sauvegarde") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (export) "Au moins ${Backup.MIN_PASSWORD} caractères. Note-le : sans lui, la sauvegarde est illisible, même pour nous."
                    else "Attention : la restauration remplace tout ce qu'il y a dans l'appli maintenant."
                )
                OutlinedTextField(
                    first, { first = it; error = null }, label = { Text("Mot de passe") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                if (export) OutlinedTextField(
                    second, { second = it; error = null }, label = { Text("Encore une fois") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    export && first.length < Backup.MIN_PASSWORD -> "Un peu court. ${Backup.MIN_PASSWORD} caractères minimum."
                    export && first != second -> "Les deux mots de passe ne sont pas pareils."
                    first.isEmpty() -> "Le mot de passe est vide."
                    else -> null
                }
                if (error == null) onDone(first.toCharArray())
            }) { Text(if (export) "Exporter" else "Restaurer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}
