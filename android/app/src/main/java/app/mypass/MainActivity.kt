package app.mypass

import android.app.Activity
import android.app.LocaleManager
import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val handler = Handler(Looper.getMainLooper())
    private val lockRunnable = Runnable { viewModel.lock() }

    // Development-only switch used for visual verification on the tablet.
    // The release build must keep this false.
    private val allowScreenCapture = BuildConfig.DEBUG

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.queueShortcut(intent?.action)
        viewModel.queueOpenItem(intent?.getStringExtra("item_id"))
        viewModel.addSharedUris(intent.sharedUris())
        intent?.data?.let { uri -> viewModel.handlePairingLink(uri.toString()) }
        if (!allowScreenCapture) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
        }
        enableEdgeToEdge()
        Reminders.schedule(this)
        Reminders.checkNow(this)
        FamilyNotifier.schedule(this)
        setContent {
            val state by viewModel.state.collectAsState()
            val baseDensity = LocalDensity.current

            LaunchedEffect(state.screen, state.pendingShortcut) {
                if (state.pendingShortcut != null && state.screen !in setOf(
                        Screen.Loading,
                        Screen.Login,
                        Screen.Pair,
                        Screen.PinSetup,
                        Screen.TwoFactor,
                        Screen.RecoverVault,
                        Screen.Locked,
                    )
                ) {
                    viewModel.consumeShortcut()
                }
            }

            LaunchedEffect(state.screen, state.pendingOpenItemId, state.items) {
                if (state.pendingOpenItemId != null &&
                    state.items.any { it.id == state.pendingOpenItemId } &&
                    state.screen !in setOf(
                        Screen.Loading,
                        Screen.Login,
                        Screen.Pair,
                        Screen.PinSetup,
                        Screen.TwoFactor,
                        Screen.RecoverVault,
                        Screen.Locked,
                    )
                ) {
                    viewModel.consumeOpenItem()
                }
            }

            LaunchedEffect(state.screen, state.sharedFiles) {
                if (state.sharedFiles.isNotEmpty() &&
                    state.screen !in setOf(
                        Screen.Loading,
                        Screen.Login,
                        Screen.Pair,
                        Screen.PinSetup,
                        Screen.TwoFactor,
                        Screen.RecoverVault,
                        Screen.Locked,
                        Screen.ShareImport,
                    )
                ) {
                    viewModel.openShareImport()
                }
            }

            MyPassTheme(themeMode = state.themeMode) {
                val isDarkTheme = MpTheme.isDark
                val currentView = LocalView.current
                LaunchedEffect(isDarkTheme) {
                    val activity = currentView.context as? Activity ?: return@LaunchedEffect
                    WindowCompat.getInsetsController(activity.window, currentView).apply {
                        isAppearanceLightStatusBars = !isDarkTheme
                        isAppearanceLightNavigationBars = !isDarkTheme
                    }
                }
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = baseDensity.density,
                        fontScale = baseDensity.fontScale * if (state.simpleMode || state.easyMode) 1.2f else 1f,
                    ),
                ) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MpColors.Background) {
                        BackHandler(
                            enabled = state.screen == Screen.Viewer ||
                                state.screen == Screen.Family ||
                                state.screen == Screen.Scan ||
                                state.screen == Screen.Settings ||
                                state.screen == Screen.Passes ||
                                state.screen == Screen.PassEditor ||
                                state.screen == Screen.Credentials ||
                                state.screen == Screen.CredentialEditor ||
                                state.screen == Screen.Medical ||
                                state.screen == Screen.MedicalEditor ||
                                state.screen == Screen.Insurance ||
                                state.screen == Screen.InsuranceEditor ||
                                state.screen == Screen.Trash ||
                                state.screen == Screen.Search ||
                                state.screen == Screen.ShareImport ||
                                state.screen == Screen.Backup ||
                                state.screen == Screen.Notifications,
                        ) {
                            when (state.screen) {
                                Screen.Viewer -> viewModel.closeViewer()
                                Screen.Scan -> viewModel.backFromScan()
                                Screen.PassEditor -> viewModel.discardPassDraft()
                                Screen.CredentialEditor -> viewModel.discardCredentialDraft()
                                Screen.MedicalEditor -> viewModel.discardMedicalDraft()
                                Screen.InsuranceEditor -> viewModel.discardInsuranceDraft()
                                Screen.Notifications -> viewModel.closeNotifications()
                                Screen.Credentials, Screen.Medical, Screen.Insurance -> viewModel.backToVault()
                                Screen.Trash -> viewModel.openSettings()
                                Screen.Search -> viewModel.closeSearch()
                                Screen.ShareImport -> viewModel.discardSharedFiles()
                                Screen.Backup -> viewModel.openSettings()
                                else -> viewModel.backToHome()
                            }
                        }
                        MyPassApp(state = state, viewModel = viewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.queueShortcut(intent.action)
        viewModel.queueOpenItem(intent.getStringExtra("item_id"))
        viewModel.addSharedUris(intent.sharedUris())
        intent.data?.let { uri -> viewModel.handlePairingLink(uri.toString()) }
    }

    override fun onStart() {
        super.onStart()
        handler.removeCallbacks(lockRunnable)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    override fun onStop() {
        super.onStop()
        handler.postDelayed(lockRunnable, 60_000)
    }
}

@Composable
private fun MyPassApp(state: UiState, viewModel: MainViewModel) {
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.addDocument(uri)
        }
    }

    val showBottomBar = state.screen in setOf(
        Screen.Home,
        Screen.Vault,
        Screen.Passes,
        Screen.Credentials,
        Screen.Medical,
        Screen.Insurance,
        Screen.Settings,
    )

    LaunchedEffect(state.status, state.screen) {
        if (state.status != null && state.screen in setOf(Screen.Home, Screen.Vault, Screen.Passes, Screen.Credentials, Screen.Medical, Screen.Insurance, Screen.Settings)) {
            delay(3500)
            viewModel.clearStatus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MpColors.Background)
            .safeDrawingPadding()
            .imePadding(),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = state.screen,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180)) togetherWith
                        fadeOut(animationSpec = tween(120))
                },
                label = "screen",
            ) { screen ->
                when (screen) {
                    Screen.Loading -> LoadingScreen()
                    Screen.Login -> LoginScreen(state = state, viewModel = viewModel)
                    Screen.Pair -> PairScreen(state = state, viewModel = viewModel)
                    Screen.PinSetup -> PinSetupScreen(state = state, viewModel = viewModel)
                    Screen.TwoFactor -> TwoFactorScreen(state = state, viewModel = viewModel)
                    Screen.RecoverVault -> RecoverVaultScreen(state = state, viewModel = viewModel)
                    Screen.Locked -> LockedScreen(state = state, viewModel = viewModel)
                    Screen.Home -> HomeScreen(state = state, viewModel = viewModel)
                    Screen.Vault -> VaultScreen(
                        state = state,
                        viewModel = viewModel,
                        onAdd = { filePicker.launch(arrayOf("application/pdf", "image/*")) },
                    )
                    Screen.Passes -> PassesScreen(state = state, viewModel = viewModel)
                    Screen.PassEditor -> PassEditorScreen(state = state, viewModel = viewModel)
                    Screen.Credentials -> CredentialsScreen(state = state, viewModel = viewModel)
                    Screen.CredentialEditor -> CredentialEditorScreen(state = state, viewModel = viewModel)
                    Screen.Medical -> MedicalScreen(state = state, viewModel = viewModel)
                    Screen.MedicalEditor -> MedicalEditorScreen(state = state, viewModel = viewModel)
                    Screen.Insurance -> InsuranceScreen(state = state, viewModel = viewModel)
                    Screen.InsuranceEditor -> InsuranceEditorScreen(state = state, viewModel = viewModel)
                    Screen.Family -> FamilyScreen(state = state, viewModel = viewModel)
                    Screen.Trash -> TrashScreen(state = state, viewModel = viewModel)
                    Screen.Search -> SearchScreen(state = state, viewModel = viewModel)
                    Screen.ShareImport -> ShareImportScreen(state = state, viewModel = viewModel)
                    Screen.Backup -> BackupScreen(state = state, viewModel = viewModel)
                    Screen.Scan -> ScannerScreen(state = state, viewModel = viewModel)
                    Screen.Settings -> SettingsScreen(state = state, viewModel = viewModel)
                    Screen.Notifications -> NotificationsScreen(state = state, viewModel = viewModel)
                    Screen.Viewer -> ViewerScreen(state = state, viewModel = viewModel)
                }
            }
        }
        if (showBottomBar) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                MpBottomBar(screen = state.screen, viewModel = viewModel)
            }
        }
    }

    if (state.showUpdateDialog) {
        UpdateDialog(state = state, viewModel = viewModel)
    }

    state.pendingPrompt?.let { prompt ->
        FamilyPromptDialog(
            prompt = prompt,
            total = state.pendingPromptTotal,
            onAccept = viewModel::acceptFamilyPrompt,
            onDecline = viewModel::declineFamilyPrompt,
            onDismiss = viewModel::dismissFamilyPrompt,
        )
    }
}

