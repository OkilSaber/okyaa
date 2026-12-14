package com.okyaa.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okyaa.client.data.Creation
import com.okyaa.client.data.Query

private val Sorts = listOf(
    "id" to "récents",
    "seeders" to "seeders",
    "downloads" to "téléchargés",
    "size" to "taille",
)

/** The shell command the current query stands for: search "lofi" --user mira --sort seeders */
private fun commandFor(q: Query): String = buildString {
    append("search")
    if (q.text.isNotBlank()) append(" \"${q.text.trim()}\"")
    q.user?.let { append(" --user $it") }
    q.subCategory?.let { append(" --cat ${q.category}/$it") }
    append(" --sort ${q.sort}")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(vm: AppViewModel, onOpen: (String) -> Unit, onCreators: () -> Unit) {
    val state by vm.list.collectAsStateWithLifecycle()
    val favorites by vm.prefs.favorites.collectAsStateWithLifecycle()
    val followed by vm.prefs.favoriteCreators.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf(state.query.text) }
    LaunchedEffect(state.query.text) { text = state.query.text }
    var sortMenu by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()

    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 5
        }
    }
    LaunchedEffect(nearEnd, state.items.size) {
        if (nearEnd && state.items.isNotEmpty() && state.error == null) vm.loadMore()
    }

    fun submit() {
        focus.clearFocus()
        if (text.trim().startsWith("@")) creatorCandidate(text)?.let { vm.filterByUser(it) }
        else vm.setQuery(state.query.copy(text = text))
    }

    Column(Modifier.fillMaxSize().background(Term.Bg).safeDrawingPadding()) {
        // Header: the prompt, then the actions.
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Prompt(commandFor(state.query), Modifier.weight(1f))
            val user = state.query.user
            if (user != null) {
                TermLink(
                    if (user in followed) "[★]" else "[☆]",
                    onClick = { vm.prefs.toggleCreator(user) },
                    color = if (user in followed) Term.Green else Term.Fg,
                    modifier = Modifier.padding(horizontal = 6.dp)
                        .semantics { contentDescription = if (user in followed) "Ne plus suivre @$user" else "Suivre @$user" },
                )
            } else {
                TermLink(
                    "[@]",
                    onClick = onCreators,
                    color = Term.Fg,
                    modifier = Modifier.padding(horizontal = 6.dp).semantics { contentDescription = "Créateurs suivis" },
                )
            }
            Box {
                TermLink(
                    "[tri]",
                    onClick = { sortMenu = true },
                    color = Term.Fg,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                DropdownMenu(
                    expanded = sortMenu,
                    onDismissRequest = { sortMenu = false },
                    containerColor = Term.Panel,
                ) {
                    Sorts.forEach { (key, label) ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    (if (state.query.sort == key) "› " else "  ") + "--sort $key  ($label)",
                                    color = if (state.query.sort == key) Term.Green else Term.Fg,
                                    fontSize = 13.sp,
                                )
                            },
                            onClick = {
                                sortMenu = false
                                vm.setQuery(state.query.copy(sort = key, order = "desc"))
                            },
                        )
                    }
                }
            }
        }

        // Input line.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                .border(1.dp, Term.Line, RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("> ", color = Term.Green, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) {
                    Text("titre ou @créateur", color = Term.Muted, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Term.Fg, fontFamily = FontFamily.Monospace, fontSize = 14.sp),
                    cursorBrush = SolidColor(Term.Green),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Rechercher" },
                )
            }
            if (text.isNotEmpty()) {
                TermLink(
                    "[x]",
                    onClick = { text = ""; vm.setQuery(state.query.copy(text = "")) },
                    color = Term.Muted,
                    modifier = Modifier.padding(start = 8.dp).semantics { contentDescription = "Effacer la recherche" },
                )
            }
        }

        state.query.user?.let { user ->
            Text(
                buildAnnotatedString {
                    append("--user @$user ")
                    withStyle(SpanStyle(color = Term.Muted)) { append("[x] retirer") }
                },
                color = Term.Blue,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp).clickable { vm.filterByUser(null) }.padding(vertical = 4.dp),
            )
        }

        // Filters.
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                FilterTag("tout", state.query.subCategory == null) {
                    vm.setQuery(state.query.copy(category = null, subCategory = null))
                }
            }
            items(SubCategories) { sub ->
                FilterTag(sub.label, state.query.category == sub.category && state.query.subCategory == sub.key) {
                    vm.setQuery(state.query.copy(category = sub.category, subCategory = sub.key))
                }
            }
        }

        // Column headers.
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp)) {
            Text("TITRE", color = Term.Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("TAILLE", color = Term.Muted, fontSize = 11.sp, textAlign = TextAlign.End, modifier = Modifier.width(52.dp))
            Text("S/L", color = Term.Muted, fontSize = 11.sp, textAlign = TextAlign.End, modifier = Modifier.width(64.dp))
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Term.Line)

        PullToRefreshBox(
            isRefreshing = false,
            onRefresh = vm::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.items.isEmpty() && state.loading ->
                    TermLoading(modifier = Modifier.padding(16.dp))
                state.items.isEmpty() && state.error != null ->
                    Message(state.error!!, action = "réessayer", onAction = vm::refresh)
                state.items.isEmpty() && state.endReached -> {
                    val creator = creatorCandidate(state.query.text).takeIf { state.query.user == null }
                    Message(
                        if (state.query.text.isBlank()) "0 résultat."
                        else "0 titre ne contient « ${state.query.text} ».",
                        action = creator?.let { "voir @$it" },
                        onAction = { creator?.let { vm.filterByUser(it) } },
                    )
                }
                else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    val creator = creatorCandidate(state.query.text).takeIf { state.query.user == null }
                    if (creator != null) {
                        item(key = "creator-suggestion") {
                            Text(
                                buildAnnotatedString {
                                    withStyle(SpanStyle(color = Term.Muted)) { append("→ ") }
                                    append("search --user @$creator")
                                },
                                color = Term.Blue,
                                fontSize = 13.sp,
                                modifier = Modifier.fillMaxWidth().clickable { vm.filterByUser(creator) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Term.Line)
                        }
                    }
                    items(state.items, key = { it.id }) { c ->
                        CreationRow(c, isFavorite = c.id in favorites, onClick = { onOpen(c.id) })
                    }
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp)) {
                            when {
                                state.loading -> TermLoading("page ${state.page + 1}")
                                state.error != null -> KeyButton("r", "charger la suite", vm::loadMore)
                                state.endReached -> Text(
                                    "-- fin · ${state.items.size} résultats --",
                                    color = Term.Muted,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterTag(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) Term.Green else Term.Muted,
        fontSize = 12.sp,
        maxLines = 1,
        modifier = Modifier
            .border(1.dp, if (selected) Term.Green else Term.Line, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

/** A search that could be a creator's name: one word, with or without a leading @. */
private fun creatorCandidate(text: String): String? =
    text.trim().removePrefix("@").trim().takeIf { it.isNotEmpty() && it.none(Char::isWhitespace) }

@Composable
private fun CreationRow(c: Creation, isFavorite: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                (if (isFavorite) "★ " else "") + c.title,
                color = Term.Fg,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            c.time?.let { Text(it, color = Term.Muted, fontSize = 11.sp, maxLines = 1) }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            compactSize(c.size),
            color = Term.Fg,
            fontSize = 12.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.width(44.dp),
        )
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = healthColor(c.seeders, c.leechers))) { append("${c.seeders ?: "-"}") }
                withStyle(SpanStyle(color = Term.Muted)) { append("/${c.leechers ?: "-"}") }
            },
            fontSize = 12.sp,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(64.dp),
        )
    }
}
