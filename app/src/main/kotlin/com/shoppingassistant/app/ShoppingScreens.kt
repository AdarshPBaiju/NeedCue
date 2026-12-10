package com.shoppingassistant.app

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

@Composable
internal fun HomePage(
    data: ShoppingSnapshot,
    account: AuthAccount?,
    isLoading: Boolean,
    reduceMotion: Boolean,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onQuickAdd: () -> Unit,
    onLists: () -> Unit,
    onShop: () -> Unit,
    onOpenList: (Long) -> Unit,
    onToggle: (ShoppingItem, Boolean) -> Unit,
    onPartial: (ShoppingItem) -> Unit,
    onRequestDeleteItem: (ShoppingItem) -> Unit,
) {
    val pending = remember(data.items) { data.items.filterNot { it.purchased } }
    val sortedPending = remember(pending) { pending.sortedByDescending { it.isPartial }.take(8) }
    val itemsByList = remember(data.items) { data.items.groupBy { it.listId } }
    val partialCount = remember(pending) { pending.count { it.isPartial } }
    val firstName = account?.name?.substringBefore(' ')?.trim()?.takeIf { it.isNotBlank() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "home-header", contentType = "header") {
            val summary = when (pending.size) {
                0 -> "Everything on your lists is picked up"
                1 -> "1 item left across ${data.lists.size} lists"
                else -> buildString {
                    append("${pending.size} items left across ${data.lists.size} lists")
                    if (partialCount > 0) append(" ($partialCount partial)")
                }
            }
            ScrollablePageHeader(
                title = firstName ?: greeting(),
                eyebrow = if (firstName != null) greeting() else null,
                subtitle = summary,
                accent = accent,
                font = font,
                weight = weight,
                pillSlotWidth = 128.dp,
            )
        }

        item(key = "home-actions", contentType = "actions") {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(accent)
                        .clickable(onClick = onQuickAdd)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = onAccent(accent), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    TextLabel("Quick add", 14.sp, onAccent(accent), FontWeight.SemiBold, font = font, maxLines = 1)
                }
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Card)
                        .border(1.dp, Outline, RoundedCornerShape(18.dp))
                        .clickable(onClick = onShop)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Storefront, null, tint = accent, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    TextLabel("Smart shop", 14.sp, Ink, FontWeight.SemiBold, font = font, maxLines = 1)
                }
            }
        }

        item(key = "home-lists-title", contentType = "section") { SectionTitle("Lists", "See all", font, weight, accent, onLists) }
        if (isLoading) {
            items(2, key = { "home-list-skel-$it" }, contentType = { "skeleton" }) {
                ListCardSkeleton(reduceMotion)
            }
        } else if (data.lists.isEmpty()) {
            item(key = "home-lists-empty", contentType = "empty") { EmptyCard("No lists yet", "Create a list or drop an item into Quick Inbox.", accent, font, "Add item", onQuickAdd) }
        } else {
            items(data.lists.take(3), key = { "list-${it.id}" }, contentType = { "list" }) { list ->
                ListCard(list, itemsByList[list.id].orEmpty(), accent, font, weight) { onOpenList(list.id) }
            }
        }

        item(key = "home-items-title", contentType = "section") { SectionTitle("To pick up", "Shop view", font, weight, accent, onShop) }
        if (isLoading) {
            items(4, key = { "home-item-skel-$it" }, contentType = { "skeleton" }) {
                ItemCardSkeleton(reduceMotion)
            }
        } else if (pending.isEmpty()) {
            item(key = "home-items-empty", contentType = "empty") { EmptyCard("All caught up", "Checked items clear from here automatically.", accent, font) }
        } else {
            items(sortedPending, key = { "home-item-${it.id}" }, contentType = { "item" }) { item ->
                ItemCard(
                    item = item,
                    accent = accent,
                    font = font,
                    onToggle = { onToggle(item, it) },
                    onPartial = { onPartial(item) },
                    onDelete = { onRequestDeleteItem(item) },
                )
            }
        }
    }
}

