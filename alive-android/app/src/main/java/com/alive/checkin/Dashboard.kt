package com.alive.checkin

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.time.*
import java.time.format.*

private val tabs = listOf(R.string.today, R.string.history, R.string.guardians, R.string.settings)
private val icons = listOf(Icons.Default.Home, Icons.Default.DateRange, Icons.Default.Favorite, Icons.Default.Settings)

@Composable
internal fun Dashboard(model: AliveModel, data: Home) {
    BackHandler(model.tab != 0) { model.tab = 0 }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (model.tab == 0) Brand()
            else Text(str(tabs[model.tab]), Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp),
                fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (model.demo) Text(str(R.string.sample), color = Gold, fontSize = 11.sp,
                modifier = Modifier.widthIn(max = 154.dp), textAlign = TextAlign.End, lineHeight = 15.sp)
            IconButton(onClick = model::refresh, enabled = !model.busy) {
                Icon(Icons.Default.Refresh, str(R.string.refresh), tint = Soft)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            key(model.tab) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    if (model.tab == 0) {
                        Crossfade(data.checked, label = "sky") { Art(it, 186.dp) }
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 8.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(15.dp)) {
                        when (model.tab) {
                            0 -> Today(model, data)
                            1 -> History(model, data)
                            2 -> Guardians(model, data)
                            3 -> Preferences(model, data)
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = Line)
        NavigationBar(containerColor = Color(0xFF0D1732), windowInsets = WindowInsets(0, 0, 0, 0)) {
            tabs.forEachIndexed { i, label ->
                NavigationBarItem(model.tab == i, onClick = { model.tab = i }, modifier = Modifier.testTag("tab$i"),
                    icon = { Icon(icons[i], null, Modifier.size(23.dp)) },
                    label = { Text(str(label), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Sky, selectedTextColor = Sky, indicatorColor = Line,
                        unselectedIconColor = Soft, unselectedTextColor = Soft))
            }
        }
    }
}

private fun clock(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(language.locale)

@Composable
private fun Today(model: AliveModel, data: Home) {
    val language = model.language
    Text("✦  " + data.today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(language.locale)),
        color = Gold, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    Text(str(R.string.hello, data.name), Modifier.fillMaxWidth(), fontSize = 26.sp,
        lineHeight = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    if (data.active) Text(str(R.string.alert), color = Gold)
    if (!data.checked) {
        CardBox {
            Input(model.draft, R.string.note, 500) { model.draft = it }
            Primary(str(R.string.checkin), !model.busy, model::checkIn, Icons.Default.Favorite)
        }
    } else {
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.CheckCircle, null, Modifier.size(38.dp), tint = Mint)
                Column {
                    Text(str(R.string.done), fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Mint)
                    data.entries.firstOrNull { it.date == data.today }?.let {
                        Text(str(R.string.logged, it.time.format(clock(language))), fontSize = 14.sp, color = Soft)
                        if (it.note.isNotBlank()) Text(it.note, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    Week(language, data)
    CardBox {
        Row(Modifier.fillMaxWidth().clickable { model.tab = 2 }.heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.Favorite, null, tint = Lilac)
            Column(Modifier.weight(1f)) {
                Text(str(R.string.protect), fontWeight = FontWeight.SemiBold)
                val count = data.people.count { it.bound }
                Text(if (count > 0) str(R.string.bound_count, count) else str(R.string.no_guard), color = Soft, fontSize = 14.sp)
            }
            Text("›", color = Soft, fontSize = 23.sp)
        }
        HorizontalDivider(color = Line)
        Row(Modifier.fillMaxWidth().clickable { model.tab = 3 }.heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.Notifications, null, tint = Gold)
            Column(Modifier.weight(1f)) {
                Text(str(R.string.remind), fontWeight = FontWeight.SemiBold)
                Text(if (model.reminders) hours(data, language) else str(R.string.reminders_off), color = Soft, fontSize = 14.sp)
            }
            Text("›", color = Soft, fontSize = 23.sp)
        }
    }
}

private fun hours(data: Home, language: Language) =
    data.hours.joinToString("  ·  ") { LocalTime.of(it, 0).format(clock(language)) }

@Composable
private fun Week(language: Language, data: Home) {
    val dates = (6L downTo 0).map { data.today.minusDays(it) }
    val logged = data.entries.map { it.date }.toSet()
    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(str(R.string.week), Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Text(str(R.string.count, dates.count { it in logged }), fontSize = 13.sp, color = Sky)
        }
        Row(Modifier.fillMaxWidth()) {
            dates.forEach { day ->
                val today = day == data.today
                val done = day in logged
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(day.dayOfWeek.getDisplayName(TextStyle.NARROW, language.locale),
                        fontSize = 12.sp, color = if (today) Gold else Soft)
                    val circle = when {
                        done -> Modifier.background(if (today) Gold else Sky, CircleShape)
                        today -> Modifier.border(1.dp, Gold, CircleShape)
                        else -> Modifier.background(Line, CircleShape)
                    }
                    Box(Modifier.size(32.dp).then(circle), contentAlignment = Alignment.Center) {
                        if (done) Icon(Icons.Default.Check, day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(language.locale)) + " " + str(R.string.checked_day),
                            Modifier.size(17.dp), tint = Night)
                        else Text(day.dayOfMonth.toString(), fontSize = 13.sp, color = if (today) Gold else Soft)
                    }
                }
            }
        }
    }
}

@Composable
private fun History(model: AliveModel, data: Home) {
    Week(model.language, data)
    Text(str(R.string.recent, data.zone.id), color = Soft, fontSize = 14.sp)
    if (data.entries.isEmpty()) {
        CardBox {
            Text(str(R.string.empty_history), fontWeight = FontWeight.Bold)
            Text(str(R.string.first), color = Soft)
            TextButton(onClick = { model.tab = 0 }) { Text(str(R.string.today)) }
        }
    } else CardBox {
        val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(model.language.locale)
        data.entries.forEachIndexed { index, entry ->
            if (index > 0) HorizontalDivider(color = Line)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.CheckCircle, null, Modifier.size(21.dp), tint = Mint)
                Text(entry.date.format(date), Modifier.weight(1f), fontWeight = FontWeight.Medium)
                Text(entry.time.format(clock(model.language)), fontSize = 14.sp, color = Soft)
            }
            if (entry.note.isNotBlank()) Text(entry.note, color = Soft, modifier = Modifier.padding(start = 31.dp))
        }
    }
}

