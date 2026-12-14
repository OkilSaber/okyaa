package com.okyaa.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun CreatorsScreen(vm: AppViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val creators by vm.prefs.favoriteCreators.collectAsStateWithLifecycle()
    val sorted = creators.sortedBy { it.lowercase() }

    Column(Modifier.fillMaxSize().background(Term.Bg).safeDrawingPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TermLink(
                "[←]",
                onClick = onBack,
                color = Term.Fg,
                modifier = Modifier.padding(horizontal = 8.dp).semantics { contentDescription = "Retour" },
            )
            Prompt("following --list", Modifier.weight(1f))
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Term.Line)

        if (sorted.isEmpty()) {
            Message("Aucun créateur suivi. Utilisez [☆ suivre] sur la fiche d'une création.")
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(sorted, key = { it }) { name ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpen(name) }.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = Term.Green)) { append("★ ") }
                                append("@$name")
                            },
                            color = Term.Fg,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                        )
                        TermLink(
                            "[x]",
                            onClick = { vm.prefs.toggleCreator(name) },
                            color = Term.Muted,
                            modifier = Modifier.padding(horizontal = 8.dp)
                                .semantics { contentDescription = "Ne plus suivre @$name" },
                        )
                    }
                }
                item {
                    Text(
                        "-- ${sorted.size} créateur${if (sorted.size > 1) "s" else ""} suivi${if (sorted.size > 1) "s" else ""} --",
                        color = Term.Muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}