@Composable
internal fun ListsPage(
    data: ShoppingSnapshot,
    isLoading: Boolean,
    appearance: Appearance,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onQuickAdd: () -> Unit,
    onNewList: (String) -> Unit,
    onOpenList: (Long) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var newListOpen by rememberSaveable { mutableStateOf(false) }

    val itemsByList = remember(data.items) { data.items.groupBy { it.listId } }
    val filtered = remember(data.lists, query) { data.lists.filter { it.name.contains(query, ignoreCase = true) } }
    val pendingCount = remember(data.items) { data.items.count { !it.purchased } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "lists-header", contentType = "header") {
            ScrollablePageHeader(
                title = "Lists",
                subtitle = "${data.lists.size} lists, $pendingCount items to pick up",
                accent = accent,
                font = font,
                weight = weight,
                pillSlotWidth = 88.dp,
            )
        }
        item(key = "lists-search", contentType = "search") {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    SearchField(query, { query = it }, "Filter lists", accent, font)
                }
                SmallActionChip(Icons.Rounded.Add, "New", accent, font) { newListOpen = true }
            }
        }
        if (isLoading) {
            items(4, key = { "lists-skel-$it" }, contentType = { "skeleton" }) {
                ListCardSkeleton(appearance.reduceMotion)
            }
        } else if (filtered.isEmpty()) {
            item(key = "lists-empty", contentType = "empty") {
                EmptyCard(
                    title = if (query.isBlank()) "No lists yet" else "No matching lists",
                    detail = if (query.isBlank()) "Create your first shopping list to organize trips." else "Try another search term or create a new list.",
                    accent = accent,
                    font = font,
                    actionLabel = "New list",
                    onAction = { newListOpen = true },
                )
            }
        } else {
            items(filtered, key = { "lists-page-${it.id}" }, contentType = { "list" }) { list ->
                ListCard(list, itemsByList[list.id].orEmpty(), accent, font, weight) { onOpenList(list.id) }
            }
        }
        item(key = "lists-add-btn", contentType = "button") {
            Spacer(Modifier.height(2.dp))
            AccentButton("Add item", accent, font, Modifier.fillMaxWidth(), onClick = onQuickAdd)
        }
    }

    if (newListOpen) {
        NameEntryLayer("New shopping list", "List name", appearance, accent, font, onDismiss = { newListOpen = false }) {
            onNewList(it)
            newListOpen = false
        }
    }
}

@Composable
internal fun ListDetailPage(
    data: ShoppingSnapshot,
    listId: Long?,
    isLoading: Boolean,
    reduceMotion: Boolean,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onAdd: () -> Unit,
    onToggle: (ShoppingItem, Boolean) -> Unit,
    onPartial: (ShoppingItem) -> Unit,
    onRequestDeleteItem: (ShoppingItem) -> Unit,
    onRequestDeleteList: (ShoppingList) -> Unit,
) {
    val list = data.lists.firstOrNull { it.id == listId }
    val listItems = data.items.filter { it.listId == listId }
    val total = listItems.size
    val done = listItems.count { it.purchased }
    val partialCount = listItems.count { it.isPartial }
    val targetProgress = if (total == 0) 0f else listItems.sumOf { it.progressFraction.toDouble() }.toFloat() / total
    val animatedProgress by animateFloatAsState(targetProgress, tween(320), label = "list-progress")

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            val statusText = when {
                total == 0 -> "No items yet"
                partialCount > 0 -> "$done of $total picked up ($partialCount partial)"
                else -> "$done of $total picked up"
            }
            SubPageHeader(
                title = if (list?.inbox == true) "Quick Inbox" else list?.name ?: "Shopping list",
                subtitle = statusText,
                font = font,
                weight = weight,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (list != null && !list.inbox) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Card)
                                    .border(1.dp, Outline, CircleShape)
                                    .clickable { onRequestDeleteList(list) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete list", tint = Color(0xFFE55353), modifier = Modifier.size(20.dp))
                            }
                        }
                        SmallActionChip(Icons.Rounded.Add, "Add", accent, font, onAdd)
                    }
                },
            )
        }

        item {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(CardRaised)) {
                Box(
                    Modifier
                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (total == 0) Outline else accent),
                )
            }
        }

        if (isLoading) {
            items(5, key = { "detail-skel-$it" }, contentType = { "skeleton" }) {
                ItemCardSkeleton(reduceMotion)
            }
        } else if (listItems.isEmpty()) {
            item { EmptyCard("Nothing in this list", "Add an item now; quantity and category are optional.", accent, font, "Add item", onAdd) }
        } else {
            items(listItems, key = { "detail-${it.id}" }) { item ->
                ItemCard(
                    item,
                    accent,
                    font,
                    onToggle = { onToggle(item, it) },
                    onPartial = { onPartial(item) },
                    onDelete = { onRequestDeleteItem(item) },
                )
            }
        }
    }
}

