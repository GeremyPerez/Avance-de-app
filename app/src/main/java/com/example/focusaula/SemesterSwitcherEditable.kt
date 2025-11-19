package com.example.focusaula

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SemesterSwitcherEditable(
    current: String,
    all: List<String>,
    onNew: (String) -> Unit,
    onPick: (String) -> Unit,
    onDelete: (String) -> Unit,
    onRename: (String, String) -> Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }

    Row(verticalAlignment = Alignment.CenterVertically) {
        AssistChip(
            label = { Text(current) },
            onClick = { expanded = true }
        )
    }

    var toDelete by remember { mutableStateOf<String?>(null) }

    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        all.forEach { s: String ->
            if (editing == s) {
                Column(Modifier.padding(8.dp)) {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        label = { Text("Renombrar semestre") }
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            enabled = renameText.isNotBlank(),
                            onClick = {
                                val ok = onRename(s, renameText.trim())
                                if (ok) {
                                    editing = null
                                    renameText = ""
                                }
                            }
                        ) { Text("Guardar") }
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { editing = null; renameText = "" }) { Text("Cancelar") }
                    }
                }
            } else {
                DropdownMenuItem(
                    text = { Text(s) },
                    onClick = { onPick(s); expanded = false },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { editing = s; renameText = s }) {
                                Icon(Icons.Default.Edit, contentDescription = "Renombrar semestre")
                            }
                            IconButton(onClick = { toDelete = s }) {
                                Icon(Icons.Default.Delete, contentDescription = "Borrar semestre")
                            }
                        }
                    }
                )
            }
        }
        Divider()
        Column(Modifier.padding(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                label = { Text("Nuevo semestre") }
            )
            Spacer(Modifier.height(6.dp))
            Button(
                enabled = input.isNotBlank(),
                onClick = {
                    onNew(input.trim())
                    input = ""
                    expanded = false
                }
            ) { Text("Crear y usar") }
        }
    }

    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Eliminar semestre") },
            text = { Text("¿Seguro que quieres eliminar el semestre '${toDelete}'?") },
            confirmButton = {
                TextButton(onClick = {
                    toDelete?.let { onDelete(it) }
                    toDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } }
        )
    }
}
