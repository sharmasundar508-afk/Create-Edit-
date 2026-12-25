package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CloudProjectRecord
import com.example.data.CloudSyncRepository
import com.example.data.SharedTemplateRecord
import com.example.model.StudioProject
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.OnAccentInk
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val marketplaceCategories = listOf("All", "Reels", "Desi", "Cinematic", "Vlog", "Gaming", "Glitch", "Lyrics")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudBackupAndTemplatesSheet(
    currentProject: StudioProject,
    initialTabIndex: Int = 0,
    onDismiss: () -> Unit,
    onRestoreCloudProject: (CloudProjectRecord) -> Unit,
    onImportSharedTemplate: (SharedTemplateRecord) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }
    val repository = remember(context) { CloudSyncRepository(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cloud Sync & Template Hub",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = currentUser?.let { "Signed in as ${it.displayName ?: it.email ?: "Creator"}" }
                            ?: "Back up projects & explore community editing templates",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (currentUser != null) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                withContext(NonCancellable) {
                                    runCatching {
                                        CredentialManager.create(context)
                                            .clearCredentialState(ClearCredentialStateRequest())
                                    }
                                    auth.signOut()
                                }
                                statusMessage = "Signed out."
                            }
                        },
                        modifier = Modifier.testTag("cloud_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = RoseTrim)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close cloud sync sheet", tint = TextSecondary)
                }
            }

            val bannerMessage = statusMessage
            if (!bannerMessage.isNullOrBlank()) {
                Text(
                    text = bannerMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccentText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ElectricBlue.copy(alpha = 0.2f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Strict Auth Gate: zero Firestore listeners or reads before currentUser != null
            val signedInUser = currentUser
            if (signedInUser == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioElevated)
                        .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = CyanLaser,
                        modifier = Modifier.size(38.dp)
                    )
                    Text(
                        text = "Sign in with Google",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Sync Create Edit timelines across devices and browse, apply, or publish reusable community effect templates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Button(
                        onClick = {
                            val activity = context.findActivity()
                            if (activity == null) {
                                statusMessage = "Unable to launch Google Sign-In from this context."
                                return@Button
                            }
                            isSigningIn = true
                            statusMessage = null
                            scope.launch {
                                try {
                                    val webClientId = context.getString(R.string.default_web_client_id)
                                    val option = GetSignInWithGoogleOption.Builder(webClientId).build()
                                    val request = GetCredentialRequest.Builder()
                                        .addCredentialOption(option)
                                        .build()
                                    val result = CredentialManager.create(activity).getCredential(activity, request)
                                    val credential = result.credential
                                    if (credential is CustomCredential &&
                                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                    ) {
                                        val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                                        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                                        auth.signInWithCredential(firebaseCred).await()
                                        statusMessage = "Signed in with Google."
                                    } else {
                                        statusMessage = "Unsupported credential returned."
                                    }
                                } catch (_: GetCredentialCancellationException) {
                                    statusMessage = "Sign-in cancelled."
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (e: Exception) {
                                    statusMessage = "Google Sign-In failed: ${e.localizedMessage ?: "Please retry"}"
                                } finally {
                                    isSigningIn = false
                                }
                            }
                        },
                        enabled = !isSigningIn,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cloud_google_sign_in_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(if (isSigningIn) "Signing in..." else "Continue with Google")
                    }
                }
            } else {
                key(signedInUser.uid) {
                    AuthenticatedCloudSyncTabs(
                        uid = signedInUser.uid,
                        initialTabIndex = initialTabIndex.coerceIn(0, 1),
                        repository = repository,
                        currentProject = currentProject,
                        onStatusMessage = { statusMessage = it },
                        onRestoreCloudProject = {
                            onRestoreCloudProject(it)
                            onDismiss()
                        },
                        onImportSharedTemplate = {
                            onImportSharedTemplate(it)
                            onDismiss()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AuthenticatedCloudSyncTabs(
    uid: String,
    initialTabIndex: Int,
    repository: CloudSyncRepository,
    currentProject: StudioProject,
    onStatusMessage: (String) -> Unit,
    onRestoreCloudProject: (CloudProjectRecord) -> Unit,
    onImportSharedTemplate: (SharedTemplateRecord) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex) }
    var isBusy by remember { mutableStateOf(false) }

    val cloudProjects by remember(uid) { repository.observeCloudProjects() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val sharedTemplates by remember(uid) { repository.observeSharedTemplates() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var publishExpanded by remember { mutableStateOf(false) }
    var publishTitle by remember(currentProject.id) { mutableStateOf(currentProject.title.ifBlank { "My Pro Template" }) }
    var publishDesc by remember { mutableStateOf("Custom color grade, effects & animated title preset") }
    var publishCategory by remember { mutableStateOf("Reels") }
    var templateSearch by remember { mutableStateOf("") }
    var selectedFilterCategory by remember { mutableStateOf("All") }

    val filteredTemplates = remember(sharedTemplates, templateSearch, selectedFilterCategory) {
        sharedTemplates.filter { tpl ->
            val matchesCat = selectedFilterCategory == "All" ||
                tpl.category.equals(selectedFilterCategory, ignoreCase = true)
            val q = templateSearch.trim()
            val matchesQuery = q.isBlank() ||
                tpl.title.contains(q, ignoreCase = true) ||
                tpl.description.contains(q, ignoreCase = true) ||
                tpl.authorName.contains(q, ignoreCase = true) ||
                tpl.appliedEffects.any { it.contains(q, ignoreCase = true) }
            matchesCat && matchesQuery
        }
    }

    TabRow(
        selectedTabIndex = selectedTab,
        containerColor = StudioElevated,
        contentColor = CyanLaser
    ) {
        Tab(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            text = { Text("My Backups (${cloudProjects.size})") },
            modifier = Modifier.testTag("cloud_tab_backups")
        )
        Tab(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            text = { Text("Marketplace (${sharedTemplates.size})") },
            modifier = Modifier.testTag("cloud_tab_templates")
        )
    }

    if (selectedTab == 0) {
        Button(
            onClick = {
                isBusy = true
                scope.launch {
                    val res = repository.backupProject(currentProject)
                    isBusy = false
                    res.onSuccess {
                        onStatusMessage("Backed up '${it.title}' to cloud.")
                    }.onFailure {
                        onStatusMessage("Backup failed: ${it.localizedMessage ?: "Check connection"}")
                    }
                }
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cloud_backup_now_button")
        ) {
            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isBusy) "Syncing..." else "Back Up Current Project Now")
        }

        if (cloudProjects.isEmpty()) {
            Text(
                text = "No cloud backups yet. Tap above to save your timeline securely.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cloudProjects, key = { it.id }) { record ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.title.ifBlank { "Untitled Cloud Project" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${record.clipCount} clips • ${record.totalDurationMs / 1000}s • ${record.aspectRatioId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { onRestoreCloudProject(record) },
                                modifier = Modifier.testTag("cloud_restore_${record.id}")
                            ) {
                                Icon(Icons.Filled.CloudDownload, contentDescription = "Restore project", tint = EmeraldChroma)
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        repository.deleteCloudProject(record.id)
                                        onStatusMessage("Deleted cloud backup.")
                                    }
                                },
                                modifier = Modifier.testTag("cloud_delete_${record.id}")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete backup", tint = RoseTrim)
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Community Template Marketplace Tab
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = templateSearch,
                onValueChange = { templateSearch = it.take(60) },
                placeholder = { Text("Search templates, effects, creators...", color = TextMuted, fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = StudioElevated,
                    unfocusedContainerColor = StudioElevated,
                    focusedBorderColor = CyanLaser,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("marketplace_search_input")
            )
            Button(
                onClick = { publishExpanded = !publishExpanded },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (publishExpanded) StudioCard else CyanLaser,
                    contentColor = if (publishExpanded) TextPrimary else OnAccentInk
                ),
                modifier = Modifier.testTag("marketplace_toggle_publish")
            ) {
                Icon(
                    imageVector = if (publishExpanded) Icons.Filled.Close else Icons.Filled.Add,
                    contentDescription = "Publish template",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (publishExpanded) "Close" else "Publish", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        AnimatedVisibility(visible = publishExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioElevated)
                    .border(1.dp, CyanLaser.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Publish Your Current Edit Style",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = CyanAccentText
                )
                OutlinedTextField(
                    value = publishTitle,
                    onValueChange = { publishTitle = it.take(100) },
                    label = { Text("Template Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanLaser,
                        unfocusedBorderColor = StudioBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_title_input")
                )
                OutlinedTextField(
                    value = publishDesc,
                    onValueChange = { publishDesc = it.take(300) },
                    label = { Text("Short Description") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanLaser,
                        unfocusedBorderColor = StudioBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_desc_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    marketplaceCategories.filter { it != "All" }.forEach { cat ->
                        FilterChip(
                            selected = publishCategory == cat,
                            onClick = { publishCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue,
                                selectedLabelColor = Color.White,
                                containerColor = StudioSurface,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                Button(
                    onClick = {
                        isBusy = true
                        scope.launch {
                            val res = repository.publishSharedTemplate(
                                project = currentProject,
                                templateTitle = publishTitle,
                                description = publishDesc,
                                category = publishCategory
                            )
                            isBusy = false
                            res.onSuccess {
                                publishExpanded = false
                                onStatusMessage("Published '${it.title}' to Community Marketplace.")
                            }.onFailure {
                                onStatusMessage("Publish failed: ${it.localizedMessage ?: "Retry"}")
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_template_button")
                ) {
                    Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBusy) "Publishing..." else "Share to Community")
                }
            }
        }

        // Category Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            marketplaceCategories.forEach { cat ->
                val active = selectedFilterCategory == cat
                Text(
                    text = cat,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) Color.White else TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) ElectricBlue else StudioElevated)
                        .border(1.dp, if (active) ElectricBlue else StudioBorder, RoundedCornerShape(50))
                        .clickable { selectedFilterCategory = cat }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("marketplace_cat_${cat.lowercase()}")
                )
            }
        }

        if (filteredTemplates.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioElevated)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(26.dp))
                Text(
                    text = if (sharedTemplates.isEmpty()) {
                        "No community templates published yet. Tap Publish above to share your LUTs, effects & titles!"
                    } else {
                        "No templates match this category or search."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 290.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredTemplates, key = { it.id }) { tpl ->
                    MarketplaceTemplateCard(
                        template = tpl,
                        isOwner = tpl.authorId == uid,
                        onApply = { onImportSharedTemplate(tpl) },
                        onDelete = {
                            scope.launch {
                                repository.deleteSharedTemplate(tpl.id)
                                onStatusMessage("Removed template '${tpl.title}'.")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MarketplaceTemplateCard(
    template: SharedTemplateRecord,
    isOwner: Boolean,
    onApply: () -> Unit,
    onDelete: () -> Unit
) {
    val accentPair = remember(template.category) {
        when (template.category.lowercase()) {
            "desi" -> Color(0xFFF59E0B) to Color(0xFFEC4899)
            "cinematic" -> Color(0xFF0EA5E9) to Color(0xFF1E3A8A)
            "gaming" -> Color(0xFF8B5CF6) to Color(0xFF06B6D4)
            "glitch" -> Color(0xFFEC4899) to Color(0xFF6366F1)
            "vlog" -> Color(0xFF10B981) to Color(0xFF0EA5E9)
            else -> Color(0xFF06B6D4) to Color(0xFF2563EB)
        }
    }
    val ratioBadge = remember(template.aspectRatioId) {
        when (template.aspectRatioId) {
            "9_16" -> "9:16"
            "16_9" -> "16:9"
            "1_1" -> "1:1"
            "4_5" -> "4:5"
            else -> "AUTO"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StudioElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onApply)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(listOf(accentPair.first, accentPair.second))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ratioBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = template.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = template.category,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = accentPair.first,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accentPair.first.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "By ${template.authorName} • ${(template.durationMs / 1000L).coerceAtLeast(1L)}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = onApply,
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = OnAccentInk),
                    modifier = Modifier.height(34.dp).testTag("apply_template_${template.id}")
                ) {
                    Text("Use", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                if (isOwner) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete template", tint = RoseTrim, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (template.description.isNotBlank()) {
            Text(
                text = template.description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (template.appliedEffects.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                template.appliedEffects.take(5).forEach { tag ->
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = CyanAccentText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioCard)
                            .border(0.75.dp, CyanLaser.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