@Composable
private fun FamilyPromptDialog(
    prompt: FamilyPrompt,
    total: Int,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onDismiss: () -> Unit,
) {
    val icon = when (prompt.type) {
        "contact" -> Icons.Filled.Person
        "request" -> Icons.Filled.Email
        else -> Icons.Filled.Send
    }

    MpDialog(
        onDismissRequest = onDismiss,
        header = {
            MpDialogHeader(
                icon = icon,
                title = prompt.title,
                subtitle = if (total > 1) {
                    stringResource(R.string.family_prompt_progress, total)
                } else {
                    stringResource(R.string.family_prompt_new)
                },
                onClose = onDismiss,
            )
        },
        actions = {
            MpButton(
                text = prompt.acceptLabel,
                onClick = onAccept,
                fillWidth = true,
            )
            MpButton(
                text = prompt.declineLabel,
                onClick = onDecline,
                variant = MpButtonVariant.Danger,
                fillWidth = true,
            )
            MpButton(
                text = stringResource(R.string.not_now),
                onClick = onDismiss,
                variant = MpButtonVariant.Quiet,
                fillWidth = true,
            )
        },
    ) {
        Text(
            text = prompt.message,
            style = MaterialTheme.typography.bodyLarge,
            color = MpColors.OnSurface,
        )
        if (prompt.detail.isNotBlank()) {
            MpCallout(text = prompt.detail, tone = MpCalloutTone.Info)
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            MpLogo()
            CircularProgressIndicator(color = MpColors.Primary)
            Text(
                text = stringResource(R.string.loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MpColors.OnSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AuthShell(content: @Composable () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MpColors.Background),
    ) {
        val wide = maxWidth >= 900.dp

        if (wide) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(0.96f)
                        .fillMaxHeight()
                        .background(MpGradients.BrandDeep),
                ) {
                    val authAccent = MpColors.Accent
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = authAccent.copy(alpha = 0.2f),
                            radius = size.minDimension * 0.34f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.96f, size.height * 0.04f),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.05f),
                            radius = size.minDimension * 0.56f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.02f, size.height * 1.02f),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(44.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        MpLogo(inverse = true)
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.1f),
                            ) {
                                Text(
                                    text = stringResource(R.string.auth_wallet_eyebrow),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.auth_brand_title),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                            )
                            Text(
                                text = stringResource(R.string.auth_brand_subtitle),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MpColors.PrimaryFixed,
                            )
                            AuthPassStack()
                            AuthFeature(Icons.Filled.Lock, stringResource(R.string.auth_feature_encryption), stringResource(R.string.auth_feature_encryption_help))
                            AuthFeature(Icons.Filled.Phone, stringResource(R.string.auth_feature_devices), stringResource(R.string.auth_feature_devices_help))
                        }
                        Text(
                            text = stringResource(R.string.auth_brand_footer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MpColors.PrimaryFixed.copy(alpha = 0.8f),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1.04f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(modifier = Modifier.widthIn(max = 580.dp)) {
                        content()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MpLogo()
                }
                Spacer(modifier = Modifier.height(18.dp))
                MpHeroPanel(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Text(
                        text = stringResource(R.string.auth_wallet_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.auth_wallet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MpColors.PrimaryFixed,
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Box(modifier = Modifier.widthIn(max = 560.dp)) {
                    content()
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun AuthPassStack() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp),
        contentAlignment = Alignment.Center,
    ) {
        MiniPassCard(
            eyebrow = stringResource(R.string.auth_demo_membership),
            title = stringResource(R.string.auth_demo_member_title),
            subtitle = stringResource(R.string.auth_demo_member_subtitle),
            gradient = Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF0C6B51))),
            modifier = Modifier
                .offset(y = 58.dp)
                .rotate(-5f),
        )
        MiniPassCard(
            eyebrow = stringResource(R.string.auth_demo_event),
            title = stringResource(R.string.auth_demo_event_title),
            subtitle = stringResource(R.string.auth_demo_event_subtitle),
            gradient = Brush.linearGradient(listOf(Color(0xFF3B1D6E), Color(0xFF5B2AA0))),
            modifier = Modifier
                .offset(x = 34.dp, y = -10.dp)
                .rotate(3f),
        )
        MiniPassCard(
            eyebrow = stringResource(R.string.auth_demo_boarding),
            title = "MAD  →  MEX",
            subtitle = stringResource(R.string.auth_demo_flight_subtitle),
            gradient = Brush.linearGradient(listOf(Color(0xFF0C2340), Color(0xFF1B3A5C))),
            modifier = Modifier
                .offset(y = -76.dp)
                .rotate(-2f),
        )
    }
}

@Composable
private fun MiniPassCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    gradient: Brush,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.width(310.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 14.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        letterSpacing = 1.2.sp,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
                        Text(
                            text = "My Pass",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.66f),
                )
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    repeat(18) { index ->
                        Box(
                            modifier = Modifier
                                .width(if (index % 3 == 0) 3.dp else 2.dp)
                                .height(22.dp)
                                .background(Color.White.copy(alpha = if (index % 4 == 0) 0.8f else 0.5f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeature(icon: ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MpColors.PrimaryFixed)
        }
    }
}

@Composable
private fun AuthCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    state: UiState,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MpColors.Surface,
        border = BorderStroke(1.dp, MpColors.Border.copy(alpha = 0.9f)),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MpIconTile(icon = icon, size = 56)
                Spacer(modifier = Modifier.weight(1f))
                Surface(shape = CircleShape, color = MpColors.AccentSoft) {
                    Text(
                        text = "My Pass",
                        style = MaterialTheme.typography.labelSmall,
                        color = MpColors.AccentDeep,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MpColors.OnSurfaceVariant,
                )
            }
            MpStatusBanner(state.status, state.error)
            content()
        }
    }
}