@Composable
internal fun ShopsPage(
    data: ShoppingSnapshot,
    isLoading: Boolean,
    appearance: Appearance,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onSave: (String, String, String) -> Unit,
    onRequestDeleteShop: (SavedShop) -> Unit,
) {
    var addOpen by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "shops-header", contentType = "header") {
            ScrollablePageHeader(
                title = "Shops",
                subtitle = if (data.shops.isEmpty()) "Save your regular stores" else "${data.shops.size} saved places",
                accent = accent,
                font = font,
                weight = weight,
                pillSlotWidth = 88.dp,
            )
        }
        item(key = "shops-add", contentType = "action") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SmallActionChip(Icons.Rounded.Add, "Add shop", accent, font) { addOpen = true }
            }
        }

        if (isLoading) {
            items(4, key = { "shops-skel-$it" }, contentType = { "skeleton" }) {
                ShopCardSkeleton(appearance.reduceMotion)
            }
        } else if (data.shops.isEmpty()) {
            item(key = "shops-empty", contentType = "empty") {
                EmptyCard(
                    title = "No saved shops yet",
                    detail = "Keep your local markets, pharmacies, and notes handy right on this device.",
                    accent = accent,
                    font = font,
                    actionLabel = "Add a shop",
                    onAction = { addOpen = true },
                )
            }
        } else {
            items(data.shops, key = { "shop-${it.id}" }, contentType = { "shop" }) { shop ->
                val details = listOf(shop.address, shop.capabilities)
                    .filter { it.isNotBlank() }
                    .joinToString(" — ")
                    .ifBlank { "Saved on this device" }
                InfoCard(
                    icon = Icons.Rounded.Storefront,
                    title = shop.name,
                    subtitle = details,
                    accent = accent,
                    font = font,
                    trailing = {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { onRequestDeleteShop(shop) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete shop", tint = Muted, modifier = Modifier.size(19.dp))
                        }
                    },
                )
            }
        }
    }

    if (addOpen) {
        ShopEntryLayer(appearance, accent, font, onDismiss = { addOpen = false }) { n, a, c ->
            onSave(n, a, c)
            addOpen = false
        }
    }
}

@Composable
internal fun FamilyPage(
    context: Context,
    appearance: Appearance,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
) {
    val prefs = remember { context.getSharedPreferences("shopping_family", Context.MODE_PRIVATE) }
    var household by remember { mutableStateOf(prefs.getString("household", "").orEmpty()) }
    var members by remember { mutableStateOf(prefs.getStringSet("members", emptySet())?.toList().orEmpty().sorted()) }
    var createOpen by rememberSaveable { mutableStateOf(false) }
    var inviteOpen by rememberSaveable { mutableStateOf(false) }
    var pendingRemoveMember by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScrollablePageHeader(
            title = "Family",
            subtitle = if (household.isBlank()) "Shared household space" else "$household — ${members.size + 1} people",
            accent = accent,
            font = font,
            weight = weight,
            pillSlotWidth = 88.dp,
        )

        if (household.isBlank()) {
            EmptyCard(
                title = "Create a household space",
                detail = "Keep track of who is picking up groceries. Household details stay stored locally on this device.",
                accent = accent,
                font = font,
                actionLabel = "Create household",
                onAction = { createOpen = true },
            )
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Card)
                    .border(1.dp, Outline, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.FamilyRestroom, null, tint = accent, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextLabel(household, 18.sp, Ink, weight, font = font)
                        TextLabel("${members.size + 1} ${if (members.isEmpty()) "person" else "people"} on this device", 13.sp, Muted, font = font)
                    }
                    SmallActionChip(Icons.Rounded.Add, "Add", accent, font) { inviteOpen = true }
                }
            }

            InfoCard(Icons.Rounded.FamilyRestroom, "You", "Household organizer", accent, font)
            members.forEach { person ->
                InfoCard(
                    icon = Icons.Rounded.FamilyRestroom,
                    title = person,
                    subtitle = "Household member",
                    accent = accent,
                    font = font,
                    trailing = {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { pendingRemoveMember = person },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, "Remove member", tint = Muted, modifier = Modifier.size(19.dp))
                        }
                    },
                )
            }
        }
    }

    if (createOpen) {
        NameEntryLayer("Create household", "Household name", appearance, accent, font, onDismiss = { createOpen = false }) { value ->
            household = value
            prefs.edit().putString("household", value).apply()
            createOpen = false
            AppPills.done("Created $value")
        }
    }
    if (inviteOpen) {
        NameEntryLayer("Add a person", "Name", appearance, accent, font, onDismiss = { inviteOpen = false }) { value ->
            members = (members + value).distinct().sorted()
            prefs.edit().putStringSet("members", members.toSet()).apply()
            inviteOpen = false
            AppPills.done("Added $value")
        }
    }
    pendingRemoveMember?.let { person ->
        ConfirmDeleteDialog(
            title = "Remove $person?",
            message = "This removes $person from your local household list.",
            confirmLabel = "Remove",
            appearance = appearance,
            font = font,
            onConfirm = {
                members = members.filterNot { it == person }
                prefs.edit().putStringSet("members", members.toSet()).apply()
                pendingRemoveMember = null
                AppPills.info("Removed $person")
            },
            onDismiss = { pendingRemoveMember = null },
        )
    }
}

