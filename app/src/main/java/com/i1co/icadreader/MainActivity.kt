package com.i1co.icadreader

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.i1co.icadreader.cad.OdaEngineAvailability
import com.i1co.icadreader.data.CadDocument
import com.i1co.icadreader.data.CadLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Navy = Color(0xFF123B5D)
private val Blue = Color(0xFF2F75B5)
private val Canvas = Color(0xFFF3F6F9)
private val Orange = Color(0xFFFF851B)

class MainActivity : ComponentActivity() {
    private lateinit var library: CadLibrary

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        library = CadLibrary(this)
        val incoming = incomingUri(intent)
        setContent { IcadApp(library, incoming) }
    }

    @Suppress("DEPRECATION")
    private fun incomingUri(source: Intent?): Uri? {
        if (source == null) return null
        return source.data ?: when (source.action) {
            Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= 33)
                source.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else source.getParcelableExtra(Intent.EXTRA_STREAM)
            Intent.ACTION_SEND_MULTIPLE -> if (Build.VERSION.SDK_INT >= 33)
                source.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)?.firstOrNull()
            else source.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.firstOrNull()
            else -> null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IcadApp(library: CadLibrary, incomingUri: Uri?) {
    var documents by remember { mutableStateOf(emptyList<CadDocument>()) }
    var selected by remember { mutableStateOf<CadDocument?>(null) }
    var search by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var incomingHandled by remember { mutableStateOf(false) }
    var showHistoryMenu by remember { mutableStateOf(false) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        scope.launch { documents = withContext(Dispatchers.IO) { library.recent(100) } }
    }
    fun importDocument(uri: Uri) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val doc = withContext(Dispatchers.IO) { library.importUri(uri) }
                documents = withContext(Dispatchers.IO) { library.recent(100) }
                selected = doc
            } catch (e: Exception) {
                message = e.message ?: "Không thể mở tệp CAD."
            } finally { busy = false }
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(incomingUri) {
        if (incomingUri != null && !incomingHandled) {
            incomingHandled = true
            importDocument(incomingUri)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::importDocument)
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Navy, secondary = Orange, background = Canvas)) {
        if (selected != null) {
            CadViewerShell(
                document = selected!!,
                engineAvailable = OdaEngineAvailability.isPackaged,
                onBack = { selected = null; refresh() }
            )
        } else {
            Scaffold(
                containerColor = Canvas,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text("ICAD Reader", fontWeight = FontWeight.Bold, color = Navy, fontSize = 21.sp)
                                Text("CAD Drawing Viewer", color = Color.Gray, fontSize = 11.sp)
                            }
                        },
                        actions = {
                            Box {
                                IconButton(onClick = { showHistoryMenu = true }) { Icon(Icons.Default.MoreVert, "Tùy chọn") }
                                DropdownMenu(expanded = showHistoryMenu, onDismissRequest = { showHistoryMenu = false }) {
                                    DropdownMenuItem(text = { Text("Làm mới") }, onClick = { showHistoryMenu = false; refresh() })
                                    DropdownMenuItem(text = { Text("Xóa lịch sử") }, onClick = { showHistoryMenu = false; confirmClearHistory = true })
                                }
                            }
                        }
                    )
                },
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        containerColor = Orange,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Default.FolderOpen, null) },
                        text = { Text("Mở bản vẽ") }
                    )
                }
            ) { padding ->
                LazyColumn(
                    Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 100.dp, top = 8.dp)
                ) {
                    item {
                        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Navy), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("CAD WORKSPACE", color = Color(0xFFB8D7EE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Xem bản vẽ AutoCAD", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                                Text("DWG · DWF · DXF · DWFX", color = Color(0xFFD7E7F2), fontSize = 13.sp)
                                Button(onClick = { picker.launch(arrayOf("*/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Orange)) {
                                    Icon(Icons.Default.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text("Chọn tệp CAD")
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = search, onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Tìm tên bản vẽ...") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            singleLine = true, shape = RoundedCornerShape(14.dp)
                        )
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, null, tint = Navy)
                            Spacer(Modifier.width(8.dp))
                            Text("Gần đây", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
                            Spacer(Modifier.weight(1f))
                            Text("${documents.size}/100", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                    val filtered = documents.filter { it.displayName.contains(search, ignoreCase = true) }
                    if (filtered.isEmpty()) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.FolderOpen, null, tint = Blue, modifier = Modifier.size(36.dp))
                                    Text(if (search.isBlank()) "Chưa có bản vẽ nào" else "Không tìm thấy bản vẽ", fontWeight = FontWeight.SemiBold, color = Navy)
                                    Text("Chọn tệp DWG, DWF hoặc DXF để thêm vào thư viện.", color = Color.Gray, fontSize = 12.sp)
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { doc ->
                            CadDocumentRow(doc) {
                                scope.launch {
                                    withContext(Dispatchers.IO) { library.touch(doc.id) }
                                    selected = doc
                                }
                            }
                        }
                    }
                    item {
                        Text("Tệp được sao chép vào vùng lưu trữ riêng của ứng dụng để có thể mở lại, không yêu cầu quyền truy cập toàn bộ bộ nhớ.", color = Color.Gray, fontSize = 11.sp)
                    }
                }
            }
        }
        if (busy) AlertDialog(onDismissRequest = {}, title = { Text("Đang nhập bản vẽ") }, text = { LinearProgressIndicator(Modifier.fillMaxWidth()) }, confirmButton = {})
        message?.let { msg ->
            AlertDialog(onDismissRequest = { message = null }, title = { Text("Không mở được tệp") }, text = { Text(msg) }, confirmButton = { TextButton(onClick = { message = null }) { Text("Đóng") } })
        }
        if (confirmClearHistory) {
            AlertDialog(
                onDismissRequest = { confirmClearHistory = false },
                title = { Text("Xóa lịch sử bản vẽ?") },
                text = { Text("Thao tác này xóa danh sách gần đây và các bản sao tệp CAD do ICAD Reader lưu trong bộ nhớ riêng.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmClearHistory = false
                        scope.launch {
                            withContext(Dispatchers.IO) { library.clearHistory() }
                            documents = emptyList()
                            selected = null
                        }
                    }) { Text("Xóa") }
                },
                dismissButton = { TextButton(onClick = { confirmClearHistory = false }) { Text("Hủy") } }
            )
        }
    }
}

