package com.example.ui.screens.ecosystem

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.SharedKhatmRoomDoc
import com.example.domain.model.AppLanguage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.NoorSectionHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.EcosystemViewModel
import com.example.viewmodel.NoorViewModel

private val JUZ_START_SURAHS = listOf(
    1, 2, 2, 3, 4, 4, 5, 6, 7, 8,
    9, 11, 12, 15, 17, 18, 21, 23, 25, 27,
    29, 33, 36, 39, 41, 46, 51, 58, 67, 78
)

@Composable
fun SharedKhatmRoomScreen(
    noorViewModel: NoorViewModel,
    ecosystemViewModel: EcosystemViewModel,
    onBack: () -> Unit,
    onOpenSurah: (Int) -> Unit,
    onOpenSettingsForSignIn: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val noorColors = LocalNoorColors.current

    val currentUser by noorViewModel.currentUser.collectAsStateWithLifecycle()
    val globalConfig by noorViewModel.globalAppConfig.collectAsStateWithLifecycle()
    val activeRoom by ecosystemViewModel.activeSharedKhatmRoom.collectAsStateWithLifecycle()
    val activeCode by ecosystemViewModel.activeKhatmRoomCode.collectAsStateWithLifecycle()
    val myCreatedRooms by ecosystemViewModel.myCreatedKhatmRooms.collectAsStateWithLifecycle()
    val savedCodes by ecosystemViewModel.savedKhatmInviteCodes.collectAsStateWithLifecycle()
    val busy by ecosystemViewModel.khatmRoomBusy.collectAsStateWithLifecycle()
    val statusMsg by ecosystemViewModel.khatmRoomMessage.collectAsStateWithLifecycle()

    var joinCodeInput by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedJuzForAction by remember { mutableStateOf<Int?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var localToast by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeCode != null) {
        ecosystemViewModel.closeActiveKhatmRoom()
    }

    LaunchedEffect(statusMsg) {
        if (statusMsg != null) {
            localToast = statusMsg
            ecosystemViewModel.clearKhatmRoomMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("shared_khatm_room_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "غرفة الختمة الجماعية", "Family & Friends Khatm Room"),
            subtitle = L10n.pick(
                lang,
                "تقاسموا ٣٠ جزءاً مع العائلة والأصدقاء بتحديث حيّ لحظي",
                "Complete 30 Juz together with live cloud sync & invite codes"
            ),
            onBack = {
                if (activeCode != null) ecosystemViewModel.closeActiveKhatmRoom() else onBack()
            }
        )

        if (localToast != null) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                goldBorder = true,
                contentPadding = PaddingValues(12.dp),
                onClick = { localToast = null }
            ) {
                Text(
                    text = localToast.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.goldAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (currentUser == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = L10n.pick(lang, "سجّل الدخول للانضمام للختمة الجماعية", "Sign in to Join Live Khatm Rooms"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "تعمل غرف الختمة الجماعية بالمزامنة السحابية الفورية مع عائلتك وأصدقائك عبر حساب Google.",
                                "Shared 30-Juz Khatm rooms sync live across family devices using your Google account."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onOpenSettingsForSignIn,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("khatm_signin_button")
                        ) {
                            Text(L10n.pick(lang, "تسجيل الدخول من الإعدادات", "Sign In via Settings"))
                        }
                    }
                }
            }
            return
        }

        val room = activeRoom
        if (room != null) {
            ActiveKhatmRoomContent(
                room = room,
                currentUid = currentUser?.uid.orEmpty(),
                lang = lang,
                channelUrl = globalConfig.updateChannelUrl.ifBlank { "https://t.me/Noor_ui" },
                onCopyCode = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("NOOR Khatm Code", room.inviteCode))
                    localToast = L10n.pick(
                        lang,
                        "تم نسخ كود الغرفة: ${room.inviteCode}",
                        "Copied room code: ${room.inviteCode}",
                        "Xona kodi nusxalandi: ${room.inviteCode}",
                        "Код комнаты скопирован: ${room.inviteCode}"
                    )
                },
                onShareInvite = {
                    val link = globalConfig.updateChannelUrl.ifBlank { "https://t.me/Noor_ui" }
                    val shareText = when (lang) {
                        AppLanguage.ARABIC -> buildString {
                            append("📖 *${room.titleAr}*\n")
                            if (room.dedicationAr.isNotBlank()) append("🤲 ${room.dedicationAr}\n")
                            append("\nشاركونا أجر ختم القرآن الكريم معاً في تطبيق نُور (NOOR)!\n")
                            append("🔑 كود الانضمام للغرفة: *${room.inviteCode}*\n")
                            append("📊 الإنجاز الحالي: ${room.completedJuzCount} / 30 جزء\n")
                            append("\n📲 حمّل تطبيق نور: $link")
                        }
                        AppLanguage.UZBEK -> buildString {
                            append("📖 *${room.titleAr}*\n")
                            if (room.dedicationAr.isNotBlank()) append("🤲 ${room.dedicationAr}\n")
                            append("\nNOOR ilovasida Qur'oni Karim xatmida birga qatnashing!\n")
                            append("🔑 Xona kodi: *${room.inviteCode}*\n")
                            append("📊 Hozirgi natija: ${room.completedJuzCount} / 30 juz\n")
                            append("\n📲 NOOR ilovasini yuklab oling: $link")
                        }
                        AppLanguage.RUSSIAN -> buildString {
                            append("📖 *${room.titleAr}*\n")
                            if (room.dedicationAr.isNotBlank()) append("🤲 ${room.dedicationAr}\n")
                            append("\nПрисоединяйтесь к совместному хатму Священного Корана в приложении NOOR!\n")
                            append("🔑 Код комнаты: *${room.inviteCode}*\n")
                            append("📊 Текущий прогресс: ${room.completedJuzCount} / 30 джузов\n")
                            append("\n📲 Скачать NOOR: $link")
                        }
                        AppLanguage.ENGLISH -> buildString {
                            append("📖 *${room.titleAr}*\n")
                            if (room.dedicationAr.isNotBlank()) append("🤲 ${room.dedicationAr}\n")
                            append("\nJoin us in completing the Holy Quran Khatm together on NOOR App!\n")
                            append("🔑 Room Invite Code: *${room.inviteCode}*\n")
                            append("📊 Current Progress: ${room.completedJuzCount} / 30 Juz\n")
                            append("\n📲 Download NOOR: $link")
                        }
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(Intent.createChooser(intent, room.titleAr))
                },
                onSelectJuz = { juz -> selectedJuzForAction = juz },
                onRequestDelete = { showDeleteConfirm = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Create Room Card
                item {
                    LiquidGlassCard(strong = true, goldBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(Brush.radialGradient(listOf(GoldPrimary, EmeraldDeep))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, "أنشئ ختمة جماعية مباركة", "Start a Live Family Khatm"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.goldAccent
                                )
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "احصل على كود دعوة فوري وشاركه في مجموعة الواتساب ليتقاسم الجميع الأجزاء الـ ٣٠",
                                        "Create a 30-Juz room and share the 6-letter code with family or friends"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_khatm_room_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = L10n.pick(lang, "إنشاء غرفة ختمة جديدة", "Create New Khatm Room"),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Join by Code Card
                item {
                    LiquidGlassCard {
                        Text(
                            text = L10n.pick(lang, "الانضمام لغرفة عبر كود الدعوة", "Join a Room by Invite Code"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = joinCodeInput,
                                onValueChange = { joinCodeInput = it.uppercase().take(10) },
                                singleLine = true,
                                label = { Text(L10n.pick(lang, "مثال: NR4829", "e.g. NR4829")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("join_khatm_code_input")
                            )
                            Button(
                                onClick = { ecosystemViewModel.openSharedKhatmRoom(joinCodeInput) },
                                enabled = !busy && joinCodeInput.trim().length >= 4,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("join_khatm_code_button")
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.GroupAdd, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(L10n.pick(lang, "دخول", "Join"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (savedCodes.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = L10n.pick(lang, "غرف انضممت إليها سابقاً:", "Recent Room Codes:"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                savedCodes.take(4).forEach { code ->
                                    LiquidGlassChip(
                                        label = code,
                                        selected = false,
                                        onClick = { ecosystemViewModel.openSharedKhatmRoom(code) }
                                    )
                                }
                            }
                        }
                    }
                }

                // My Created Khatm Rooms
                if (myCreatedRooms.isNotEmpty()) {
                    item {
                        NoorSectionHeader(
                            title = L10n.pick(lang, "غرف الختمة التي أنشأتها", "Your Created Khatm Rooms")
                        )
                    }
                    items(myCreatedRooms, key = { it.id.ifBlank { it.inviteCode } }) { item ->
                        LiquidGlassCard(
                            goldBorder = item.completedJuzCount == 30,
                            onClick = { ecosystemViewModel.openSharedKhatmRoom(item.inviteCode) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.titleAr,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (item.dedicationAr.isNotBlank()) {
                                        Text(
                                            text = item.dedicationAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "الكود: ${item.inviteCode} · ${item.completedJuzCount}/30 مكتمل · ${item.participantCount} مشارك",
                                            "Code: ${item.inviteCode} · ${item.completedJuzCount}/30 done · ${item.participantCount} members"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldPrimary
                                    )
                                }
                                Text(
                                    text = "${item.progressPercent}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldBright
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { item.completedJuzCount / 30f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = EmeraldBright
                            )
                        }
                    }
                }
            }
        }
    }

    // Create Room Dialog
    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var dedication by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(L10n.pick(lang, "إنشاء غرفة ختمة جماعية", "Create Shared Khatm Room")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(120) },
                        singleLine = true,
                        label = { Text(L10n.pick(lang, "اسم الختمة (مثال: ختمة العائلة)", "Room Title")) }
                    )
                    OutlinedTextField(
                        value = dedication,
                        onValueChange = { dedication = it.take(240) },
                        maxLines = 3,
                        label = { Text(L10n.pick(lang, "دعاء / إهداء اختياري (صدقة جارية...)", "Optional Dedication / Dua")) }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCreateDialog = false
                        ecosystemViewModel.createSharedKhatmRoom(title, dedication)
                    }
                ) {
                    Text(L10n.pick(lang, "إنشاء الآن", "Create"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }

    // Juz Action Dialog
    val juzNum = selectedJuzForAction
    if (juzNum != null && activeRoom != null) {
        val currentRoom = activeRoom!!
        val key = juzNum.toString()
        val status = currentRoom.juzStatus[key] ?: "OPEN"
        val holderName = currentRoom.juzHolderName[key].orEmpty()
        val startSurah = JUZ_START_SURAHS.getOrElse(juzNum - 1) { 1 }
        AlertDialog(
            onDismissRequest = { selectedJuzForAction = null },
            title = {
                Text(
                    text = L10n.pick(lang, "الجزء $juzNum من القرآن الكريم", "Juz $juzNum of the Holy Quran"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val statusText = when (status) {
                        "COMPLETED" -> L10n.pick(lang, "الحالة: مكتمل ✓ — بواسطة $holderName", "Status: Completed ✓ by $holderName")
                        "CLAIMED" -> L10n.pick(lang, "الحالة: محجوز للقراءة — بواسطة $holderName", "Status: Claimed by $holderName")
                        else -> L10n.pick(lang, "الحالة: متاح للحجز الآن", "Status: Open to claim")
                    }
                    Text(statusText, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(
                        onClick = {
                            selectedJuzForAction = null
                            onOpenSurah(startSurah)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "افتح بداية الجزء في المصحف", "Open Juz in Mushaf"))
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (status != "CLAIMED") {
                        TextButton(
                            onClick = {
                                ecosystemViewModel.updateSharedKhatmJuzStatus(currentRoom, juzNum, "CLAIMED")
                                selectedJuzForAction = null
                            }
                        ) {
                            Text(L10n.pick(lang, "احجزه لي", "Claim"), color = GoldPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (status != "COMPLETED") {
                        TextButton(
                            onClick = {
                                ecosystemViewModel.updateSharedKhatmJuzStatus(currentRoom, juzNum, "COMPLETED")
                                selectedJuzForAction = null
                            }
                        ) {
                            Text(L10n.pick(lang, "أتممت قراءته ✓", "Mark Done ✓"), color = EmeraldBright, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            dismissButton = {
                Row {
                    if (status != "OPEN") {
                        TextButton(
                            onClick = {
                                ecosystemViewModel.updateSharedKhatmJuzStatus(currentRoom, juzNum, "OPEN")
                                selectedJuzForAction = null
                            }
                        ) {
                            Text(L10n.pick(lang, "إلغاء الحجز", "Release"), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { selectedJuzForAction = null }) {
                        Text(L10n.pick(lang, "إغلاق", "Close"))
                    }
                }
            }
        )
    }

    if (showDeleteConfirm && activeRoom != null) {
        val currentRoom = activeRoom!!
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(L10n.pick(lang, "حذف غرفة الختمة؟", "Delete Khatm Room?")) },
            text = { Text(L10n.pick(lang, "سيتم حذف الغرفة (${currentRoom.titleAr}) نهائياً لجميع المشاركين.", "This will permanently delete the room for all participants.")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        ecosystemViewModel.deleteSharedKhatmRoom(currentRoom.id.ifBlank { currentRoom.inviteCode })
                    }
                ) {
                    Text(L10n.pick(lang, "حذف نهائي", "Delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(L10n.pick(lang, "تراجع", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun ActiveKhatmRoomContent(
    room: SharedKhatmRoomDoc,
    currentUid: String,
    lang: AppLanguage,
    channelUrl: String,
    onCopyCode: () -> Unit,
    onShareInvite: () -> Unit,
    onSelectJuz: (Int) -> Unit,
    onRequestDelete: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val isCreator = room.creatorUid == currentUid

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Room Header & Progress Card
        item {
            LiquidGlassCard(strong = true, goldBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.titleAr,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        if (room.dedicationAr.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "🤲 ${room.dedicationAr}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = AmiriFontFamily
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "منشئ الغرفة: ${room.creatorName} · المشاركون: ${room.participantCount}",
                                "Host: ${room.creatorName} · Participants: ${room.participantCount}",
                                "Xona egasi: ${room.creatorName} · Ishtirokchilar: ${room.participantCount}",
                                "Организатор: ${room.creatorName} · Участники: ${room.participantCount}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isCreator) {
                        IconButton(onClick = onRequestDelete) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = L10n.pick(lang, "حذف الغرفة", "Delete room"),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "إنجاز الختمة: ${room.completedJuzCount} / ٣٠ جزء",
                            "Progress: ${room.completedJuzCount} / 30 Juz",
                            "Xatm jarayoni: ${room.completedJuzCount} / 30 juz",
                            "Прогресс хатма: ${room.completedJuzCount} / 30 джузов"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${room.progressPercent}%",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.emeraldAccent
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { room.completedJuzCount / 30f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = noorColors.emeraldAccent
                )
                if (room.completedJuzCount == 30) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "✨ ما شاء الله! اكتملت الختمة المباركة ٣٠/٣٠ — تقبل الله من الجميع 🤲",
                            "✨ Alhamdulillah! Full 30/30 Khatm Completed!",
                            "✨ Alhamdulillah! 30/30 Xatm to'liq yakunlandi — Alloh qabul qilsin 🤲",
                            "✨ Альхамдулиллях! Полный хатм 30/30 завершён — да примет Аллах 🤲"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = noorColors.goldAccent,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopyCode,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_khatm_code_btn")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(room.inviteCode, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onShareInvite,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("share_khatm_invite_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "دعوة العائلة والأصدقاء", "Share Invite"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Legend Row
        item {
            val openCount = (30 - room.completedJuzCount - room.claimedJuzCount).coerceAtLeast(0)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                JuzLegendPill(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    label = L10n.pick(lang, "متاح ($openCount)", "Open ($openCount)", "Bo'sh ($openCount)", "Свободно ($openCount)")
                )
                JuzLegendPill(
                    color = GoldPrimary,
                    label = L10n.pick(lang, "محجوز (${room.claimedJuzCount})", "Claimed (${room.claimedJuzCount})", "Band (${room.claimedJuzCount})", "Занято (${room.claimedJuzCount})")
                )
                JuzLegendPill(
                    color = noorColors.emeraldAccent,
                    label = L10n.pick(lang, "مكتمل (${room.completedJuzCount})", "Done (${room.completedJuzCount})", "Tugagan (${room.completedJuzCount})", "Готово (${room.completedJuzCount})")
                )
            }
        }

        // 30-Juz Interactive Grid (3 columns x 10 rows)
        val rows = (1..30).chunked(3)
        items(rows) { rowJuzList ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowJuzList.forEach { juzNum ->
                    val key = juzNum.toString()
                    val status = room.juzStatus[key] ?: "OPEN"
                    val holder = room.juzHolderName[key].orEmpty()
                    val borderColor = when (status) {
                        "COMPLETED" -> noorColors.emeraldAccent
                        "CLAIMED" -> GoldPrimary
                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    }
                    val bgColor = when (status) {
                        "COMPLETED" -> EmeraldPrimary.copy(alpha = 0.22f)
                        "CLAIMED" -> GoldPrimary.copy(alpha = 0.20f)
                        else -> noorColors.glassSurface
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bgColor)
                            .border(1.2.dp, borderColor, RoundedCornerShape(16.dp))
                            .clickable { onSelectJuz(juzNum) }
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                            .testTag("khatm_juz_tile_$juzNum")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (status == "COMPLETED") {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = noorColors.emeraldAccent, modifier = Modifier.size(15.dp))
                                } else if (status == "CLAIMED") {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(15.dp))
                                }
                                Text(
                                    text = L10n.pick(lang, "الجزء $juzNum", "Juz $juzNum", "$juzNum-juz", "Джуз $juzNum"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (status) {
                                        "COMPLETED" -> noorColors.emeraldAccent
                                        "CLAIMED" -> noorColors.goldAccent
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = when (status) {
                                    "COMPLETED" -> holder.ifBlank { L10n.pick(lang, "مكتمل", "Done", "Tugagan", "Готово") }
                                    "CLAIMED" -> holder.ifBlank { L10n.pick(lang, "محجوز", "Claimed", "Band", "Занят") }
                                    else -> L10n.pick(lang, "اضغط للحجز", "Tap to claim", "Band qilish", "Занять")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JuzLegendPill(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
