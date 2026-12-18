package com.filemaster.ultra

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.filemaster.ultra.core.FileTools
import com.filemaster.ultra.features.FeatureCatalog
import java.text.DecimalFormat

private val Blue = Color(0xFF1677F8)
private val Navy = Color(0xFF071A33)

class MainActivity : ComponentActivity() {
    private var rootUri by mutableStateOf<Uri?>(null)
    private val pickFolder = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            rootUri = uri
            getSharedPreferences("fm", MODE_PRIVATE).edit().putString("tree", uri.toString()).apply()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        rootUri = getSharedPreferences("fm", MODE_PRIVATE).getString("tree", null)?.let(Uri::parse)
        setContent { FileMasterApp(rootUri, onChooseFolder = { pickFolder.launch(null) }, onOpen = { uri, mime ->
            runCatching { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
        }) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileMasterApp(rootUri: Uri?, onChooseFolder: () -> Unit, onOpen: (Uri, String) -> Unit) {
    var tab by remember { mutableStateOf("Tệp") }
    var refresh by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Sẵn sàng") }
    var editorText by remember { mutableStateOf("") }
    var editingFile by remember { mutableStateOf<DocumentFile?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val root = remember(rootUri) { rootUri?.let { DocumentFile.fromTreeUri(context, it) } }
    var currentFolder by remember(rootUri) { mutableStateOf(root) }
    val folder = currentFolder ?: root
    val files = remember(folder, refresh, query) { folder?.listFiles()?.filter { it.name.orEmpty().contains(query, true) }?.sortedWith(compareByDescending<DocumentFile> { it.isDirectory }.thenBy { it.name?.lowercase() }) ?: emptyList() }

    MaterialTheme(colorScheme = lightColorScheme(primary = Blue, secondary = Color(0xFF52B6FF), background = Color(0xFFF3F7FD))) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(title = { Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("FileMaster Ultra", fontWeight = FontWeight.Bold)
                    Text("QUẢN LÝ TỆP THÔNG MINH", style = MaterialTheme.typography.labelSmall, color = Blue)
                } }, actions = { IconButton(onClick = { refresh++ }) { Icon(Icons.Default.Refresh, null) } })
            },
            bottomBar = {
                NavigationBar {
                    listOf("Tệp" to Icons.Default.Folder, "Phân tích" to Icons.Default.DonutLarge, "Công cụ" to Icons.Default.Build, "Thêm" to Icons.Default.Settings).forEach { (name, icon) ->
                        NavigationBarItem(selected = tab == name, onClick = { tab = name }, icon = { Icon(icon, null) }, label = { Text(name) })
                    }
                }
            }, floatingActionButton = {
                if (tab == "Tệp" && root != null) FloatingActionButton(onClick = { showCreate = true }, containerColor = Blue, contentColor = Color.White) { Icon(Icons.Default.CreateNewFolder, "Tạo thư mục") }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().background(Color(0xFFF3F7FD)).padding(padding).padding(horizontal = 14.dp)) {
                when (tab) {
                    "Tệp" -> {
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Card(Modifier.weight(1f), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Search, null, tint = Blue)
                                    Spacer(Modifier.width(8.dp))
                                    androidx.compose.material3.OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.weight(1f), placeholder = { Text("Tìm trong thư mục...") }, singleLine = true)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(onClick = { currentFolder = root }, label = { Text("Gốc") }, leadingIcon = { Icon(Icons.Default.Home, null) })
                            AssistChip(onClick = onChooseFolder, label = { Text(if (root == null) "Chọn bộ nhớ" else "Đổi thư mục") }, leadingIcon = { Icon(Icons.Default.FolderOpen, null) })
                        }
                        if (root == null) EmptyState(onChooseFolder) else {
                            Text("${files.size} mục • ${folder?.name ?: "Bộ nhớ đã chọn"}", modifier = Modifier.padding(vertical = 8.dp), color = Color.Gray, style = MaterialTheme.typography.labelMedium)
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                if (currentFolder != null && currentFolder != root) item {
                                    FileRow("..", "Quay lại thư mục trước", Icons.Default.ArrowBack, "", onClick = { currentFolder = currentFolder?.parent ?: root })
                                }
                                items(files, key = { it.uri.toString() }) { file ->
                                    val size = if (file.isFile) FileTools.formatSize(file.length()) else "Thư mục"
                                    FileRow(file.name ?: "Không tên", size, if (file.isDirectory) Icons.Default.Folder else FileTools.iconFor(file.name.orEmpty()), if (file.isDirectory) "Thư mục" else file.type ?: "Tệp", onClick = {
                                        if (file.isDirectory) currentFolder = file else onOpen(file.uri, file.type ?: "*/*")
                                    }, onDelete = { file.delete(); refresh++; status = "Đã xóa ${file.name}" }, onEdit = {
                                        if ((file.name ?: "").matches(Regex(".*\\.(txt|md|json|html|css|js|xml|kt|java|log|yml|yaml)$", RegexOption.IGNORE_CASE))) {
                                            editingFile = file
                                            editorText = runCatching { context.contentResolver.openInputStream(file.uri)?.bufferedReader()?.use { it.readText() } ?: "" }.getOrDefault("")
                                            showEditor = true
                                        } else status = "Định dạng này chưa hỗ trợ chỉnh sửa trực tiếp"
                                    })
                                }
                            }
                        }
                    }
                    "Phân tích" -> {
                        Spacer(Modifier.height(18.dp)); SectionTitle("Phân tích bộ nhớ")
                        val total = files.sumOf { if (it.isFile) it.length() else 0L }
                        InfoCard("Dung lượng file cấp hiện tại", FileTools.formatSize(total), "Chỉ tính các file trực tiếp trong thư mục đang mở", Icons.Default.Storage)
                        InfoCard("Số thư mục", files.count { it.isDirectory }.toString(), "Trong vị trí hiện tại", Icons.Default.Folder)
                        InfoCard("Số tệp", files.count { it.isFile }.toString(), "Trong vị trí hiện tại", Icons.Default.InsertDriveFile)
                        Text("Mẹo: mở thư mục con để phân tích từng khu vực. Android chỉ cho ứng dụng đọc các vị trí bạn đã cấp quyền.", color = Color.Gray, modifier = Modifier.padding(12.dp))
                    }
                    "Công cụ" -> {
                        Spacer(Modifier.height(14.dp)); SectionTitle("Bộ công cụ")
                        ToolCard("Tạo thư mục", "Tạo thư mục tại vị trí đang mở", Icons.Default.CreateNewFolder) { showCreate = true }
                        ToolCard("Kiểm tra SHA-256", "Chọn file từ trình chọn Android để tính mã băm", Icons.Default.Fingerprint) { status = "Dùng mục Tệp để mở file; SHA-256 có trong module FileTools." }
                        ToolCard("Mã hóa AES", "Mã hóa dữ liệu bằng khóa do người dùng cung cấp", Icons.Default.Lock) { status = "Module mã hóa AES-GCM đã được thêm vào mã nguồn." }
                        ToolCard("Máy chủ truyền file", "Khung máy chủ LAN đang ở giai đoạn tích hợp", Icons.Default.Wifi) { status = "Máy chủ LAN sẽ cần bật rõ ràng và chỉ dùng trong mạng tin cậy." }
                        ToolCard("Trình chỉnh sửa code", "Chỉnh sửa TXT, JSON, HTML, CSS, JS, XML, Kotlin...", Icons.Default.Code) { status = "Mở một file văn bản trong danh sách để chỉnh sửa." }
                    }
                    else -> {
                        Spacer(Modifier.height(14.dp)); SectionTitle("Cài đặt & module")
                        InfoCard("Phiên bản", "1.0.0 • Android", "FileMaster Ultra", Icons.Default.Info)
                        InfoCard("Danh mục tính năng", "${FeatureCatalog.features.size}+", "Danh mục mở rộng; không đồng nghĩa mọi module đã được kích hoạt", Icons.Default.Extension)
                        ToolCard("Chọn thư mục gốc", "Cấp quyền truy cập qua Android SAF", Icons.Default.FolderOpen, onChooseFolder)
                        ToolCard("GitHub / Cloud", "Cấu hình kết nối sẽ được thêm trong module riêng", Icons.Default.Cloud) { status = "Không lưu token GitHub dạng văn bản thuần trong bản phát hành." }
                        ToolCard("Terminal an toàn", "Không thực thi lệnh root tùy tiện", Icons.Default.Terminal) { status = "Terminal bị giới hạn theo sandbox ứng dụng; root là tùy chọn riêng." }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(status, color = Blue, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(bottom = 5.dp))
            }
        }
    }

    if (showCreate) AlertDialog(onDismissRequest = { showCreate = false }, title = { Text("Tạo thư mục") }, text = { OutlinedTextField(value = createName, onValueChange = { createName = it }, label = { Text("Tên thư mục") }, singleLine = true) }, confirmButton = { TextButton(onClick = { if (createName.isNotBlank()) { folder?.createDirectory(createName.trim()); refresh++; status = "Đã tạo ${createName.trim()}" }; createName = ""; showCreate = false }) { Text("Tạo") } }, dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Hủy") } })
    if (showEditor) AlertDialog(onDismissRequest = { showEditor = false }, title = { Text("Chỉnh sửa: ${editingFile?.name}") }, text = { OutlinedTextField(value = editorText, onValueChange = { editorText = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp), minLines = 8) }, confirmButton = { TextButton(onClick = { runCatching { context.contentResolver.openOutputStream(editingFile!!.uri, "wt")!!.bufferedWriter().use { it.write(editorText) } }; refresh++; status = "Đã lưu nội dung"; showEditor = false }) { Text("Lưu") } }, dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Đóng") } })
}

@Composable private fun EmptyState(onChoose: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.FolderOpen, null, tint = Blue, modifier = Modifier.size(64.dp)); Spacer(Modifier.height(12.dp))
        Text("Chưa chọn thư mục", fontWeight = FontWeight.Bold); Text("Chọn bộ nhớ hoặc thư mục để bắt đầu quản lý file.", color = Color.Gray)
        Spacer(Modifier.height(16.dp)); Button(onClick = onChoose) { Text("Chọn thư mục") }
    }
}

