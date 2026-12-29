package com.i1co.icadreader

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF123B5D)
private val Blue = Color(0xFF2F75B5)
private val Canvas = Color(0xFFF3F6F9)
private val Orange = Color(0xFFFF851B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val incomingUri = intent?.data ?: if (intent?.action == Intent.ACTION_SEND) intent?.getParcelableExtra(Intent.EXTRA_STREAM) else null
        setContent { IcadHome(initialUri = incomingUri) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IcadHome(initialUri: android.net.Uri? = null) {
    var selectedFile by remember { mutableStateOf(initialUri?.lastPathSegment) }
    var search by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { selectedFile = it.lastPathSegment ?: "Bản vẽ CAD đã chọn" }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Navy, secondary = Orange, background = Canvas)) {
        Scaffold(containerColor = Canvas, topBar = {
            TopAppBar(title = {
                Column {
                    Text("ICAD Reader", fontWeight = FontWeight.Bold, color = Navy, fontSize = 21.sp)
                    Text("CAD Drawing Viewer", color = Color.Gray, fontSize = 11.sp)
                }
            }, actions = { IconButton(onClick = { search = "" }) { Icon(Icons.Default.Tune, "Bộ lọc") } })
        }, floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { picker.launch(arrayOf("*/*")) }, containerColor = Orange, contentColor = Color.White, icon = { Icon(Icons.Default.FolderOpen, null) }, text = { Text("Mở bản vẽ") })
        }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 100.dp, top = 8.dp)) {
                item {
                    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Navy), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("CAD WORKSPACE", color = Color(0xFFB8D7EE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Xem bản vẽ của bạn", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text("DWG · DWF · DXF · DWFX", color = Color(0xFFD7E7F2), fontSize = 13.sp)
                            Button(onClick = { picker.launch(arrayOf("*/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Orange)) { Icon(Icons.Default.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text("Chọn tệp CAD") }
                        }
                    }
                }
                item {
                    OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Tìm tên bản vẽ...") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(14.dp))
                }
                item { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.History, null, tint = Navy); Spacer(Modifier.width(8.dp)); Text("Gần đây", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy) } }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.FolderOpen, null, tint = Blue, modifier = Modifier.size(34.dp))
                            Text(selectedFile ?: "Chưa có bản vẽ nào", fontWeight = FontWeight.SemiBold, color = Navy)
                            Text(if (selectedFile == null) "Mở tệp DWG, DWF hoặc DXF để bắt đầu." else "Tệp đã chọn. Bộ CAD engine sẽ đảm nhiệm việc giải mã và hiển thị bản vẽ.", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                }
                item { Text("Định dạng hỗ trợ mục tiêu", color = Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("DWG", "DWF", "DXF", "DWFX").forEach { tag -> Surface(color = Color.White, shape = RoundedCornerShape(10.dp)) { Text(tag, Modifier.padding(horizontal = 14.dp, vertical = 9.dp), color = Navy, fontWeight = FontWeight.Bold, fontSize = 12.sp) } } } }
            }
        }
    }
}