@Composable
private fun Guardians(model: AliveModel, data: Home) {
    var adding by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Guardian?>(null) }
    var removing by remember { mutableStateOf(false) }
    Text(str(R.string.limit, data.limit), fontSize = 14.sp, color = Soft)
    if (data.people.isEmpty()) {
        Art(false, 146.dp)
        Text(str(R.string.empty_guard), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
    data.people.forEach { person ->
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(44.dp).background(Line, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, null, tint = Sky)
                }
                Column(Modifier.weight(1f)) {
                    Text(person.name, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    val relation = if (model.demo && person.id == 1L) str(R.string.friend) else person.relation
                    if (relation.isNotBlank()) Text(relation, color = Soft, fontSize = 14.sp)
                    Text(person.phone, color = Soft, fontSize = 14.sp)
                }
                Text(str(if (person.bound) R.string.bound else R.string.pending),
                    fontSize = 13.sp, color = if (person.bound) Mint else Gold)
            }
            HorizontalDivider(color = Line)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (!person.bound) TextButton(onClick = { removing = false; selected = person }, enabled = !model.busy) {
                    Text(str(R.string.verify))
                }
                TextButton(onClick = { removing = true; selected = person }, enabled = !model.busy) {
                    Text(str(R.string.remove), color = Rose)
                }
            }
        }
    }
    if (data.people.size < data.limit) Primary(str(R.string.add), !model.busy, { adding = true }, Icons.Default.Add)
    Text(str(R.string.warning), color = Soft, fontSize = 13.sp, lineHeight = 20.sp)
    if (adding) {
        var name by remember { mutableStateOf("") }
        var number by remember { mutableStateOf("") }
        var relation by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { if (!model.busy) adding = false },
            title = { Text(str(R.string.add)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Input(name, R.string.contact, 64) { name = it }
                    Input(number, R.string.phone, 16, KeyboardType.Phone) { number = it }
                    Input(relation, R.string.relation, 32) { relation = it }
                }
            },
            dismissButton = { TextButton({ adding = false }, enabled = !model.busy) { Text(str(R.string.cancel)) } },
            confirmButton = {
                TextButton({ model.add(name.trim(), number.trim(), relation.trim()) { adding = false } },
                    enabled = !model.busy) { Text(str(R.string.save)) }
            })
    }
    selected?.let { person ->
        Confirm(str(if (removing) R.string.remove else R.string.verify),
            if (removing) str(R.string.remove_hint, person.name) else str(R.string.verify_hint),
            { selected = null }) {
            selected = null
            model.changeGuardian(person.id, removing)
        }
    }
}

@Composable
private fun Confirm(title: String, text: String, cancel: () -> Unit, submit: () -> Unit) {
    AlertDialog(onDismissRequest = cancel, title = { Text(title) }, text = { Text(text) },
        confirmButton = { TextButton(submit) { Text(str(R.string.ok)) } },
        dismissButton = { TextButton(cancel) { Text(str(R.string.cancel)) } })
}

@Composable
private fun Preferences(model: AliveModel, data: Home) {
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) model.enableReminders(true) else model.error = R.string.denied
    }
    var confirm by remember { mutableStateOf(false) }
    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.Person, null, tint = Sky)
            Text(data.name, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        }
        HorizontalDivider(color = Line)
        Text(str(R.string.language), fontWeight = FontWeight.SemiBold)
        Languages(model)
    }
    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(str(R.string.remind), fontWeight = FontWeight.SemiBold)
                Text(hours(data, model.language), color = Sky)
            }
            Switch(model.reminders, enabled = !model.demo && !model.busy && data.hours.isNotEmpty(), onCheckedChange = {
                if (it && Build.VERSION.SDK_INT >= 33) request.launch(Manifest.permission.POST_NOTIFICATIONS)
                else model.enableReminders(it)
            })
        }
        Text(data.zone.id, color = Soft, fontSize = 13.sp)
        Text(str(if (model.demo) R.string.demo_reminders else R.string.remind_hint), color = Soft, fontSize = 14.sp)
    }
    CardBox {
        Text(str(R.string.rule), fontWeight = FontWeight.SemiBold)
        Text(str(R.string.days, data.threshold), color = Ink, fontSize = 14.sp)
        Text(str(R.string.warning), color = Gold, fontSize = 14.sp)
    }
    OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        enabled = !model.busy) { Text(str(R.string.logout), color = Rose) }
    if (confirm) Confirm(str(R.string.logout), str(if (model.demo) R.string.demo_exit else R.string.logout_hint), { confirm = false }, model::logout)
}