@Composable
internal fun MorePage(
    account: AuthAccount?,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onAuth: () -> Unit,
    onAccount: () -> Unit,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onReminders: () -> Unit,
    onWhatsNew: () -> Unit,
    onCheckUpdates: () -> Unit,
    onReplay: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScrollablePageHeader(
            title = "More",
            subtitle = "Profile, preferences, and updates",
            accent = accent,
            font = font,
            weight = weight,
            pillSlotWidth = 88.dp,
        )

        MoreRouteRow(
            icon = Icons.Rounded.PersonOutline,
            title = account?.name ?: "Sign in or create account",
            subtitle = account?.email ?: "Keep profiles on this device or switch users",
            accent = accent,
            font = font,
            onClick = if (account != null) onAccount else onAuth,
        )

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(accent)
                .clickable(onClick = onSettings)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                TextLabel("Appearance & feel", 18.sp, onAccent(accent), weight, font = font)
                TextLabel("Theme, accent colour, glass, and motion", 13.sp, onAccent(accent).copy(alpha = 0.78f), font = font)
            }
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(onAccent(accent).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Tune, null, tint = onAccent(accent), modifier = Modifier.size(21.dp))
            }
        }

        MoreRouteRow(Icons.Rounded.Search, "Search lists & items", "Find saved items quickly", accent, font, onSearch)
        MoreRouteRow(Icons.Rounded.NotificationsNone, "Shopping reminders", "Choose your weekly shopping day", accent, font, onReminders)
        MoreRouteRow(Icons.Rounded.NewReleases, "What's new in v${BuildConfig.VERSION_NAME}", "See recent highlights and changes", accent, font, onWhatsNew)
        MoreRouteRow(Icons.Rounded.SystemUpdate, "Check for updates", "Verify installed version and notifications", accent, font, onCheckUpdates)
        MoreRouteRow(Icons.Rounded.PlayCircleOutline, "Replay intro tour", "Walk through onboarding and splash reveal", accent, font, onReplay)

        TextLabel(
            "NeedCue v${BuildConfig.VERSION_NAME} — stored locally on this device.",
            12.sp,
            Muted,
            font = font,
            modifier = Modifier.padding(top = 4.dp, start = 4.dp),
        )
    }
}

@Composable
private fun MoreRouteRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    font: FontFamily,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Card)
            .border(1.dp, Outline, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CardRaised),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TextLabel(title, 15.sp, Ink, FontWeight.SemiBold, font = font)
            TextLabel(subtitle, 12.sp, Muted, font = font)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Muted, modifier = Modifier.size(19.dp))
    }
}