@Composable
private fun LoginScreen(state: UiState, viewModel: MainViewModel) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AuthShell {
        AuthCard(
            icon = Icons.Filled.Lock,
            title = stringResource(R.string.sign_in),
            subtitle = stringResource(R.string.use_same_account),
            state = state,
        ) {
            MpTextField(
                value = email,
                onValueChange = { email = it },
                label = stringResource(R.string.email),
                placeholder = "correo@ejemplo.com",
                keyboardType = KeyboardType.Email,
            )
            MpPasswordField(
                value = password,
                onValueChange = { password = it },
                label = stringResource(R.string.password),
            )
            MpButton(
                text = stringResource(R.string.sign_in),
                onClick = { viewModel.login(email, password) },
                enabled = !state.busy,
                loading = state.busy,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MpColors.Primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.auth_login_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MpColors.OnSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TwoFactorScreen(state: UiState, viewModel: MainViewModel) {
    var code by remember(state.twoFactorToken) { mutableStateOf("") }
    var method by remember(state.twoFactorToken) {
        mutableStateOf(
            when {
                "totp" in state.twoFactorMethods -> "totp"
                "email" in state.twoFactorMethods -> "email"
                else -> "recovery"
            },
        )
    }

    AuthShell {
        AuthCard(
            icon = Icons.Filled.Lock,
            title = stringResource(R.string.two_factor),
            subtitle = when (method) {
                "recovery" -> stringResource(R.string.two_factor_recovery_hint)
                "email" -> stringResource(R.string.two_factor_email_hint, state.email)
                else -> stringResource(R.string.two_factor_totp_hint)
            },
            state = state,
        ) {
            if (state.twoFactorMethods.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if ("totp" in state.twoFactorMethods) {
                        MpFilterChip("App", method == "totp") { method = "totp"; code = "" }
                    }
                    if ("email" in state.twoFactorMethods) {
                        MpFilterChip("Correo", method == "email") { method = "email"; code = "" }
                    }
                    if ("recovery" in state.twoFactorMethods) {
                        MpFilterChip("Recuperación", method == "recovery") { method = "recovery"; code = "" }
                    }
                }
            }

            MpTextField(
                value = code,
                onValueChange = { text ->
                    code = if (method == "recovery") {
                        text.take(24)
                    } else {
                        text.filter { it.isDigit() }.take(6)
                    }
                },
                label = stringResource(if (method == "recovery") R.string.recovery_code else R.string.code),
                keyboardType = if (method == "recovery") KeyboardType.Text else KeyboardType.Number,
            )

            MpButton(
                text = stringResource(R.string.verify),
                onClick = { viewModel.verifyTwoFactor(code, method) },
                enabled = !state.busy && code.isNotBlank(),
                loading = state.busy,
                modifier = Modifier.fillMaxWidth(),
            )

            if (method == "email") {
                MpButton(
                    text = stringResource(R.string.send_email_code),
                    onClick = viewModel::sendTwoFactorEmail,
                    variant = MpButtonVariant.Secondary,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            MpTextButton(
                text = stringResource(R.string.back),
                onClick = viewModel::cancelTwoFactor,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun RecoverVaultScreen(state: UiState, viewModel: MainViewModel) {
    var code by remember { mutableStateOf("") }

    AuthShell {
        AuthCard(
            icon = Icons.Filled.Email,
            title = stringResource(R.string.recover_vault_title),
            subtitle = if (state.recoveryEmail.isNotBlank()) {
                stringResource(R.string.recover_vault_email_hint, state.recoveryEmail)
            } else {
                stringResource(R.string.recover_vault_hint)
            },
            state = state,
        ) {
            MpTextField(
                value = code,
                onValueChange = { value -> code = value.filter(Char::isDigit).take(6) },
                label = stringResource(R.string.recovery_code),
                keyboardType = KeyboardType.Number,
            )
            MpButton(
                text = stringResource(R.string.verify_recovery_code),
                onClick = { viewModel.verifyVaultRecovery(code) },
                enabled = !state.busy && code.length == 6,
                loading = state.busy,
                modifier = Modifier.fillMaxWidth(),
            )
            MpButton(
                text = stringResource(R.string.send_another_code),
                onClick = viewModel::startVaultRecovery,
                variant = MpButtonVariant.Secondary,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            )
            MpTextButton(
                text = stringResource(R.string.cancel),
                onClick = viewModel::cancelVaultRecovery,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun PairScreen(state: UiState, viewModel: MainViewModel) {
    var code by remember { mutableStateOf("") }
    var showCode by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val emptyLink = stringResource(R.string.pairing_link_empty)
    val pasteButton = stringResource(R.string.pairing_paste_button)

    AuthShell {
        AuthCard(
            icon = Icons.Filled.Phone,
            title = stringResource(R.string.connect_computer),
            subtitle = stringResource(R.string.pairing_hint),
            state = state,
        ) {
            if (state.pairingWaiting) {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.pairing_waiting),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MpColors.OnSurfaceVariant,
                        )
                        MpButton(
                            text = stringResource(R.string.pairing_cancel_wait),
                            onClick = viewModel::cancelPairing,
                            variant = MpButtonVariant.Secondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                MpButton(
                    text = stringResource(R.string.pairing_scan_button),
                    onClick = viewModel::openPairingScanner,
                    enabled = !state.busy,
                    loading = state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                MpButton(
                    text = pasteButton,
                    onClick = {
                        val text = clipboard.getText()?.text?.trim().orEmpty()
                        if (text.isBlank()) {
                            viewModel.showError(emptyLink)
                        } else {
                            viewModel.claimPairingLink(text)
                        }
                    },
                    variant = MpButtonVariant.Secondary,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                MpTextButton(
                    text = stringResource(
                        if (showCode) R.string.pairing_code_hide else R.string.pairing_code_toggle,
                    ),
                    onClick = { showCode = !showCode },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                if (showCode) {
                    MpTextField(
                        value = code,
                        onValueChange = { value -> code = value.filter(Char::isDigit).take(6) },
                        label = stringResource(R.string.six_digit_code),
                        keyboardType = KeyboardType.Number,
                    )
                    MpButton(
                        text = stringResource(R.string.connect_phone),
                        onClick = { viewModel.joinPairing(code) },
                        enabled = !state.busy && code.length == 6,
                        loading = state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (state.recoveryEnabled) {
                MpButton(
                    text = stringResource(R.string.recover_vault_with_email),
                    onClick = viewModel::startVaultRecovery,
                    variant = MpButtonVariant.Secondary,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            MpTextButton(
                text = stringResource(R.string.use_another_account),
                onClick = viewModel::logout,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun PinSetupScreen(state: UiState, viewModel: MainViewModel) {
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }

    AuthShell {
        AuthCard(
            icon = Icons.Filled.Lock,
            title = stringResource(R.string.create_pin),
            subtitle = stringResource(R.string.pin_help),
            state = state,
        ) {
            MpPasswordField(
                value = pin,
                onValueChange = { value -> pin = value.filter(Char::isDigit).take(12) },
                label = stringResource(R.string.pin_hint),
                keyboardType = KeyboardType.NumberPassword,
            )
            MpPasswordField(
                value = confirmation,
                onValueChange = { value -> confirmation = value.filter(Char::isDigit).take(12) },
                label = stringResource(R.string.repeat_pin),
                keyboardType = KeyboardType.NumberPassword,
            )
            MpButton(
                text = stringResource(R.string.save_pin),
                onClick = { viewModel.setupPin(pin, confirmation) },
                enabled = !state.busy,
                loading = state.busy,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LockedScreen(state: UiState, viewModel: MainViewModel) {
    var pin by remember { mutableStateOf("") }
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val biometricReady = state.biometricEnabled &&
        activity != null &&
        BiometricUnlock.isAvailable(context)

    LaunchedEffect(state.error) {
        if (state.error != null) {
            pin = ""
        }
    }

    AuthShell {
        AuthCard(
            icon = Icons.Filled.Lock,
            title = stringResource(R.string.open_vault),
            subtitle = stringResource(R.string.locked_help),
            state = state,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MpColors.AccentSoft,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ticket),
                        contentDescription = null,
                        tint = MpColors.AccentDeep,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.locked_wallet_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MpColors.AccentDeep,
                        )
                        Text(
                            text = stringResource(R.string.locked_wallet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MpColors.OnSurfaceVariant,
                        )
                    }
                }
            }

            if (biometricReady) {
                MpButton(
                    text = stringResource(R.string.unlock_with_biometric),
                    onClick = { startBiometricUnlock(activity, viewModel) },
                    variant = MpButtonVariant.Secondary,
                    icon = Icons.Filled.Lock,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            MpPasswordField(
                value = pin,
                onValueChange = { value -> pin = value.filter(Char::isDigit).take(12) },
                label = stringResource(R.string.pin),
                keyboardType = KeyboardType.NumberPassword,
            )
            MpButton(
                text = stringResource(R.string.unlock),
                onClick = { viewModel.unlock(pin) },
                enabled = !state.busy,
                loading = state.busy,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.recoveryEnabled) {
                MpTextButton(
                    text = stringResource(R.string.forgot_pin_recover),
                    onClick = viewModel::startVaultRecovery,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            MpTextButton(
                text = stringResource(R.string.sign_out),
                onClick = viewModel::logout,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

private fun startBiometricUnlock(activity: FragmentActivity, viewModel: MainViewModel) {
    val iv = viewModel.biometricIv()
    if (iv == null) {
        viewModel.showError(activity.getString(R.string.error_biometric_unavailable))
        return
    }

    runCatching {
        BiometricUnlock.decryptCipher(android.util.Base64.decode(iv, android.util.Base64.NO_WRAP))
    }.onSuccess { cipher ->
        BiometricUnlock.showPrompt(
            activity = activity,
            cipher = cipher,
            title = activity.getString(R.string.open_vault),
            subtitle = activity.getString(R.string.biometric_subtitle),
            onSuccess = viewModel::unlockWithBiometric,
            onError = { errorCode ->
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED -> Unit
                    else -> viewModel.showError(activity.getString(R.string.error_biometric_failed))
                }
            },
        )
    }.onFailure {
        viewModel.disableBiometric()
        viewModel.showError(activity.getString(R.string.error_biometric_failed))
    }
}

private fun startBiometricEnrollment(activity: FragmentActivity, viewModel: MainViewModel) {
    runCatching { BiometricUnlock.encryptCipher() }
        .onSuccess { cipher ->
            BiometricUnlock.showPrompt(
                activity = activity,
                cipher = cipher,
                title = activity.getString(R.string.biometric_title),
                subtitle = activity.getString(R.string.biometric_subtitle),
                onSuccess = viewModel::enableBiometric,
                onError = { errorCode ->
                    when (errorCode) {
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED -> Unit
                        else -> viewModel.showError(activity.getString(R.string.error_biometric_failed))
                    }
                },
            )
        }
        .onFailure {
            viewModel.showError(activity.getString(R.string.error_biometric_failed))
        }
}

@Composable
private fun VaultScreen(
    state: UiState,
    viewModel: MainViewModel,
    onAdd: () -> Unit,
) {
    var shareItem by remember { mutableStateOf<UiItem?>(null) }
    var manageSharesItem by remember { mutableStateOf<UiItem?>(null) }
    var expiryItem by remember { mutableStateOf<UiItem?>(null) }
    var deleteItem by remember { mutableStateOf<UiItem?>(null) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var selectedDocumentId by remember { mutableStateOf<String?>(null) }
    var revealDocumentId by remember { mutableStateOf<String?>(null) }
    val acceptedContacts = state.contacts.filter { it.status == "accepted" }
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {}

    LaunchedEffect(Unit) {
        if (
            android.os.Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val vaultItems = remember(state.items) {
        state.items.filter { it.pass == null && it.credential == null && it.medical == null && it.insurance == null }
    }
    val visibleItems = remember(vaultItems, search, filter) {
        val query = search.trim()
        vaultItems.filter { item ->
            (filter == "all" || item.type == filter) &&
                (
                    query.isBlank() ||
                        item.title.contains(query, ignoreCase = true) ||
                        item.originalName.contains(query, ignoreCase = true) ||
                        item.ocrText.contains(query, ignoreCase = true)
                    )
        }
    }

    LaunchedEffect(visibleItems.map { it.id }) {
        if (selectedDocumentId != null && visibleItems.none { it.id == selectedDocumentId }) {
            selectedDocumentId = null
        }
    }
    val selectedDocumentIndex = visibleItems.indexOfFirst { it.id == selectedDocumentId }
        .takeIf { it >= 0 }

    val expiring = remember(vaultItems) {
        vaultItems.filter { item ->
            val date = item.expiresAt?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
            date != null && ChronoUnit.DAYS.between(LocalDate.now(), date) <= 30
        }
    }

    if (shareItem != null) {
        ShareDialog(
            item = shareItem!!,
            contacts = acceptedContacts,
            onDismiss = { shareItem = null },
            onSend = { contactId, mode ->
                viewModel.sendShare(shareItem!!, contactId, mode)
                shareItem = null
            },
        )
    }

    manageSharesItem?.let { item ->
        ManageSharesDialog(
            itemId = item.id,
            itemTitle = item.title,
            shares = state.outgoingShares,
            canShare = acceptedContacts.isNotEmpty(),
            onDismiss = { manageSharesItem = null },
            onShare = {
                shareItem = item
                manageSharesItem = null
            },
            onRevoke = viewModel::revokeShare,
        )
    }

    if (expiryItem != null) {
        ExpiryDialog(
            item = expiryItem!!,
            onDismiss = { expiryItem = null },
            onSave = { date ->
                viewModel.setExpiry(expiryItem!!, date)
                expiryItem = null
            },
        )
    }

    if (deleteItem != null) {
        ConfirmDialog(
            title = stringResource(R.string.confirm_delete_title),
            message = stringResource(R.string.confirm_delete_body),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                viewModel.deleteItem(deleteItem!!)
                deleteItem = null
            },
            onDismiss = { deleteItem = null },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        MpTopBar(
            state = state,
            onLock = viewModel::lock,
            onSettings = viewModel::openSettings,
            onLogout = viewModel::logout,
            onNotifications = viewModel::openNotifications,
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = if (state.simpleMode) 560.dp else 300.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    VaultSectionTabs(
                        current = "documents",
                        onDocuments = {},
                        onCredentials = viewModel::openCredentials,
                        onMedical = viewModel::openMedical,
                        onInsurance = viewModel::openInsurance,
                    )
                    VaultStatusCard(state)
                    MpStatusBanner(state.status, state.error)
                    VaultActions(
                        busy = state.busy,
                        onAdd = onAdd,
                        onScan = viewModel::openScanner,
                        onSync = viewModel::sync,
                    )
                }
            }

            if (vaultItems.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    MpTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = stringResource(R.string.search_documents),
                        modifier = Modifier.fillMaxWidth(),
                        trailingContent = {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                                tint = MpColors.OnSurfaceVariant,
                            )
                        },
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MpFilterChip(stringResource(R.string.all_documents), filter == "all") { filter = "all" }
                        MpFilterChip(stringResource(R.string.document), filter == "document") { filter = "document" }
                        MpFilterChip(stringResource(R.string.ticket), filter == "ticket") { filter = "ticket" }
                        MpFilterChip(stringResource(R.string.card), filter == "card") { filter = "card" }
                        MpFilterChip(stringResource(R.string.other), filter == "other") { filter = "other" }
                    }
                }

                if (expiring.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ExpiryBanner(count = expiring.size)
                    }
                }
            }

            if (vaultItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    MpEmptyState(
                        icon = Icons.Filled.List,
                        title = stringResource(R.string.no_documents),
                        subtitle = stringResource(R.string.no_documents_subtitle),
                    )
                }
            } else if (visibleItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    MpEmptyState(
                        icon = Icons.Filled.Search,
                        title = stringResource(R.string.no_search_results, search.trim().ifBlank { stringResource(R.string.all_documents) }),
                    )
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    MpCascadeStack(selectedIndex = selectedDocumentIndex) {
                        visibleItems.forEachIndexed { index, item ->
                            if (index == selectedDocumentIndex) {
                                MpRevealOnSelection(
                                    selectionKey = if (revealDocumentId == item.id) item.id else null,
                                    onRevealed = { revealDocumentId = null },
                                ) {
                                    DocumentFlipCard(
                                        item = item,
                                        hasContacts = acceptedContacts.isNotEmpty(),
                                        shared = state.isItemShared(item.id),
                                        onOpen = { viewModel.openItem(item) },
                                        onShare = { shareItem = item },
                                        onManageShares = { manageSharesItem = item },
                                        onExpiry = { expiryItem = item },
                                        onDelete = { deleteItem = item },
                                    )
                                }
                            } else {
                                DocumentCompactCard(
                                    item = item,
                                    shared = state.isItemShared(item.id),
                                    onClick = {
                                        selectedDocumentId = item.id
                                        revealDocumentId = item.id
                                    },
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
private fun VaultActions(
    busy: Boolean,
    onAdd: () -> Unit,
    onScan: () -> Unit,
    onSync: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stacked = maxWidth < 600.dp
        val compactPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)

        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MpButton(
                    text = stringResource(R.string.add_document),
                    onClick = onAdd,
                    icon = Icons.Filled.Add,
                    enabled = !busy,
                    fillWidth = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MpButton(
                        text = stringResource(R.string.scan),
                        onClick = onScan,
                        variant = MpButtonVariant.Secondary,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        contentPadding = compactPadding,
                    )
                    MpButton(
                        text = stringResource(R.string.sync),
                        onClick = onSync,
                        variant = MpButtonVariant.Quiet,
                        icon = Icons.Filled.Refresh,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        contentPadding = compactPadding,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MpButton(
                    text = stringResource(R.string.add),
                    onClick = onAdd,
                    icon = Icons.Filled.Add,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    contentPadding = compactPadding,
                )
                MpButton(
                    text = stringResource(R.string.scan),
                    onClick = onScan,
                    variant = MpButtonVariant.Secondary,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    contentPadding = compactPadding,
                )
                MpButton(
                    text = stringResource(R.string.sync),
                    onClick = onSync,
                    variant = MpButtonVariant.Quiet,
                    icon = Icons.Filled.Refresh,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    contentPadding = compactPadding,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VaultStatusCard(state: UiState) {
    MpCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MpIconTile(icon = Icons.Filled.Lock, size = 56)
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(stringResource(R.string.vault), style = MaterialTheme.typography.headlineSmall)
                    MpBadge(
                        text = stringResource(R.string.vault_open_badge),
                        tone = MpBadgeTone.Primary,
                    )
                }
                Text(
                    text = state.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MpColors.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.vault_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MpColors.OnSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun ExpiryBanner(count: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MpColors.SecondaryFixed,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = MpColors.OnSecondaryFixed)
            Column {
                Text(
                    text = stringResource(R.string.expiry_soon_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MpColors.OnSecondaryFixed,
                )
                Text(
                    text = if (count == 1) {
                        stringResource(R.string.expiry_soon_count_one, count)
                    } else {
                        stringResource(R.string.expiry_soon_count, count)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MpColors.OnSecondaryFixed,
                )
            }
        }
    }
}

@Composable
private fun DocumentCompactCard(
    item: UiItem,
    shared: Boolean,
    onClick: () -> Unit,
) {
    MpCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DocumentHeader(item, shared = shared)
            val preview = item.ocrText.lineSequence().firstOrNull()?.trim()?.take(110).orEmpty()
            if (preview.isNotBlank()) {
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MpColors.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DocumentFlipCard(
    item: UiItem,
    hasContacts: Boolean,
    shared: Boolean,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onManageShares: () -> Unit,
    onExpiry: () -> Unit,
    onDelete: () -> Unit,
) {
    MpFlipCard(
        itemKey = item.id,
        shape = MaterialTheme.shapes.large,
        containerColor = MpColors.Surface,
        front = { onFlip ->
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DocumentHeader(item, shared = shared)
                val preview = item.ocrText.lineSequence().firstOrNull()?.trim()?.take(180).orEmpty()
                if (preview.isNotBlank()) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MpColors.OnSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    MpFlipButton(
                        text = stringResource(R.string.view_back),
                        onClick = onFlip,
                    )
                }
            }
        },
        back = { onFlipBack ->
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DocumentHeader(item, shared = shared)
                if (item.ocrText.isNotBlank()) {
                    Text(
                        text = item.ocrText.take(700),
                        style = MaterialTheme.typography.bodySmall,
                        color = MpColors.OnSurfaceVariant,
                        maxLines = 10,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                MpDivider()
                DocumentActions(
                    item = item,
                    hasContacts = hasContacts,
                    shared = shared,
                    onOpen = onOpen,
                    onShare = onShare,
                    onManageShares = onManageShares,
                    onExpiry = onExpiry,
                    onDelete = onDelete,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    MpFlipButton(
                        text = stringResource(R.string.back_to_front),
                        onClick = onFlipBack,
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DocumentHeader(item: UiItem, shared: Boolean = false) {
    val expiry = expiryLabel(item.expiresAt)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ItemTypeIcon(type = item.type)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = typeLabel(item.type),
                style = MaterialTheme.typography.labelSmall,
                color = MpColors.Primary,
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                if (shared) {
                    MpBadge(stringResource(R.string.shared), MpBadgeTone.Primary)
                }
                if (item.pendingUpload) {
                    MpBadge(stringResource(R.string.pending_upload), MpBadgeTone.Warning)
                }
                if (item.blobId != null && !item.isOfflineAvailable) {
                    MpBadge(stringResource(R.string.offline_online_only), MpBadgeTone.Neutral)
                }
                if (expiry != null) {
                    val expired = item.expiresAt?.let { value ->
                        runCatching { LocalDate.parse(value.take(10)).isBefore(LocalDate.now()) }
                            .getOrDefault(false)
                    } ?: false
                    MpBadge(
                        text = expiry,
                        tone = if (expired) MpBadgeTone.Danger else MpBadgeTone.Warning,
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentActions(
    item: UiItem,
    hasContacts: Boolean,
    shared: Boolean,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onManageShares: () -> Unit,
    onExpiry: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onOpen) {
            Text(stringResource(R.string.open), style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.weight(1f))
        if (shared) {
            MpIconButton(Icons.Filled.Share, stringResource(R.string.manage_shares), onManageShares, tint = MpColors.Primary)
        }
        if (hasContacts) {
            MpIconButton(Icons.Filled.Send, stringResource(R.string.send), onShare, tint = MpColors.Primary)
        }
        MpIconButton(Icons.Filled.DateRange, stringResource(R.string.expiry), onExpiry, tint = MpColors.Primary)
        MpIconButton(Icons.Filled.Delete, stringResource(R.string.delete), onDelete, tint = MpColors.Error)
    }
}

@Composable
internal fun ItemTypeIcon(type: String, size: Int = 46) {
    val painter = when (type) {
        "ticket" -> painterResource(R.drawable.ic_ticket)
        "card", "medical_card" -> painterResource(R.drawable.ic_card)
        "insurance" -> painterResource(R.drawable.ic_insurance)
        else -> painterResource(R.drawable.ic_document)
    }
    MpIconTile(painter = painter, size = size)
}

@Composable
private fun typeLabel(type: String): String = when (type) {
    "ticket" -> stringResource(R.string.ticket)
    "card" -> stringResource(R.string.card)
    "credential" -> stringResource(R.string.credentials)
    "medical_card" -> stringResource(R.string.medical_card)
    "insurance" -> stringResource(R.string.insurance)
    "other" -> stringResource(R.string.other)
    else -> stringResource(R.string.document)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ContactCard(
    contact: UiContact,
    onAccept: () -> Unit,
    onBlock: () -> Unit,
) {
    MpCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MpAvatar(contact.name, size = 46)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = contact.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MpColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MpBadge(
                            text = when (contact.status) {
                                "accepted" -> stringResource(R.string.accepted)
                                "pending" -> stringResource(R.string.pending)
                                else -> contact.status
                            },
                            tone = when (contact.status) {
                                "accepted" -> MpBadgeTone.Primary
                                "pending" -> MpBadgeTone.Warning
                                else -> MpBadgeTone.Neutral
                            },
                        )
                        if (contact.status == "pending") {
                            MpBadge(
                                text = if (contact.incoming) {
                                    stringResource(R.string.contact_incoming)
                                } else {
                                    stringResource(R.string.contact_outgoing)
                                },
                                tone = MpBadgeTone.Neutral,
                            )
                        }
                    }
                }
            }

            val statusText = when {
                contact.status == "accepted" -> stringResource(R.string.contact_ready)
                contact.status == "pending" && contact.incoming -> stringResource(R.string.contact_accept_hint)
                contact.status == "pending" -> stringResource(R.string.contact_waiting)
                else -> stringResource(R.string.contact_blocked)
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MpColors.OnSurfaceVariant,
            )

            if (contact.status == "pending" && contact.incoming) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MpButton(
                        text = stringResource(R.string.accept),
                        onClick = onAccept,
                        variant = MpButtonVariant.Primary,
                        modifier = Modifier.weight(1f),
                        compact = true,
                        maxLines = 1,
                    )
                    MpButton(
                        text = stringResource(R.string.block),
                        onClick = onBlock,
                        variant = MpButtonVariant.Danger,
                        modifier = Modifier.weight(1f),
                        compact = true,
                        maxLines = 1,
                    )
                }
            } else if (contact.status == "accepted") {
                TextButton(onClick = onBlock) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = MpColors.Error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.block_contact),
                        color = MpColors.Error,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OutgoingShareCard(
    share: UiShare,
    itemTitle: String?,
    onCancel: () -> Unit,
    onManage: (() -> Unit)? = null,
) {
    val typeName = when (share.itemType) {
        "ticket" -> stringResource(R.string.ticket)
        "medical_card" -> stringResource(R.string.medical_card)
        "credential" -> stringResource(R.string.credentials)
        "insurance" -> stringResource(R.string.insurance)
        else -> stringResource(R.string.document)
    }
    val title = itemTitle?.takeIf { it.isNotBlank() } ?: typeName
    val statusLabel = when (share.status) {
        "accepted" -> stringResource(R.string.share_status_accepted)
        "declined" -> stringResource(R.string.share_status_declined)
        "revoked" -> stringResource(R.string.share_status_revoked)
        "expired" -> stringResource(R.string.share_status_expired)
        else -> stringResource(R.string.share_status_pending)
    }
    val statusTone = when (share.status) {
        "accepted" -> MpBadgeTone.Primary
        "declined", "expired" -> MpBadgeTone.Danger
        "pending" -> MpBadgeTone.Warning
        else -> MpBadgeTone.Neutral
    }

    MpCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ItemTypeIcon(type = share.itemType, size = 44)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MpBadge(text = statusLabel, tone = statusTone)
                        MpBadge(
                            text = stringResource(if (share.mode == "transfer") R.string.transfer_label else R.string.copy_label),
                            tone = if (share.mode == "transfer") MpBadgeTone.Warning else MpBadgeTone.Neutral,
                        )
                    }
                }
            }

            Text(
                text = if (share.sender.isBlank()) {
                    stringResource(R.string.share_recipient_unknown)
                } else {
                    stringResource(R.string.sent_to, share.sender)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MpColors.OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (share.status == "pending" || onManage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onManage != null) {
                        MpButton(
                            text = stringResource(R.string.manage),
                            onClick = onManage,
                            variant = MpButtonVariant.Secondary,
                            compact = true,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (share.status == "pending") {
                        MpButton(
                            text = stringResource(R.string.cancel),
                            onClick = onCancel,
                            variant = MpButtonVariant.Danger,
                            compact = true,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShareCard(share: UiShare, onAccept: () -> Unit, onDecline: () -> Unit) {
    MpCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ItemTypeIcon(type = share.itemType, size = 44)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            when (share.itemType) {
                                "ticket" -> R.string.share_received_ticket
                                "medical_card" -> R.string.share_received_medical
                                "insurance" -> R.string.share_received_insurance
                                else -> R.string.share_received_document
                            },
                            share.sender,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    MpBadge(
                        text = stringResource(if (share.mode == "transfer") R.string.transfer_label else R.string.copy_label),
                        tone = if (share.mode == "transfer") MpBadgeTone.Warning else MpBadgeTone.Neutral,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MpButton(
                    text = stringResource(R.string.accept),
                    onClick = onAccept,
                    modifier = Modifier.weight(1f),
                )
                MpButton(
                    text = stringResource(R.string.decline),
                    onClick = onDecline,
                    variant = MpButtonVariant.Danger,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun ShareRequestCard(request: UiShareRequest, onDecline: () -> Unit, onCancel: () -> Unit) {
    MpCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MpBadge(
                text = stringResource(if (request.incoming) R.string.request_incoming_badge else R.string.request_outgoing_badge),
                tone = if (request.incoming) MpBadgeTone.Primary else MpBadgeTone.Neutral,
            )
            Text(
                text = if (request.incoming) {
                    stringResource(R.string.request_incoming, request.person, request.documentType)
                } else {
                    stringResource(R.string.request_outgoing, request.documentType, request.person)
                },
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = request.purpose,
                style = MaterialTheme.typography.bodySmall,
                color = MpColors.OnSurfaceVariant,
            )
            if (request.incoming) {
                Text(
                    text = stringResource(R.string.request_send_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MpColors.OnSurfaceVariant,
                )
                MpButton(
                    text = stringResource(R.string.decline),
                    onClick = onDecline,
                    variant = MpButtonVariant.Danger,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                MpButton(
                    text = stringResource(R.string.cancel),
                    onClick = onCancel,
                    variant = MpButtonVariant.Danger,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsScreen(state: UiState, viewModel: MainViewModel) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val currentLanguage = LocalConfiguration.current.locales[0]?.language.orEmpty()
    val biometricAvailable = activity != null && BiometricUnlock.isAvailable(context)
    var showPinDialog by remember { mutableStateOf(false) }
    var showOfflineFreeDialog by remember { mutableStateOf(false) }
    val avatarPhoto = rememberAvatarBitmap(state.avatarPath, state.avatarVersion)
    val hasAvatar = state.avatarUrl.isNotBlank() || state.avatarPath != null
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            viewModel.uploadAvatar(uri)
        }
    }

    if (showPinDialog) {
        ChangePinDialog(
            onDismiss = { showPinDialog = false },
            onSave = { current, next, confirmation ->
                viewModel.changePin(current, next, confirmation)
                showPinDialog = false
            },
        )
    }

    if (showOfflineFreeDialog) {
        ConfirmDialog(
            title = stringResource(R.string.offline_free_title),
            message = stringResource(R.string.offline_free_message),
            confirmLabel = stringResource(R.string.offline_free_confirm),
            onConfirm = {
                showOfflineFreeDialog = false
                viewModel.clearOfflineFiles()
            },
            onDismiss = { showOfflineFreeDialog = false },
            icon = Icons.Filled.Delete,
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        MpTopBar(
            state = state,
            onLock = viewModel::lock,
            onSettings = viewModel::openSettings,
            onLogout = viewModel::logout,
            onNotifications = viewModel::openNotifications,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium)
                    Text(
                        stringResource(R.string.profile_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MpColors.OnSurfaceVariant,
                    )
                }
            }

            item { MpStatusBanner(state.status, state.error) }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(modifier = Modifier.size(76.dp)) {
                                MpAvatar(
                                    name = state.name.ifBlank { state.email }.ifBlank { "M" },
                                    size = 76,
                                    containerColor = MpColors.Primary,
                                    contentColor = MpColors.OnPrimary,
                                    textStyle = MaterialTheme.typography.headlineMedium,
                                    photo = avatarPhoto,
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(28.dp),
                                    shape = CircleShape,
                                    color = MpColors.Primary,
                                    border = BorderStroke(2.dp, MpColors.Surface),
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_photo_camera),
                                            contentDescription = null,
                                            tint = MpColors.OnPrimary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_photo_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(R.string.profile_photo_help),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MpColors.OnSurfaceVariant,
                                )
                            }
                        }

                        MpButton(
                            text = stringResource(
                                if (hasAvatar) R.string.change_photo else R.string.upload_photo,
                            ),
                            onClick = { avatarPicker.launch("image/*") },
                            variant = MpButtonVariant.Secondary,
                            icon = Icons.Filled.Add,
                            enabled = !state.busy,
                            fillWidth = true,
                        )

                        if (hasAvatar) {
                            MpButton(
                                text = stringResource(R.string.remove_photo),
                                onClick = viewModel::deleteAvatar,
                                variant = MpButtonVariant.Quiet,
                                enabled = !state.busy,
                                fillWidth = true,
                            )
                        }
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MpIconTile(icon = Icons.Filled.Person, size = 46)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.family), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.family_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MpColors.OnSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        MpButton(
                            text = stringResource(R.string.open_family),
                            onClick = { viewModel.openFamily() },
                            variant = MpButtonVariant.Quiet,
                            compact = true,
                            maxLines = 1,
                        )
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.appearance),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.appearance_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MpColors.OnSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MpFilterChip(
                                text = stringResource(R.string.theme_system),
                                selected = state.themeMode == ThemeMode.System,
                                onClick = { viewModel.setThemeMode(ThemeMode.System) },
                            )
                            MpFilterChip(
                                text = stringResource(R.string.theme_light),
                                selected = state.themeMode == ThemeMode.Light,
                                onClick = { viewModel.setThemeMode(ThemeMode.Light) },
                            )
                            MpFilterChip(
                                text = stringResource(R.string.theme_dark),
                                selected = state.themeMode == ThemeMode.Dark,
                                onClick = { viewModel.setThemeMode(ThemeMode.Dark) },
                            )
                        }
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    MpSwitchRow(
                        title = stringResource(R.string.easy_mode),
                        subtitle = stringResource(R.string.easy_mode_help),
                        checked = state.easyMode,
                        onCheckedChange = viewModel::setEasyMode,
                        icon = Icons.Filled.Person,
                    )
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    MpSwitchRow(
                        title = stringResource(R.string.simple_mode),
                        subtitle = stringResource(R.string.simple_mode_help),
                        checked = state.simpleMode,
                        onCheckedChange = viewModel::setSimpleMode,
                        icon = Icons.Filled.Person,
                    )
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.birth_date),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.birth_date_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MpColors.OnSurfaceVariant,
                        )
                        MpDateField(
                            value = state.birthDate,
                            onValueChange = viewModel::setBirthDate,
                            label = stringResource(R.string.birth_date),
                            enabled = !state.busy,
                            defaultDate = LocalDate.now().minusYears(50),
                            minDate = LocalDate.now().minusYears(120),
                            maxDate = LocalDate.now().minusYears(18),
                        )
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.email_recovery),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (state.recoveryEnabled) {
                                stringResource(R.string.email_recovery_enabled_help, state.recoveryEmail)
                            } else {
                                stringResource(R.string.email_recovery_disabled_help)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MpColors.OnSurfaceVariant,
                        )
                        if (!state.recoveryEnabled) {
                            MpButton(
                                text = stringResource(R.string.enable_email_recovery),
                                onClick = viewModel::enableEmailRecovery,
                                variant = MpButtonVariant.Secondary,
                                enabled = !state.busy,
                                fillWidth = true,
                            )
                        }
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.notification_settings),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.notification_settings_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MpColors.OnSurfaceVariant,
                        )
                        MpButton(
                            text = stringResource(R.string.open_notification_settings),
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                runCatching { context.startActivity(intent) }
                            },
                            variant = MpButtonVariant.Secondary,
                            fillWidth = true,
                        )
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !AgendaReminders.canScheduleExactAlarms(context)) {
                item {
                    MpCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.exact_alarms_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(R.string.exact_alarms_help),
                                style = MaterialTheme.typography.bodySmall,
                                color = MpColors.OnSurfaceVariant,
                            )
                            MpButton(
                                text = stringResource(R.string.exact_alarms_open),
                                onClick = {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                        .setData(Uri.parse("package:${context.packageName}"))
                                    runCatching { context.startActivity(intent) }
                                },
                                variant = MpButtonVariant.Secondary,
                                fillWidth = true,
                            )
                        }
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MpIconTile(icon = Icons.Filled.Lock, size = 46)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.backup_title), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = stringResource(R.string.backup_settings_help),
                                style = MaterialTheme.typography.bodySmall,
                                color = MpColors.OnSurfaceVariant,
                            )
                        }
                        MpButton(
                            text = stringResource(R.string.backup_open),
                            onClick = viewModel::openBackup,
                            variant = MpButtonVariant.Quiet,
                            compact = true,
                            maxLines = 1,
                        )
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MpSwitchRow(
                            title = stringResource(R.string.offline_title),
                            subtitle = stringResource(R.string.offline_help),
                            checked = state.offlineMode,
                            onCheckedChange = viewModel::setOfflineMode,
                        )

                        if (state.offlineMode) {
                            val statusText = when (state.offlineStatus) {
                                OfflineStatus.Preparing -> stringResource(
                                    R.string.offline_preparing,
                                    state.offlineDownloaded,
                                    state.offlineTotal,
                                )
                                OfflineStatus.Ready -> stringResource(
                                    R.string.offline_ready,
                                    state.offlineDownloaded,
                                    formatOfflineSize(state.offlineBytes),
                                )
                                OfflineStatus.Partial -> stringResource(
                                    R.string.offline_partial,
                                    state.offlineDownloaded,
                                    state.offlineTotal,
                                )
                                OfflineStatus.Idle -> stringResource(R.string.offline_idle)
                                OfflineStatus.Disabled -> stringResource(R.string.offline_disabled)
                            }

                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MpColors.OnSurfaceVariant,
                            )

                            if (state.offlineStatus == OfflineStatus.Preparing) {
                                val progress = if (state.offlineTotal > 0) {
                                    state.offlineDownloaded.toFloat() / state.offlineTotal
                                } else {
                                    0f
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MpColors.Primary,
                                    trackColor = MpColors.PrimaryFixed,
                                )
                            }

                            state.offlineError?.let { message ->
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MpColors.Error,
                                )
                            }

                            state.offlineLastSync?.let { lastSync ->
                                Text(
                                    text = stringResource(
                                        R.string.offline_updated,
                                        formatOfflineDate(lastSync),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MpColors.OnSurfaceVariant,
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MpButton(
                                    text = stringResource(R.string.offline_update_copy),
                                    onClick = viewModel::prepareOfflineCopy,
                                    variant = MpButtonVariant.Secondary,
                                    compact = true,
                                    enabled = !state.busy && state.isOnline,
                                )
                                MpButton(
                                    text = stringResource(R.string.offline_free_space),
                                    onClick = { showOfflineFreeDialog = true },
                                    variant = MpButtonVariant.Quiet,
                                    compact = true,
                                    enabled = state.offlineBytes > 0,
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.offline_disabled),
                                style = MaterialTheme.typography.bodySmall,
                                color = MpColors.OnSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MpIconTile(icon = Icons.Filled.Delete, size = 46)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.trash_title), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (state.trashItems.isEmpty()) {
                                    stringResource(R.string.trash_empty_body)
                                } else {
                                    stringResource(R.string.trash_settings_count, state.trashItems.size)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MpColors.OnSurfaceVariant,
                            )
                        }
                        MpButton(
                            text = stringResource(R.string.trash_open),
                            onClick = viewModel::openTrash,
                            variant = MpButtonVariant.Quiet,
                            compact = true,
                            maxLines = 1,
                        )
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MpFilterChip(
                                text = stringResource(R.string.language_spanish),
                                selected = currentLanguage.startsWith("es"),
                                onClick = { setAppLocale(context, "es-MX") },
                            )
                            MpFilterChip(
                                text = stringResource(R.string.language_english),
                                selected = currentLanguage == "en",
                                onClick = { setAppLocale(context, "en") },
                            )
                        }
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MpIconTile(icon = Icons.Filled.Lock, size = 46)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.biometric_title), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    stringResource(R.string.biometric_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MpColors.OnSurfaceVariant,
                                )
                            }
                            if (state.biometricEnabled) {
                                MpBadge(
                                    text = stringResource(R.string.biometric_enabled),
                                    tone = MpBadgeTone.Primary,
                                )
                            }
                        }

                        if (state.biometricEnabled) {
                            MpButton(
                                text = stringResource(R.string.biometric_disable),
                                onClick = viewModel::disableBiometric,
                                variant = MpButtonVariant.Quiet,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            MpButton(
                                text = stringResource(R.string.biometric_enable),
                                onClick = {
                                    if (activity != null) {
                                        startBiometricEnrollment(activity, viewModel)
                                    }
                                },
                                variant = MpButtonVariant.Secondary,
                                icon = Icons.Filled.Lock,
                                enabled = biometricAvailable && !state.busy,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (!biometricAvailable) {
                                Text(
                                    text = stringResource(R.string.biometric_unavailable),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MpColors.OnSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MpIconTile(icon = Icons.Filled.Lock, size = 46)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.security_title), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    stringResource(R.string.security_web),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MpColors.OnSurfaceVariant,
                                )
                            }
                        }
                        MpButton(
                            text = stringResource(R.string.change_pin),
                            onClick = { showPinDialog = true },
                            variant = MpButtonVariant.Secondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                UpdateSettingsCard(state = state, viewModel = viewModel)
            }

            item {
                MpCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.account_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = state.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MpColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        MpButton(
                            text = stringResource(R.string.sign_out),
                            onClick = viewModel::logout,
                            variant = MpButtonVariant.Danger,
                            icon = Icons.Filled.ExitToApp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

        }
    }
}

@Composable
private fun ChangePinDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val valid = current.length >= 6 &&
        next.length >= 6 &&
        confirmation.length >= 6 &&
        next == confirmation
    val mismatch = next.isNotBlank() && confirmation.isNotBlank() && next != confirmation

    MpDialog(
        onDismissRequest = onDismiss,
        header = {
            MpDialogHeader(
                icon = Icons.Filled.Lock,
                title = stringResource(R.string.change_pin_title),
                subtitle = stringResource(R.string.pin_change_help),
                onClose = onDismiss,
            )
        },
        actions = {
            MpDialogActions(
                primaryLabel = stringResource(R.string.save_pin),
                onPrimary = { onSave(current, next, confirmation) },
                primaryEnabled = valid,
                secondaryLabel = stringResource(R.string.cancel),
                onSecondary = onDismiss,
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MpPasswordField(
                value = current,
                onValueChange = { current = it.filter(Char::isDigit).take(12) },
                label = stringResource(R.string.current_pin),
                keyboardType = KeyboardType.NumberPassword,
            )
            MpPasswordField(
                value = next,
                onValueChange = { next = it.filter(Char::isDigit).take(12) },
                label = stringResource(R.string.new_pin),
                keyboardType = KeyboardType.NumberPassword,
            )
            MpPasswordField(
                value = confirmation,
                onValueChange = { confirmation = it.filter(Char::isDigit).take(12) },
                label = stringResource(R.string.confirm_new_pin),
                keyboardType = KeyboardType.NumberPassword,
            )
        }
        if (mismatch) {
            MpCallout(
                text = stringResource(R.string.pin_mismatch),
                tone = MpCalloutTone.Error,
            )
        }
    }
}

@Composable
private fun rememberAvatarBitmap(path: String?, version: Long): Bitmap? =
    remember(path, version) {
        path?.let { filePath ->
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(filePath, bounds)
                val longestEdge = maxOf(bounds.outWidth, bounds.outHeight)
                var sampleSize = 1
                while (longestEdge / sampleSize > 512) {
                    sampleSize *= 2
                }
                BitmapFactory.decodeFile(
                    filePath,
                    BitmapFactory.Options().apply { inSampleSize = sampleSize },
                )
            }.getOrNull()
        }
    }

private fun formatOfflineSize(bytes: Long): String {
    return when {
        bytes >= 1024L * 1024L * 1024L -> String.format(
            Locale.getDefault(),
            "%.1f GB",
            bytes / 1024.0 / 1024.0 / 1024.0,
        )
        bytes >= 1024L * 1024L -> String.format(
            Locale.getDefault(),
            "%.1f MB",
            bytes / 1024.0 / 1024.0,
        )
        bytes >= 1024L -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}

private fun formatOfflineDate(value: String): String {
    return runCatching {
        val instant = java.time.Instant.parse(value)
        java.time.format.DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.getDefault())
            .withZone(java.time.ZoneId.systemDefault())
            .format(instant)
    }.getOrDefault(value)
}

@Composable
internal fun MpTopBar(
    state: UiState,
    onLock: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
    onNotifications: () -> Unit,
) {
    var accountMenuOpen by remember { mutableStateOf(false) }
    val accountLabel = state.name.ifBlank { state.email }.ifBlank { "M" }
    val accountMenuLabel = stringResource(R.string.account_menu)
    val avatarPhoto = rememberAvatarBitmap(state.avatarPath, state.avatarVersion)
    val unreadNotifications = notificationEntries(state).count { !it.read }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MpColors.Surface)
            .padding(top = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TopBarBrand(modifier = Modifier.weight(1f))
            Box {
                MpIconButton(
                    icon = Icons.Filled.Notifications,
                    contentDescription = if (unreadNotifications > 0) {
                        stringResource(R.string.notifications_unread_count, unreadNotifications)
                    } else {
                        stringResource(R.string.notifications_title)
                    },
                    onClick = onNotifications,
                    container = MpColors.Surface,
                    tint = MpColors.OnSurfaceVariant,
                    shape = CircleShape,
                )
                if (unreadNotifications > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-3).dp, y = 3.dp)
                            .size(18.dp)
                            .background(MpColors.Error, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (unreadNotifications > 9) "9+" else unreadNotifications.toString(),
                            color = MpColors.OnError,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                        )
                    }
                }
            }
            MpIconButton(
                icon = Icons.Filled.Lock,
                contentDescription = stringResource(R.string.lock),
                onClick = onLock,
                container = MpColors.PrimaryFixed,
                tint = MpColors.Primary,
                shape = CircleShape,
            )
            Box {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { accountMenuOpen = true }
                        .semantics(mergeDescendants = true) {
                            contentDescription = accountMenuLabel
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    MpAvatar(
                        name = accountLabel,
                        size = 44,
                        containerColor = MpColors.Primary,
                        contentColor = MpColors.OnPrimary,
                        photo = avatarPhoto,
                    )
                }
                AccountMenu(
                    expanded = accountMenuOpen,
                    state = state,
                    photo = avatarPhoto,
                    onDismiss = { accountMenuOpen = false },
                    onSettings = {
                        accountMenuOpen = false
                        onSettings()
                    },
                    onLogout = {
                        accountMenuOpen = false
                        onLogout()
                    },
                )
            }
        }
        if (!state.isOnline) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MpColors.PrimaryFixed,
            ) {
                Text(
                    text = stringResource(R.string.offline_banner),
                    style = MaterialTheme.typography.labelMedium,
                    color = MpColors.Primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }
        }
        MpDivider()
    }
}

@Composable
private fun TopBarBrand(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (MpTheme.isDark) MpColors.BrandMark else MpColors.PrimaryFixed),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.mypass_wallet),
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                contentScale = ContentScale.Fit,
            )
        }
        Text(
            text = "My Pass",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            color = MpColors.Primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AccountMenu(
    expanded: Boolean,
    state: UiState,
    photo: Bitmap?,
    onDismiss: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
) {
    val hasName = state.name.isNotBlank()
    val fallbackTitle = stringResource(R.string.account_title)
    val title = state.name.ifBlank { state.email }.ifBlank { fallbackTitle }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = DpOffset(x = 0.dp, y = 6.dp),
        shape = RoundedCornerShape(24.dp),
        containerColor = MpColors.Surface,
        tonalElevation = 0.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, MpColors.Border.copy(alpha = 0.9f)),
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 280.dp, max = 340.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MpAvatar(
                name = state.name.ifBlank { state.email }.ifBlank { "M" },
                size = 56,
                containerColor = MpColors.Primary,
                contentColor = MpColors.OnPrimary,
                textStyle = MaterialTheme.typography.headlineSmall,
                photo = photo,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MpColors.OnSurface,
                    maxLines = if (hasName) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hasName && state.email.isNotBlank()) {
                    Text(
                        text = state.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MpColors.OnSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                MpBadge(
                    text = stringResource(R.string.vault_open_badge),
                    tone = MpBadgeTone.Primary,
                    showDot = true,
                )
            }
        }
        MpDivider()
        DropdownMenuItem(
            modifier = Modifier.heightIn(min = 64.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            text = {
                Text(
                    text = stringResource(R.string.settings),
                    style = MaterialTheme.typography.titleMedium,
                    color = MpColors.OnSurface,
                )
            },
            leadingIcon = {
                MpIconTile(
                    icon = Icons.Filled.Settings,
                    size = 42,
                    background = MpColors.PrimaryFixed,
                    tint = MpColors.Primary,
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MpColors.OnSurfaceVariant,
                )
            },
            onClick = onSettings,
        )
        MpDivider()
        DropdownMenuItem(
            modifier = Modifier.heightIn(min = 64.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            text = {
                Text(
                    text = stringResource(R.string.account_sign_out),
                    style = MaterialTheme.typography.titleMedium,
                    color = MpColors.Error,
                )
            },
            leadingIcon = {
                MpIconTile(
                    icon = Icons.Filled.ExitToApp,
                    size = 42,
                    background = MpColors.ErrorContainer,
                    tint = MpColors.OnErrorContainer,
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MpColors.Error,
                )
            },
            onClick = onLogout,
        )
    }
}

@Composable
fun SubScreenHeader(title: String, onBack: () -> Unit, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MpIconButton(Icons.Filled.ArrowBack, stringResource(R.string.back), onBack)
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        action?.invoke()
    }
}

@Composable
private fun MpBottomBar(screen: Screen, viewModel: MainViewModel) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 620.dp),
        shape = RoundedCornerShape(28.dp),
        color = MpColors.Surface,
        border = BorderStroke(1.dp, MpColors.Border.copy(alpha = 0.9f)),
        shadowElevation = 16.dp,
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier.clip(RoundedCornerShape(28.dp)),
        ) {
            NavigationBarItem(
                selected = screen == Screen.Home,
                onClick = { if (screen != Screen.Home) viewModel.backToHome() },
                icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                label = {
                    Text(
                        stringResource(R.string.home),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = bottomBarColors(),
            )
            NavigationBarItem(
                selected = screen == Screen.Passes,
                onClick = { if (screen != Screen.Passes) viewModel.openPasses() },
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_ticket),
                        contentDescription = null,
                    )
                },
                label = {
                    Text(
                        stringResource(R.string.passes),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = bottomBarColors(),
            )
            NavigationBarItem(
                selected = screen == Screen.Vault || screen == Screen.Credentials || screen == Screen.Medical || screen == Screen.Insurance,
                onClick = {
                    if (screen != Screen.Vault && screen != Screen.Credentials && screen != Screen.Medical && screen != Screen.Insurance) {
                        viewModel.backToVault()
                    }
                },
                icon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                label = {
                    Text(
                        stringResource(R.string.vault),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = bottomBarColors(),
            )
            NavigationBarItem(
                selected = screen == Screen.Settings,
                onClick = { if (screen != Screen.Settings) viewModel.openSettings() },
                icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                label = {
                    Text(
                        stringResource(R.string.profile),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = bottomBarColors(),
            )
        }
    }
}

@Composable
private fun bottomBarColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = MpColors.Primary,
    selectedTextColor = MpColors.Primary,
    indicatorColor = MpColors.PrimaryFixed,
    unselectedIconColor = MpColors.OnSurfaceVariant,
    unselectedTextColor = MpColors.OnSurfaceVariant,
)

@Composable
internal fun MpFilterChip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MpColors.Primary,
            selectedLabelColor = MpColors.OnPrimary,
            containerColor = MpColors.Surface,
            labelColor = MpColors.OnSurfaceVariant,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MpColors.OutlineVariant,
            selectedBorderColor = MpColors.Primary,
            borderWidth = 1.dp,
            selectedBorderWidth = 1.dp,
        ),
    )
}

@Composable
internal fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    icon: ImageVector = Icons.Filled.Delete,
) {
    MpDialog(
        onDismissRequest = onDismiss,
        header = {
            MpDialogHeader(
                icon = icon,
                title = title,
                tone = MpDialogTone.Danger,
                onClose = onDismiss,
            )
        },
        actions = {
            MpDialogActions(
                primaryLabel = confirmLabel,
                onPrimary = onConfirm,
                primaryVariant = MpButtonVariant.Destructive,
                secondaryLabel = stringResource(R.string.cancel),
                onSecondary = onDismiss,
            )
        },
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MpColors.OnSurfaceVariant,
        )
    }
}

@Composable
internal fun ShareDialog(
    item: UiItem,
    contacts: List<UiContact>,
    onDismiss: () -> Unit,
    onSend: (String, String) -> Unit,
) {
    var contactId by remember { mutableStateOf(contacts.firstOrNull()?.id.orEmpty()) }
    var mode by remember { mutableStateOf("copy") }
    val summaryPainter = painterResource(
        when (item.type) {
            "ticket" -> R.drawable.ic_ticket
            "card", "medical_card" -> R.drawable.ic_card
            "insurance" -> R.drawable.ic_insurance
            else -> R.drawable.ic_document
        },
    )

    MpDialog(
        onDismissRequest = onDismiss,
        header = {
            MpDialogHeader(
                icon = Icons.Filled.Send,
                title = stringResource(R.string.send_item, item.title),
                subtitle = stringResource(R.string.share_dialog_help),
                onClose = onDismiss,
            )
        },
        actions = {
            MpDialogActions(
                primaryLabel = stringResource(R.string.send),
                onPrimary = { if (contactId.isNotBlank()) onSend(contactId, mode) },
                primaryEnabled = contactId.isNotBlank(),
                primaryIcon = Icons.Filled.Send,
                secondaryLabel = stringResource(R.string.cancel),
                onSecondary = onDismiss,
            )
        },
    ) {
        MpSummaryCard(
            label = stringResource(R.string.active_document),
            title = item.title,
            painter = summaryPainter,
            badge = {
                MpBadge(
                    text = stringResource(R.string.encrypted_ready),
                    tone = MpBadgeTone.Primary,
                )
            },
        )

        MpDialogSection(
            title = stringResource(R.string.contact),
            hint = stringResource(R.string.secure_recipient),
        ) {
            if (contacts.isEmpty()) {
                MpCallout(
                    text = stringResource(R.string.share_needs_contact),
                    tone = MpCalloutTone.Info,
                )
            } else {
                contacts.forEach { contact ->
                    MpSelectableCard(
                        title = contact.name,
                        subtitle = contact.email,
                        selected = contactId == contact.id,
                        onSelect = { contactId = contact.id },
                        trailing = if (contactId == contact.id) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MpColors.Primary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        } else {
                            null
                        },
                    )
                }
            }
        }

        MpDialogSection(title = stringResource(R.string.share_mode)) {
            MpSelectableCard(
                title = stringResource(R.string.send_copy),
                subtitle = stringResource(R.string.send_copy_help),
                selected = mode == "copy",
                onSelect = { mode = "copy" },
                badge = {
                    MpBadge(
                        text = stringResource(R.string.recommended),
                        tone = MpBadgeTone.Primary,
                    )
                },
            )
            MpSelectableCard(
                title = stringResource(R.string.transfer),
                subtitle = stringResource(R.string.transfer_help),
                selected = mode == "transfer",
                onSelect = { mode = "transfer" },
            )
        }

        if (mode == "transfer") {
            MpCallout(
                title = stringResource(R.string.transfer_warning_title),
                text = stringResource(R.string.transfer_warning),
                tone = MpCalloutTone.Warning,
            )
        } else {
            MpCallout(
                text = stringResource(R.string.send_copy_help),
                tone = MpCalloutTone.Success,
            )
        }
    }
}

@Composable
private fun ExpiryDialog(
    item: UiItem,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    var value by remember(item.id) {
        mutableStateOf(item.expiresAt?.take(10).orEmpty())
    }
    val valid = value.isBlank() || runCatching { LocalDate.parse(value) }.isSuccess

    MpDialog(
        onDismissRequest = onDismiss,
        header = {
            MpDialogHeader(
                icon = Icons.Filled.DateRange,
                title = stringResource(R.string.expiry_title, item.title),
                subtitle = stringResource(R.string.expiry_help),
                onClose = onDismiss,
            )
        },
        actions = {
            MpDialogActions(
                primaryLabel = stringResource(R.string.save),
                onPrimary = { onSave(value.takeIf { it.isNotBlank() }) },
                primaryEnabled = valid,
                secondaryLabel = stringResource(R.string.cancel),
                onSecondary = onDismiss,
            )
        },
    ) {
        MpTextField(
            value = value,
            onValueChange = { text ->
                value = text.filter { it.isDigit() || it == '-' }.take(10)
            },
            label = stringResource(R.string.expiry_date_hint),
            placeholder = stringResource(R.string.expiry_date_hint),
            keyboardType = KeyboardType.Text,
        )
        if (!valid) {
            MpCallout(
                text = stringResource(R.string.expiry_invalid),
                tone = MpCalloutTone.Error,
            )
        }
    }
}

@Composable
private fun expiryLabel(value: String?): String? {
    if (value.isNullOrBlank()) {
        return null
    }

    val date = runCatching { LocalDate.parse(value.take(10)) }.getOrNull()
        ?: return stringResource(R.string.expires_on, value.take(10))
    val days = ChronoUnit.DAYS.between(LocalDate.now(), date)

    return when {
        days < 0 -> stringResource(R.string.expired_days_ago, -days)
        days == 0L -> stringResource(R.string.expiry_today)
        days == 1L -> stringResource(R.string.expiry_tomorrow)
        else -> stringResource(R.string.expiry_in_days, days)
    }
}

private fun setAppLocale(context: android.content.Context, languageTag: String) {
    if (android.os.Build.VERSION.SDK_INT >= 33) {
        val manager = context.getSystemService(LocaleManager::class.java)
        manager.applicationLocales = android.os.LocaleList.forLanguageTags(languageTag)
    }
}

@Composable
private fun ViewerScreen(state: UiState, viewModel: MainViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        SubScreenHeader(
            title = state.viewerName ?: stringResource(R.string.document),
            onBack = viewModel::closeViewer,
        )
        MpStatusBanner(state.status, state.error)
        Spacer(modifier = Modifier.height(8.dp))

        val path = state.viewerPath
        val mime = state.viewerMime.orEmpty()

        MpCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(8.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (path == null) {
                    Text(stringResource(R.string.open_failed), color = MpColors.OnSurfaceVariant)
                } else if (mime.contains("pdf")) {
                    PdfViewer(path)
                } else if (mime.startsWith("image/")) {
                    val bitmap = remember(path) { BitmapFactory.decodeFile(path) }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = state.viewerName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text(stringResource(R.string.image_failed), color = MpColors.OnSurfaceVariant)
                    }
                } else {
                    Text(stringResource(R.string.preview_unavailable), color = MpColors.OnSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun PdfViewer(path: String) {
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(path, pageIndex) {
        val file = File(path)
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(descriptor)
        pageCount = renderer.pageCount

        val page = renderer.openPage(pageIndex.coerceIn(0, renderer.pageCount - 1))
        val rendered = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
        rendered.eraseColor(android.graphics.Color.WHITE)
        page.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        page.close()
        renderer.close()
        descriptor.close()
        bitmap = rendered

        onDispose { bitmap = null }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = stringResource(R.string.page_number, pageIndex + 1),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MpButton(
                text = stringResource(R.string.previous),
                onClick = { if (pageIndex > 0) pageIndex -= 1 },
                variant = MpButtonVariant.Secondary,
                enabled = pageIndex > 0,
            )
            Text(
                text = stringResource(R.string.page_of, pageIndex + 1, pageCount),
                style = MaterialTheme.typography.bodyMedium,
            )
            MpButton(
                text = stringResource(R.string.next),
                onClick = { if (pageIndex < pageCount - 1) pageIndex += 1 },
                variant = MpButtonVariant.Secondary,
                enabled = pageIndex < pageCount - 1,
            )
        }
    }
}

private fun Intent?.sharedUris(): List<Uri> {
    val value = this ?: return emptyList()
    if (value.action != Intent.ACTION_SEND && value.action != Intent.ACTION_SEND_MULTIPLE) {
        return emptyList()
    }

    val fromClip = value.clipData?.let { clip ->
        buildList {
            for (index in 0 until clip.itemCount) {
                clip.getItemAt(index).uri?.let(::add)
            }
        }
    }.orEmpty()

    if (fromClip.isNotEmpty()) {
        return fromClip
    }

    @Suppress("DEPRECATION")
    val extra: Any? = value.getParcelableExtra(Intent.EXTRA_STREAM)
    return when (extra) {
        is Uri -> listOf(extra)
        is ArrayList<*> -> extra.filterIsInstance<Uri>()
        else -> emptyList()
    }
}