@Composable private fun SectionTitle(text: String) { Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 10.dp)) }
@Composable private fun InfoCard(title: String, value: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Blue, modifier = Modifier.size(30.dp)); Spacer(Modifier.width(14.dp)); Column { Text(title, color = Color.Gray, style = MaterialTheme.typography.labelMedium); Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge); Text(sub, color = Color.Gray, style = MaterialTheme.typography.bodySmall) } }
    }
}
@Composable private fun ToolCard(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { action() }, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Blue, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(13.dp)); Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold); Text(sub, color = Color.Gray, style = MaterialTheme.typography.bodySmall) }; Icon(Icons.Default.ChevronRight, null, tint = Color.Gray) }
    }
}
@Composable private fun FileRow(name: String, detail: String, icon: androidx.compose.ui.graphics.vector.ImageVector, type: String, onClick: () -> Unit, onDelete: (() -> Unit)? = null, onEdit: (() -> Unit)? = null) {
    var menu by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (type == "Thư mục") Blue else Color(0xFF5B7597), modifier = Modifier.size(29.dp)); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(name, fontWeight = FontWeight.SemiBold, maxLines = 1); Text(detail, color = Color.Gray, style = MaterialTheme.typography.labelSmall) }
            Box { IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, null) }; DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Mở") }, onClick = { menu = false; onClick() })
                if (onEdit != null) DropdownMenuItem(text = { Text("Chỉnh sửa") }, onClick = { menu = false; onEdit() })
                if (onDelete != null) DropdownMenuItem(text = { Text("Xóa") }, onClick = { menu = false; onDelete() })
            } }
        }
    }
}