@Composable
private fun CadDocumentRow(document: CadDocument, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(15.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).background(Color(0xFFEAF2F8), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Text(document.extension.uppercase(Locale.ROOT), color = Blue, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(document.displayName, color = Navy, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Đã mở: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(document.lastOpenedAt))}", color = Color.Gray, fontSize = 11.sp)
            }
            Icon(Icons.Default.MoreVert, null, tint = Color.Gray)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CadViewerShell(document: CadDocument, engineAvailable: Boolean, onBack: () -> Unit) {
    Scaffold(
        containerColor = Color(0xFF101C28),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(document.displayName, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp)
                        Text("CAD Viewer · .${document.extension}", color = Color(0xFFB9C8D4), fontSize = 10.sp)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Quay lại", tint = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF172B3D))
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (!engineAvailable) {
                    Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("CAD ENGINE CHƯA ĐƯỢC TÍCH HỢP", color = Color(0xFFFFB45C), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Đã nhập tệp thành công", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("ICAD Reader đã lưu bản vẽ trong bộ nhớ riêng. Để hiển thị hình học DWG/DWF thực tế, cần tích hợp thư viện ODA Android SDK có bản quyền và các thư viện native tương ứng.", color = Color(0xFFD0D9E0), fontSize = 13.sp)
                        Text("Tệp: ${File(document.localPath).name}", color = Color(0xFF91A9BA), fontSize = 11.sp)
                    }
                } else {
                    Text("ODA engine đã được nạp. Cần nối JNI renderer vào màn hình này.", color = Color.White)
                }
            }
            Row(Modifier.fillMaxWidth().background(Color(0xFF172B3D)).padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Text("Fit", color = Color(0xFFB9C8D4), fontSize = 12.sp)
                Text("−", color = Color(0xFFB9C8D4), fontSize = 20.sp)
                Text("100%", color = Color.White, fontSize = 12.sp)
                Text("+", color = Color(0xFFB9C8D4), fontSize = 20.sp)
                Text("Xoay", color = Color(0xFFB9C8D4), fontSize = 12.sp)
            }
        }
    }
}
