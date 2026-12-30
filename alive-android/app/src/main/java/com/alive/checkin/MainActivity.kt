package com.alive.checkin

import android.content.Intent
import androidx.core.net.toUri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.time.*

class MainActivity : ComponentActivity() {
    private val model: AliveModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AliveApp(model) }
    }
}

internal val Night = Color(0xFF09112A)
internal val Panel = Color(0xFF141F3D)
internal val Soft = Color(0xFFAAB9D9)
internal val Ink = Color(0xFFF3F6FF)
internal val Sky = Color(0xFFA9D4FF)
internal val Mint = Color(0xFF78E2CA)
internal val Gold = Color(0xFFFFCF93)
internal val Lilac = Color(0xFFBBB1FF)
internal val Line = Color(0xFF293656)
internal val Rose = Color(0xFFFFA9B4)
private val palette = darkColorScheme(
    primary = Sky, onPrimary = Night, secondary = Lilac, onSecondary = Night,
    background = Night, onBackground = Ink, surface = Panel, onSurface = Ink,
    surfaceVariant = Line, onSurfaceVariant = Soft, outline = Color(0xFF435582), error = Rose,
    surfaceContainerHigh = Panel, surfaceContainerHighest = Line
)

@Composable
fun AliveApp(model: AliveModel) {
    val ctx = LocalContext.current
    // Keep the Activity in the wrapper chain for dialogs, permission requests and keyboard services.
    val locale = remember(ctx, model.language) {
        android.view.ContextThemeWrapper(ctx, R.style.Theme_Alive).apply {
            applyOverrideConfiguration(android.content.res.Configuration().apply { setLocale(model.language.locale) })
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && model.home != null && !model.busy) model.refresh()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(model.home?.today, model.home?.zone) {
        val home = model.home ?: return@LaunchedEffect
        val midnight = home.today.plusDays(1).atStartOfDay(home.zone)
        delay(Duration.between(ZonedDateTime.now(home.zone), midnight).toMillis().coerceAtLeast(1000) + 500)
        model.refresh()
    }
    CompositionLocalProvider(LocalContext provides locale, LocalConfiguration provides locale.resources.configuration) {
        MaterialTheme(colorScheme = palette) {
            Surface(Modifier.fillMaxSize(), color = Night) {
                Column(Modifier.safeDrawingPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().weight(1f)) {
                        val data = model.home
                        when {
                            !model.signedIn -> BoxWithConstraints(Modifier.fillMaxSize()) {
                                SignIn(model, maxWidth, maxHeight)
                            }
                            data == null -> Column(Modifier.align(Alignment.Center).padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Brand()
                                if (!model.busy) {
                                    Spacer(Modifier.height(24.dp))
                                    Primary(str(R.string.retry), true, model::refresh)
                                    TextButton(onClick = model::logout) { Text(str(R.string.logout)) }
                                }
                            }
                            else -> Dashboard(model, data)
                        }
                        if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
                    }
                }
                model.error?.let { issue ->
                    val denied = issue == R.string.denied
                    AlertDialog(
                        onDismissRequest = { model.error = null },
                        text = { Text(str(issue), fontSize = 16.sp, color = Ink) },
                        confirmButton = {
                            TextButton(onClick = {
                                model.error = null
                                if (denied) ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    ("package:" + ctx.packageName).toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }) { Text(str(if (denied) R.string.settings else R.string.ok)) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.ic_whale), null, Modifier.size(56.dp))
        Text("Alive", fontSize = 23.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp)
    }
}

@Composable
internal fun Art(dawn: Boolean, height: Dp = 200.dp) {
    Box(Modifier.fillMaxWidth().height(height)) {
        Image(painterResource(if (dawn) R.drawable.dawn_whale else R.drawable.night_whale),
            null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd)
        Spacer(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Night, .21f to Color.Transparent, .68f to Color.Transparent, 1f to Night)))
    }
}

@Composable
internal fun CardBox(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF192849), Panel)))
        .border(1.dp, Line, RoundedCornerShape(24.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
internal fun Primary(text: String, enabled: Boolean, click: () -> Unit, icon: ImageVector? = null) {
    val shape = RoundedCornerShape(17.dp)
    Button(onClick = click, enabled = enabled, shape = shape, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
        .background(Brush.linearGradient(listOf(Sky, Lilac)), shape),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent,
            disabledContainerColor = Night.copy(alpha = .35f), disabledContentColor = Night)) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(21.dp))
            Spacer(Modifier.width(9.dp))
        }
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Input(value: String, id: Int, max: Int, type: KeyboardType = KeyboardType.Text,
                   trailing: @Composable (() -> Unit)? = null, onChange: (String) -> Unit) {
    var hidden by remember { mutableStateOf(true) }
    val password = type == KeyboardType.Password
    OutlinedTextField(value, { if (it.length <= max) onChange(it) },
        label = { Text(str(id)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp), keyboardOptions = KeyboardOptions(keyboardType = type),
        visualTransformation = if (password && hidden) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (password) {{
            IconButton(onClick = { hidden = !hidden }) {
                Icon(if (hidden) Icons.Default.Lock else Icons.Default.Check,
                    str(if (hidden) R.string.show_password else R.string.hide_password))
            }
        }} else trailing)
}

@Composable
internal fun Languages(model: AliveModel) {
    Row(Modifier.fillMaxWidth().background(Night, RoundedCornerShape(16.dp)).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        for (language in Language.entries) {
            val current = model.language == language
            TextButton(modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag(language.tag),
                onClick = { model.switch(language) }, enabled = !model.busy,
                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 6.dp),
                colors = ButtonDefaults.textButtonColors(containerColor = if (current) Line else Color.Transparent,
                    contentColor = if (current) Ink else Soft), shape = RoundedCornerShape(13.dp)) {
                Text(language.title, fontSize = 14.sp, fontWeight = if (current) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun SignIn(model: AliveModel, width: Dp, height: Dp) {
    var register by remember { mutableStateOf(false) }
    var user by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var server by remember { mutableStateOf(model.server) }
    var edit by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Brand()
            Spacer(Modifier.weight(1f))
            Box {
                TextButton(modifier = Modifier.testTag("pick-language"), onClick = { language = true }, enabled = !model.busy) {
                    Text(model.language.title)
                    Icon(Icons.Default.ArrowDropDown, null)
                }
                DropdownMenu(language, { language = false }) {
                    Language.entries.forEach { item ->
                        DropdownMenuItem(modifier = Modifier.testTag("pick-" + item.tag), text = { Text(item.title) }, onClick = { language = false; model.switch(item) })
                    }
                }
            }
        }
        Art(false, if (height <= 680.dp) 132.dp else 196.dp)
        Text(str(R.string.motto), fontSize = if (width < 355.dp) 16.sp else 19.sp, fontWeight = FontWeight.Medium,
            color = Ink, modifier = Modifier.padding(horizontal = 16.dp), textAlign = TextAlign.Center)
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CardBox {
                Row {
                    listOf(R.string.sign_in, R.string.sign_up).forEachIndexed { index, id ->
                        val selected = register == (index == 1)
                        TextButton(onClick = { register = index == 1 }, modifier = Modifier.weight(1f), enabled = !model.busy) {
                            Text(str(id), color = if (selected) Ink else Soft, fontWeight = if (selected) FontWeight.Bold
                                else FontWeight.Normal, fontSize = if (selected) 21.sp else 16.sp)
                        }
                    }
                }
                AnimatedVisibility(register) { Input(user, R.string.name, 64) { user = it } }
                Input(number, R.string.phone, 16, KeyboardType.Phone) { number = it }
                Input(password, R.string.password, 32, KeyboardType.Password) { password = it }
                if (edit || server.isBlank() && !BuildConfig.DEBUG) {
                    Input(server, R.string.server, 250, KeyboardType.Uri) { edit = true; server = it }
                    Text(str(R.string.server_hint), color = Soft, fontSize = 12.sp)
                }
                Primary(str(if (register) R.string.start else R.string.sign_in), !model.busy, {
                    model.authenticate(server, number.trim(), password, if (register) user.trim() else null)
                })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { edit = !edit }, enabled = !model.busy) { Text(str(R.string.server), color = Soft) }
                if (BuildConfig.DEBUG) TextButton(onClick = model::preview, enabled = !model.busy) { Text(str(R.string.demo)) }
            }
        }
    }
}