@Composable
internal fun SearchPage(
    data: ShoppingSnapshot,
    isLoading: Boolean,
    reduceMotion: Boolean,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onOpenList: (Long) -> Unit,
    onQuickAdd: () -> Unit,
    onToggle: (ShoppingItem, Boolean) -> Unit,
    onPartial: (ShoppingItem) -> Unit,
    onRequestDeleteItem: (ShoppingItem) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val matchingLists = remember(data.lists, query) {
        data.lists.filter { query.isNotBlank() && it.name.contains(query, true) }
    }
    val matchingItems = remember(data.items, query) {
        data.items.filter { query.isNotBlank() && it.name.contains(query, true) }
    }
    val itemsByList = remember(data.items) { data.items.groupBy { it.listId } }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "search-header", contentType = "header") {
            SubPageHeader(
                title = "Search",
                subtitle = "Find any item or list on this device",
                font = font,
                weight = weight,
            )
        }
        item(key = "search-field", contentType = "search") {
            SearchField(query, { query = it }, "Search items or lists", accent, font)
        }
        if (isLoading) {
            items(4, key = { "search-skel-$it" }, contentType = { "skeleton" }) {
                ItemCardSkeleton(reduceMotion)
            }
        } else {
            items(matchingLists, key = { "search-${it.id}" }, contentType = { "list" }) { list ->
                ListCard(list, itemsByList[list.id].orEmpty(), accent, font, weight) { onOpenList(list.id) }
            }
            items(matchingItems, key = { "search-item-${it.id}" }, contentType = { "item" }) { item ->
                ItemCard(
                    item = item,
                    accent = accent,
                    font = font,
                    onToggle = { onToggle(item, it) },
                    onPartial = { onPartial(item) },
                    onDelete = { onRequestDeleteItem(item) },
                )
            }
            if (query.isBlank()) {
                item(key = "search-idle", contentType = "empty") {
                    EmptyCard(
                        title = "Search across everything",
                        detail = "Type an item or list name to jump straight to it.",
                        accent = accent,
                        font = font,
                        actionLabel = "Add item",
                        onAction = onQuickAdd,
                    )
                }
            } else if (matchingLists.isEmpty() && matchingItems.isEmpty()) {
                item(key = "search-empty", contentType = "empty") {
                    EmptyCard(
                        title = "Nothing found for \"$query\"",
                        detail = "Add it directly to your Quick Inbox if you need it.",
                        accent = accent,
                        font = font,
                        actionLabel = "Quick add",
                        onAction = onQuickAdd,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SmartShopPage(
    data: ShoppingSnapshot,
    isLoading: Boolean,
    reduceMotion: Boolean,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onBack: () -> Unit,
    onToggle: (ShoppingItem, Boolean) -> Unit,
    onPartial: (ShoppingItem) -> Unit,
    onRequestDeleteItem: (ShoppingItem) -> Unit,
) {
    val pending = remember(data.items) { data.items.filterNot { it.purchased } }
    val done = remember(data.items) { data.items.count { it.purchased } }
    val partialCount = remember(data.items) { data.items.count { it.isPartial } }
    val total = data.items.size
    val targetProgress = if (total == 0) 0f else data.items.sumOf { it.progressFraction.toDouble() }.toFloat() / total
    val progress by animateFloatAsState(targetProgress, tween(320), label = "smart-shop-progress")

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "smart-header", contentType = "header") {
            val status = if (partialCount > 0) {
                "$done of $total picked up ($partialCount partial)"
            } else {
                "$done of $total picked up across all lists"
            }
            SubPageHeader(
                title = "Smart shop",
                subtitle = status,
                font = font,
                weight = weight,
            )
        }
        item(key = "smart-progress", contentType = "progress") {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(CardRaised)) {
                Box(Modifier.fillMaxWidth(progress.coerceAtLeast(0.02f)).height(6.dp).clip(CircleShape).background(accent))
            }
        }
        if (isLoading) {
            items(5, key = { "smart-skel-$it" }, contentType = { "skeleton" }) {
                ItemCardSkeleton(reduceMotion)
            }
        } else if (pending.isEmpty()) {
            item(key = "smart-empty", contentType = "empty") {
                EmptyCard("All caught up", "There are no pending items left across your lists.", accent, font, "Back", onBack)
            }
        } else {
            items(pending, key = { "smart-${it.id}" }, contentType = { "item" }) { item ->
                ItemCard(
                    item,
                    accent,
                    font,
                    onToggle = { onToggle(item, it) },
                    onPartial = { onPartial(item) },
                    onDelete = { onRequestDeleteItem(item) },
                )
            }
        }
    }
}

@Composable
internal fun RemindersPage(
    context: Context,
    reduceMotion: Boolean,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
) {
    val prefs = remember { context.getSharedPreferences("shopping_reminders", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var listNudges by remember { mutableStateOf(prefs.getBoolean("listNudges", true)) }
    var shopDay by remember { mutableStateOf(prefs.getString("day", "Saturday") ?: "Saturday") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubPageHeader(
            title = "Reminders",
            subtitle = "Choose your weekly shopping schedule",
            font = font,
            weight = weight,
        )

        SettingsGroup("Weekly schedule", font) {
            PreferenceToggle("Shopping reminders", "Notify when it is time for your regular trip", enabled, accent, font, reduceMotion) {
                enabled = it
                prefs.edit().putBoolean("enabled", it).apply()
            }
            PreferenceToggle("Pending item nudges", "Remind you when items are waiting in Inbox", listNudges, accent, font, reduceMotion) {
                listNudges = it
                prefs.edit().putBoolean("listNudges", it).apply()
            }
        }

        SettingsGroup("Preferred shopping day", font) {
            ChoiceRow(
                options = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"),
                selected = shopDay,
                accent = accent,
                font = font,
            ) {
                shopDay = it
                prefs.edit().putString("day", it).apply()
                AppPills.done("Shopping day set to $it")
            }
        }

        TextLabel(
            "Reminder settings stay saved locally on this device.",
            12.sp,
            Muted,
            font = font,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsPage(
    appearance: Appearance,
    accent: Color,
    font: FontFamily,
    weight: FontWeight,
    onChange: ((Appearance) -> Appearance) -> Unit,
    onCheckUpdates: () -> Unit,
    onWhatsNew: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            SubPageHeader(
                title = "Appearance",
                subtitle = "Theme, glass surfaces, typography, and motion",
                font = font,
                weight = weight,
            )
        }

        item {
            SettingsGroup("Theme", font) {
                ChoiceRow(listOf("Dark", "Light", "System"), appearance.theme, accent, font) { value ->
                    onChange { it.copy(theme = value) }
                }
            }
        }

        item {
            SettingsGroup("Accent colour", font) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Accents.forEach { color ->
                        val selected = color.toArgb() == appearance.accent
                        val ringWidth by animateDpAsState(if (selected) 2.5.dp else 0.dp, tween(160), label = "swatch-ring")
                        Box(
                            Modifier
                                .size(42.dp)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (selected) {
                                        Modifier
                                            .border(ringWidth.coerceAtLeast(0.5.dp), Ink, CircleShape)
                                            .padding(3.dp)
                                            .border(1.5.dp, Canvas, CircleShape)
                                    } else {
                                        Modifier.border(1.dp, Outline, CircleShape)
                                    },
                                )
                                .clickable { onChange { it.copy(accent = color.toArgb()) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, null, tint = onAccent(color), modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsGroup("Typography", font) {
                ChoiceRow(listOf("System sans", "Outfit", "Serif", "Monospace"), appearance.font, accent, font, label = "Font family") { value ->
                    onChange { it.copy(font = value) }
                }
                ChoiceRow(listOf("Regular", "Medium", "Bold"), appearance.weight, accent, font, label = "Heading weight") { value ->
                    onChange { it.copy(weight = value) }
                }
            }
        }

        item {
            SettingsGroup("Glass & surfaces", font) {
                ChoiceRow(listOf("Liquid Glass", "Frosted", "Solid"), appearance.glass, accent, font, label = "Style") { value ->
                    onChange { it.copy(glass = value) }
                }
                val liteChecked = appearance.lightGlass || GlassPerformance.autoLite
                val liteSubtitle = if (GlassPerformance.isAutoTuned && !appearance.lightGlass) {
                    "Auto-enabled on this device for smoother frame rates"
                } else {
                    "Simpler blur and refraction for smoother scrolling"
                }
                PreferenceToggle(
                    "Lighter Liquid Glass",
                    liteSubtitle,
                    liteChecked,
                    accent,
                    font,
                    appearance.reduceMotion,
                ) { v ->
                    GlassPerformance.chooseLightGlass(v)
                    onChange { it.copy(lightGlass = v) }
                }
                PreferenceToggle(
                    "Frosted top edge",
                    "Content blurs softly beneath the status bar",
                    appearance.frostedEdge,
                    accent,
                    font,
                    appearance.reduceMotion,
                ) { v -> onChange { it.copy(frostedEdge = v) } }
                PreferenceToggle(
                    "Solid system bars",
                    "Add a solid backing behind status and navigation icons",
                    appearance.solidBars,
                    accent,
                    font,
                    appearance.reduceMotion,
                ) { v -> onChange { it.copy(solidBars = v) } }
                PreferenceToggle(
                    "Reduce dynamic blur",
                    "Use solid surfaces instead of live backdrop blur",
                    appearance.reduceBlur,
                    accent,
                    font,
                    appearance.reduceMotion,
                ) { v -> onChange { it.copy(reduceBlur = v) } }
                ChoiceRow(listOf("Blur", "Accent wash", "Solid"), appearance.sheet, accent, font, label = "Sheet style") { value ->
                    onChange { it.copy(sheet = value) }
                }
                ChoiceRow(listOf("Bottom", "Center"), appearance.modalPosition, accent, font, label = "Modal placement") { value ->
                    onChange { it.copy(modalPosition = value) }
                }
            }
        }

        item {
            SettingsGroup("Navigation & motion", font) {
                ChoiceRow(listOf("Minimize", "Capsule", "Sink"), appearance.dock, accent, font, label = "Dock animation") { value ->
                    onChange { it.copy(dock = value) }
                }
                ChoiceRow(listOf("Stretch", "Jelly", "Glide"), appearance.lens, accent, font, label = "Selection lens") { value ->
                    onChange { it.copy(lens = value) }
                }
                PreferenceToggle(
                    "Reduce motion",
                    "Use brief fades instead of sliding and spring transitions",
                    appearance.reduceMotion,
                    accent,
                    font,
                    appearance.reduceMotion,
                ) { v -> onChange { it.copy(reduceMotion = v) } }
            }
        }

        item {
            SettingsGroup("Updates", font) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onCheckUpdates)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        TextLabel("Check for updates", 14.sp, Ink, FontWeight.Medium, font = font)
                        TextLabel("Installed version v${BuildConfig.VERSION_NAME}", 12.sp, Muted, font = font)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = Muted, modifier = Modifier.size(19.dp))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onWhatsNew)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        TextLabel("What's new", 14.sp, Ink, FontWeight.Medium, font = font)
                        TextLabel("View release highlights", 12.sp, Muted, font = font)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = Muted, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, font: FontFamily, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextLabel(
            text = title,
            size = 13.sp,
            color = Muted,
            weight = FontWeight.SemiBold,
            font = font,
            modifier = Modifier.padding(start = 4.dp),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Card)
                .border(1.dp, Outline, RoundedCornerShape(20.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceRow(
    options: List<String>,
    selected: String,
    accent: Color,
    font: FontFamily,
    label: String? = null,
    onSelect: (String) -> Unit,
) {
    val palette = LocalUiPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        if (label != null) TextLabel(label, 14.sp, Ink, FontWeight.Medium, font = font)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val bg by animateColorAsState(
                    if (isSelected) accent else palette.raised,
                    tween(160),
                    label = "choice-bg",
                )
                val borderColor by animateColorAsState(
                    if (isSelected) accent else palette.outline,
                    tween(160),
                    label = "choice-border",
                )
                val textColor by animateColorAsState(
                    if (isSelected) onAccent(accent) else palette.ink,
                    tween(160),
                    label = "choice-text",
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        .clickable { onSelect(option) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    TextLabel(
                        text = option,
                        size = 13.sp,
                        color = textColor,
                        weight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        font = font,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickAddLayer(
    lists: List<ShoppingList>,
    preferredList: Long?,
    appearance: Appearance,
    accent: Color,
    font: FontFamily,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var unit by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf(preferredList) }
    val activeList = lists.firstOrNull { it.id == selected }
        ?: lists.firstOrNull { it.inbox }
        ?: lists.firstOrNull()

    fun submit() {
        if (name.isBlank()) return
        val (qty, resolvedUnit) = splitQuantityAndUnit(amount, unit)
        onSave(name.trim(), activeList?.id ?: 1L, qty, resolvedUnit)
    }

    AppModalContainer(appearance, accent, onDismiss) { sheetAppearance ->
        ModalCardHeader("Quick add", "Add an item directly to a list", sheetAppearance, font, onDismiss)
        GlassInput(
            value = name,
            onValue = { name = it },
            hint = "Item name",
            accent = accent,
            font = font,
            modifier = Modifier.fillMaxWidth(),
            imeAction = ImeAction.Next,
        )
        GlassInput(
            value = amount,
            onValue = { amount = it },
            hint = "Quantity (e.g. 2 or 2 kg)",
            accent = accent,
            font = font,
            modifier = Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.Text,
            onDone = { submit() },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("kg", "g", "L", "ml", "pcs", "pack").forEach { candidate ->
                val chosen = unit == candidate
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(if (chosen) accent else CardRaised)
                        .border(1.dp, if (chosen) accent else Outline, CircleShape)
                        .clickable { unit = if (chosen) "" else candidate }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    TextLabel(
                        text = candidate,
                        size = 12.sp,
                        color = if (chosen) onAccent(accent) else Muted,
                        weight = FontWeight.Medium,
                        font = font,
                    )
                }
            }
        }
        if (lists.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                lists.forEach { list ->
                    val isChosen = list.id == activeList?.id
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (isChosen) accent else CardRaised)
                            .border(1.dp, if (isChosen) accent else Outline, CircleShape)
                            .clickable { selected = list.id }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        TextLabel(
                            text = list.name,
                            size = 12.sp,
                            color = if (isChosen) onAccent(accent) else Ink,
                            weight = if (isChosen) FontWeight.SemiBold else FontWeight.Medium,
                            font = font,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        AccentButton(
            text = "Add to ${activeList?.name ?: "list"}",
            accent = accent,
            font = font,
            modifier = Modifier.fillMaxWidth(),
            enabled = name.isNotBlank(),
        ) {
            submit()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PartialPurchaseLayer(
    item: ShoppingItem,
    appearance: Appearance,
    accent: Color,
    font: FontFamily,
    onDismiss: () -> Unit,
    onSave: (pickedQuantity: String, purchased: Boolean) -> Unit,
) {
    val initialText = when {
        item.purchased -> item.purchasedQuantity.ifBlank { item.quantity }
        item.isPartial -> item.purchasedQuantity
        else -> ""
    }
    var pickedInput by rememberSaveable(item.id) { mutableStateOf(initialText) }
    val target = item.targetAmount
    val entered = parseDecimalAmount(pickedInput)
    val unitSuffix = if (item.unit.isNotBlank()) " ${item.unit}" else ""

    val willComplete = when {
        entered == null || entered <= java.math.BigDecimal.ZERO -> false
        target != null && target > java.math.BigDecimal.ZERO -> entered >= target
        else -> true
    }

    fun applySave() {
        val clean = entered?.let(::formatDecimalAmount).orEmpty()
        if (clean.isEmpty() || entered == null || entered <= java.math.BigDecimal.ZERO) {
            onSave("", false)
        } else {
            onSave(clean, willComplete)
        }
    }

    val targetLabel = if (item.quantity.isNotBlank()) {
        "List amount: ${item.quantity}$unitSuffix"
    } else {
        "Log how much you picked up"
    }

    AppModalContainer(appearance, accent, onDismiss) { sheetAppearance ->
        ModalCardHeader(item.name, targetLabel, sheetAppearance, font, onDismiss)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassInput(
                value = pickedInput,
                onValue = { pickedInput = it },
                hint = if (target != null) "Picked up (e.g. ${formatDecimalAmount(target.multiply(java.math.BigDecimal("0.5")))})" else "Amount picked up",
                accent = accent,
                font = font,
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Decimal,
                onDone = { applySave() },
            )
            if (item.unit.isNotBlank()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardRaised)
                        .border(1.dp, Outline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                ) {
                    TextLabel(item.unit, 15.sp, Ink, FontWeight.SemiBold, font = font)
                }
            }
        }

        if (target != null && target > java.math.BigDecimal.ZERO) {
            val quarters = listOf("0.25", "0.5", "0.75", "1")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quarters.forEach { factor ->
                    val value = target.multiply(java.math.BigDecimal(factor))
                    val formatted = formatDecimalAmount(value)
                    val activeChip = entered?.compareTo(value) == 0
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (activeChip) accent else CardRaised)
                            .border(1.dp, if (activeChip) accent else Outline, CircleShape)
                            .clickable { pickedInput = formatted }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        TextLabel(
                            text = if (factor == "1") "All ($formatted$unitSuffix)" else "$formatted$unitSuffix",
                            size = 12.sp,
                            color = if (activeChip) onAccent(accent) else Ink,
                            weight = FontWeight.Medium,
                            font = font,
                        )
                    }
                }
            }
        }

        val feedback = when {
            entered == null || entered <= java.math.BigDecimal.ZERO -> "Enter an amount to save partial progress, or leave empty to reset."
            target != null && entered < target -> {
                val remaining = formatDecimalAmount(target.subtract(entered))
                "${formatDecimalAmount(entered)} / ${formatDecimalAmount(target)}$unitSuffix — $remaining$unitSuffix still left"
            }
            target != null && entered >= target -> {
                "${formatDecimalAmount(entered)}$unitSuffix picked up — marks item complete"
            }
            else -> "${formatDecimalAmount(entered)}$unitSuffix picked up"
        }
        TextLabel(
            text = feedback,
            size = 13.sp,
            color = if (entered != null && entered > java.math.BigDecimal.ZERO) accent else Muted,
            font = font,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (item.isPartial || item.purchased) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardRaised)
                        .border(1.dp, Outline, RoundedCornerShape(16.dp))
                        .clickable { onSave("", false) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TextLabel("Reset", 14.sp, Ink, FontWeight.Medium, font = font)
                }
            }
            val buttonText = when {
                entered == null || entered <= java.math.BigDecimal.ZERO -> "Mark pending"
                willComplete -> "Mark complete"
                else -> "Save partial (${formatDecimalAmount(entered)}$unitSuffix)"
            }
            AccentButton(
                text = buttonText,
                accent = accent,
                font = font,
                modifier = Modifier.weight(1f),
            ) {
                applySave()
            }
        }
    }
}

@Composable
private fun NameEntryLayer(
    title: String,
    hint: String,
    appearance: Appearance,
    accent: Color,
    font: FontFamily,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by rememberSaveable { mutableStateOf("") }
    AppModalContainer(appearance, accent, onDismiss) { sheetAppearance ->
        ModalCardHeader(title, "Saved locally on this device", sheetAppearance, font, onDismiss)
        GlassInput(
            value = value,
            onValue = { value = it },
            hint = hint,
            accent = accent,
            font = font,
            modifier = Modifier.fillMaxWidth(),
            onDone = { if (value.isNotBlank()) onSave(value.trim()) },
        )
        AccentButton(
            text = "Create",
            accent = accent,
            font = font,
            modifier = Modifier.fillMaxWidth(),
            enabled = value.isNotBlank(),
        ) {
            onSave(value.trim())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopEntryLayer(
    appearance: Appearance,
    accent: Color,
    font: FontFamily,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var types by rememberSaveable { mutableStateOf("Groceries") }

    fun submit() {
        if (name.isBlank()) return
        onSave(name.trim(), address.trim(), types.trim())
    }

    AppModalContainer(appearance, accent, onDismiss) { sheetAppearance ->
        ModalCardHeader("Save a shop", "Keep store details handy on this device", sheetAppearance, font, onDismiss)
        GlassInput(name, { name = it }, "Shop name", accent, font, Modifier.fillMaxWidth(), imeAction = ImeAction.Next)
        GlassInput(address, { address = it }, "Address or note (optional)", accent, font, Modifier.fillMaxWidth(), imeAction = ImeAction.Next)
        GlassInput(types, { types = it }, "What you shop for", accent, font, Modifier.fillMaxWidth()) {
            submit()
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Groceries", "Produce", "Pharmacy", "Bakery", "Hardware").forEach { candidate ->
                val chosen = types.equals(candidate, ignoreCase = true)
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(if (chosen) accent else CardRaised)
                        .border(1.dp, if (chosen) accent else Outline, CircleShape)
                        .clickable { types = candidate }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    TextLabel(
                        text = candidate,
                        size = 12.sp,
                        color = if (chosen) onAccent(accent) else Muted,
                        weight = FontWeight.Medium,
                        font = font,
                    )
                }
            }
        }
        AccentButton(
            text = "Save shop",
            accent = accent,
            font = font,
            modifier = Modifier.fillMaxWidth(),
            enabled = name.isNotBlank(),
        ) {
            submit()
        }
    }
}
